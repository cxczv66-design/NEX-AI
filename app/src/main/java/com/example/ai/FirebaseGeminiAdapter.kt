package com.example.ai

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.FinishReason
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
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

    private fun thinkingLevelFor(modelName: String, deepThinking: Boolean): ThinkingLevel = when {
        deepThinking -> ThinkingLevel.HIGH
        modelName == "gemini-3.5-flash-lite" -> ThinkingLevel.MINIMAL
        else -> ThinkingLevel.LOW
    }

    private fun createChatModel(
        modelName: String,
        systemPrompt: String?,
        temperature: Float,
        maxTokens: Int,
        deepThinking: Boolean,
        tools: List<Tool>? = null
    ): GenerativeModel {
        val level = thinkingLevelFor(modelName, deepThinking)
        val effectiveTokens = if (deepThinking) maxTokens.coerceAtLeast(4096).coerceIn(256, 8192) else maxTokens.coerceIn(256, 8192)
        val genConfig = generationConfig {
            this.temperature = temperature.coerceIn(0f, 2f)
            this.maxOutputTokens = effectiveTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
        val sysContent = systemPrompt?.takeIf { it.isNotBlank() }?.let { sys ->
            content { text(sys) }
        }
        return if (tools.isNullOrEmpty()) {
            Firebase.ai.generativeModel(
                modelName = modelName,
                generationConfig = genConfig,
                systemInstruction = sysContent
            )
        } else {
            Firebase.ai.generativeModel(
                modelName = modelName,
                generationConfig = genConfig,
                tools = tools,
                systemInstruction = sysContent
            )
        }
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
        deepThinking: Boolean,
        tools: List<Tool>? = null,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        val safePrimaryName = if (primaryModelName == "gemini-nano-banana-2.1") {
            "gemini-4-hydrogen"
        } else {
            primaryModelName.ifBlank { "gemini-4-hydrogen" }
        }
        val primary by lazy { createChatModel(safePrimaryName, systemPrompt, temperature, maxTokens, deepThinking, tools) }
        val fallback by lazy { createChatModel("gemini-3.5-flash-lite", systemPrompt, temperature, maxTokens, deepThinking, tools) }
        val primaryTimeout = if (deepThinking || !tools.isNullOrEmpty()) 45_000L else PRIMARY_TIMEOUT_MS
        val fallbackTimeout = if (deepThinking || !tools.isNullOrEmpty()) 45_000L else FALLBACK_TIMEOUT_MS

        if (safePrimaryName == "gemini-3.5-flash-lite") {
            return withTimeout(fallbackTimeout) { block(fallback, "gemini-3.5-flash-lite") }
        }

        try {
            return withTimeout(primaryTimeout) { block(primary, safePrimaryName) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Gemini model ($safePrimaryName) timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary Gemini model hit transient failure; failing over to gemini-3.5-flash-lite", e)
        }

        return withTimeout(fallbackTimeout) { block(fallback, "gemini-3.5-flash-lite") }
    }

    private data class GeminiRunOutcome(
        val text: String,
        val reachedTokenLimit: Boolean,
        val citations: List<WebCitation>,
        val searchSuggestionsHtml: String,
        val modelUsed: String
    )

    fun streamChat(
        history: List<ChatTurnMessage>,
        config: AiRequestConfig
    ): Flow<AiStreamEvent> = flow {
        try {
            if (history.isEmpty()) {
                emit(AiStreamEvent.Error("Message history cannot be empty."))
                return@flow
            }
            val latest = history.last()
            val detectedUrls = WebUrlExtractor.extractUrls(latest.content, maxUrls = 3)
            val useGroundingTools = config.webSearch || detectedUrls.isNotEmpty()
            val nativeTools: List<Tool>? = if (useGroundingTools) {
                buildList<Tool> {
                    if (config.webSearch) add(Tool.googleSearch())
                    if (detectedUrls.isNotEmpty()) add(Tool.urlContext())
                }
            } else null

            if (useGroundingTools) {
                emit(AiStreamEvent.SearchingWeb(WebUrlExtractor.stripUrls(latest.content).take(80)))
            }

            val priorHistory = history.dropLast(1).map { turn ->
                val role = if (turn.role == "assistant") "model" else "user"
                buildContent(role, turn.content, turn.attachments)
            }

            val outcome = try {
                executeGeminiTurn(
                    priorHistory = priorHistory,
                    latestTurn = latest,
                    config = config,
                    tools = nativeTools,
                    onDelta = { text, cites, html ->
                        emit(AiStreamEvent.Delta(text = text, citations = cites, searchSuggestionsHtml = html))
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.message.orEmpty().lowercase()
                val shouldRetryWithClientWeb = !nativeTools.isNullOrEmpty() &&
                    ("app check" !in msg) &&
                    ("403" !in msg) &&
                    ("401" !in msg) &&
                    ("400" in msg || "tool" in msg || "unsupported" in msg || "grounding" in msg)
                if (!shouldRetryWithClientWeb) throw e

                Log.w(TAG, "Native Gemini search/url tool rejected; falling back to client web grounding", e)
                val webCtx = WebSearchAndReaderService.prepareWebContext(latest.content, includeWebSearch = config.webSearch)
                val enrichedTurn = if (webCtx.promptBlock.isNotBlank()) {
                    latest.copy(content = "${latest.content}\n\n${webCtx.promptBlock}")
                } else latest
                val fallbackOutcome = executeGeminiTurn(
                    priorHistory = priorHistory,
                    latestTurn = enrichedTurn,
                    config = config,
                    tools = null,
                    onDelta = { text, _, _ ->
                        emit(AiStreamEvent.Delta(text = text, citations = webCtx.citations))
                    }
                )
                fallbackOutcome.copy(
                    citations = WebCitationsCodec.deduplicate(webCtx.citations + fallbackOutcome.citations)
                )
            }

            if (outcome.text.isBlank()) {
                emit(AiStreamEvent.Error("Gemini returned an empty response."))
            } else {
                emit(
                    AiStreamEvent.Complete(
                        fullText = outcome.text,
                        modelUsed = outcome.modelUsed,
                        reachedTokenLimit = outcome.reachedTokenLimit,
                        citations = outcome.citations,
                        searchSuggestionsHtml = outcome.searchSuggestionsHtml
                    )
                )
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

    private suspend fun executeGeminiTurn(
        priorHistory: List<Content>,
        latestTurn: ChatTurnMessage,
        config: AiRequestConfig,
        tools: List<Tool>?,
        onDelta: suspend (String, List<WebCitation>, String) -> Unit
    ): GeminiRunOutcome {
        val latestContent = buildContent("user", latestTurn.content, latestTurn.attachments)
        return runWithFallback(
            primaryModelName = config.modelId,
            systemPrompt = config.systemPrompt,
            temperature = config.temperature,
            maxTokens = config.maxTokens,
            deepThinking = config.deepThinking,
            tools = tools
        ) { model, activeName ->
            val accumulated = StringBuilder()
            val collectedCitations = mutableListOf<WebCitation>()
            var searchHtml = ""
            var finishReason: FinishReason? = null
            val chat = model.startChat(history = priorHistory)
            if (config.stream) {
                chat.sendMessageStream(latestContent).collect { chunk ->
                    val candidate = chunk.candidates.firstOrNull()
                    candidate?.finishReason?.let { finishReason = it }
                    candidate?.groundingMetadata?.let { gm ->
                        gm.searchEntryPoint?.renderedContent?.takeIf { it.isNotBlank() }?.let {
                            searchHtml = it
                        }
                        gm.groundingChunks.forEach { gChunk ->
                            val web = gChunk.web
                            val uri = web?.uri.orEmpty()
                            if (uri.isNotBlank()) {
                                collectedCitations.add(
                                    WebCitation(
                                        title = web?.title.orEmpty(),
                                        url = uri,
                                        domain = web?.title.orEmpty().ifBlank { WebUrlExtractor.extractDomain(uri) }
                                    )
                                )
                            }
                        }
                    }
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onDelta(
                            accumulated.toString(),
                            WebCitationsCodec.deduplicate(collectedCitations),
                            searchHtml
                        )
                    }
                }
            } else {
                val response = chat.sendMessage(latestContent)
                val candidate = response.candidates.firstOrNull()
                finishReason = candidate?.finishReason
                candidate?.groundingMetadata?.let { gm ->
                    gm.searchEntryPoint?.renderedContent?.takeIf { it.isNotBlank() }?.let {
                        searchHtml = it
                    }
                    gm.groundingChunks.forEach { gChunk ->
                        val web = gChunk.web
                        val uri = web?.uri.orEmpty()
                        if (uri.isNotBlank()) {
                            collectedCitations.add(
                                WebCitation(
                                    title = web?.title.orEmpty(),
                                    url = uri,
                                    domain = web?.title.orEmpty().ifBlank { WebUrlExtractor.extractDomain(uri) }
                                )
                            )
                        }
                    }
                }
                accumulated.append(response.text.orEmpty())
            }
            GeminiRunOutcome(
                text = accumulated.toString(),
                reachedTokenLimit = finishReason == FinishReason.MAX_TOKENS,
                citations = WebCitationsCodec.deduplicate(collectedCitations),
                searchSuggestionsHtml = searchHtml,
                modelUsed = activeName
            )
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
            when {
                att.isImage -> {
                    AttachmentProcessor.decodeBase64ToBitmap(att.base64Data)?.let { bmp ->
                        image(bmp)
                    }
                }
                att.mimeType.contains("pdf", ignoreCase = true) && !att.base64Data.isNullOrBlank() -> {
                    val pdfBytes = runCatching { Base64.decode(att.base64Data, Base64.DEFAULT) }.getOrNull()
                    if (pdfBytes != null && pdfBytes.isNotEmpty()) {
                        inlineData(pdfBytes, "application/pdf")
                    } else if (!att.extractedText.isNullOrBlank()) {
                        sb.append("\n\n[Attached Document: ${att.displayName}]\n${att.extractedText}")
                    }
                }
                !att.extractedText.isNullOrBlank() -> {
                    sb.append("\n\n[Attached Document: ${att.displayName}]\n${att.extractedText}")
                }
            }
        }
        val finalText = sb.toString().ifBlank { "Please analyze the attached content." }
        text(finalText)
    }
}
