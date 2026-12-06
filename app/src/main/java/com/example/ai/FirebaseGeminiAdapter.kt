package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "FirebaseGeminiAdapter"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_GEN_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class FirebaseGeminiAdapter {

    private fun thinkingLevelFor(modelName: String): ThinkingLevel = when (modelName) {
        "gemini-3.5-flash-lite" -> ThinkingLevel.MINIMAL
        else -> ThinkingLevel.LOW
    }

    private fun createChatModel(
        modelName: String,
        systemPrompt: String?,
        temperature: Float,
        maxTokens: Int
    ): GenerativeModel {
        val level = thinkingLevelFor(modelName)
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                this.temperature = temperature.coerceIn(0f, 2f)
                this.maxOutputTokens = maxTokens.coerceIn(256, 8192)
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt?.takeIf { it.isNotBlank() }?.let { sys ->
                content { text(sys) }
            }
        )
    }

    private val imageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primaryModelName: String,
        systemPrompt: String?,
        temperature: Float,
        maxTokens: Int,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        val safePrimaryName = if (primaryModelName == "gemini-nano-banana-2.1") {
            "gemini-4-hydrogen"
        } else {
            primaryModelName.ifBlank { "gemini-4-hydrogen" }
        }
        val primary by lazy { createChatModel(safePrimaryName, systemPrompt, temperature, maxTokens) }
        val fallback by lazy { createChatModel("gemini-3.5-flash-lite", systemPrompt, temperature, maxTokens) }

        if (safePrimaryName == "gemini-3.5-flash-lite") {
            return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, "gemini-3.5-flash-lite") }
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, safePrimaryName) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Gemini model ($safePrimaryName) timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary Gemini model hit transient failure; failing over to gemini-3.5-flash-lite", e)
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, "gemini-3.5-flash-lite") }
    }

    fun streamChat(
        history: List<ChatTurnMessage>,
        config: AiRequestConfig
    ): Flow<AiStreamEvent> = flow {
        try {
            if (history.isEmpty()) {
                emit(AiStreamEvent.Error("Message history cannot be empty."))
                return@flow
            }
            val priorHistory = history.dropLast(1).map { turn ->
                val role = if (turn.role == "assistant") "model" else "user"
                buildContent(role, turn.content, turn.attachments)
            }
            val latest = history.last()
            val latestContent = buildContent("user", latest.content, latest.attachments)

            val (fullText, modelUsed) = runWithFallback(
                primaryModelName = config.modelId,
                systemPrompt = config.systemPrompt,
                temperature = config.temperature,
                maxTokens = config.maxTokens
            ) { model, activeName ->
                val accumulated = StringBuilder()
                val chat = model.startChat(history = priorHistory)
                if (config.stream) {
                    chat.sendMessageStream(latestContent).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            emit(AiStreamEvent.Delta(accumulated.toString()))
                        }
                    }
                } else {
                    val response = chat.sendMessage(latestContent)
                    val text = response.text.orEmpty()
                    accumulated.append(text)
                }
                accumulated.toString() to activeName
            }

            if (fullText.isBlank()) {
                emit(AiStreamEvent.Error("Gemini returned an empty response."))
            } else {
                emit(AiStreamEvent.Complete(fullText, modelUsed))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini streaming timed out after fallback", e)
            emit(AiStreamEvent.Error("Request timed out after failover. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase Gemini call failed", e)
            val msg = e.localizedMessage ?: "Firebase Gemini request failed."
            val isQuota = e is QuotaExceededException || "429" in msg || "quota" in msg.lowercase()
            emit(AiStreamEvent.Error(msg, isRateLimit = isQuota))
        }
    }

    suspend fun generateImage(prompt: String, referenceBitmap: Bitmap? = null): Result<Bitmap> {
        return try {
            val bitmap = withTimeout(IMAGE_GEN_TIMEOUT_MS) {
                val response = if (referenceBitmap != null) {
                    imageModel.generateContent(
                        content {
                            image(referenceBitmap)
                            text(prompt)
                        }
                    )
                } else {
                    imageModel.generateContent(prompt)
                }
                response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()?.image
            }
            if (bitmap != null) {
                Result.success(bitmap)
            } else {
                Result.failure(IllegalStateException("Model did not return an image. Ensure Firebase Blaze billing is active for Nano Banana 2.1."))
            }
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Image generation timed out after 60 seconds."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini image generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun testConnection(): ConnectionTestResult {
        return try {
            val probe = Firebase.ai.generativeModel(
                modelName = "gemini-3.5-flash-lite",
                generationConfig = generationConfig {
                    maxOutputTokens = 32
                    thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
                }
            )
            val response = withTimeout(15_000L) {
                probe.generateContent("Reply with OK")
            }
            if (!response.text.isNullOrBlank()) {
                ConnectionTestResult(
                    status = ConnectionStatus.BUILT_IN_READY,
                    message = "Firebase AI Logic active (Gemini 4 Hydrogen & 3.5 Flash-Lite ready)",
                    discoveredModels = AiProviderRegistry.defaultModelsFor(AiProviderId.GEMINI)
                )
            } else {
                ConnectionTestResult(ConnectionStatus.NETWORK_ERROR, "Empty response from Gemini.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini connection test failed", e)
            ConnectionTestResult(
                status = ConnectionStatus.NETWORK_ERROR,
                message = e.localizedMessage ?: "Firebase AI Logic connection check failed."
            )
        }
    }

    private fun buildContent(
        role: String,
        text: String,
        attachments: List<AiAttachment>
    ): Content = content(role = role) {
        val sb = StringBuilder(text)
        attachments.forEach { att ->
            if (att.isImage) {
                AttachmentProcessor.decodeBase64ToBitmap(att.base64Data)?.let { bmp ->
                    image(bmp)
                }
            } else if (!att.extractedText.isNullOrBlank()) {
                sb.append("\n\n[Attached Document: ${att.displayName}]\n${att.extractedText}")
            }
        }
        val finalText = sb.toString().ifBlank { "Please analyze the attached content." }
        text(finalText)
    }
}
