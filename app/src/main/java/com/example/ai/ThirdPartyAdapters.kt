package com.example.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

object HttpClientHolder {
    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }
}

private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

interface RemoteProviderAdapter {
    fun streamChat(
        apiKey: String,
        history: List<ChatTurnMessage>,
        config: AiRequestConfig
    ): Flow<AiStreamEvent>

    suspend fun testConnection(apiKey: String): ConnectionTestResult
}

/**
 * Handles all OpenAI-compatible REST & SSE endpoints:
 * OpenAI, DeepSeek, xAI Grok, Mistral AI, Perplexity, Groq, OpenRouter, Together AI, Hugging Face.
 */
class OpenAiCompatibleAdapter(
    private val providerId: AiProviderId
) : RemoteProviderAdapter {

    override fun streamChat(
        apiKey: String,
        history: List<ChatTurnMessage>,
        config: AiRequestConfig
    ): Flow<AiStreamEvent> = flow {
        if (apiKey.isBlank()) {
            emit(AiStreamEvent.Error("${providerId.displayName} API key is required. Add it in AI Providers settings.", isAuthError = true))
            return@flow
        }
        try {
            val messagesJson = JSONArray()
            if (!config.systemPrompt.isNullOrBlank()) {
                messagesJson.put(JSONObject().put("role", "system").put("content", config.systemPrompt))
            }
            history.forEach { msg ->
                val imageAtts = msg.attachments.filter { it.isImage && !it.base64Data.isNullOrBlank() }
                val docAtts = msg.attachments.filter { !it.isImage && !it.extractedText.isNullOrBlank() }
                val textBody = buildString {
                    append(msg.content)
                    docAtts.forEach { doc ->
                        append("\n\n[Attached File: ${doc.displayName}]\n${doc.extractedText}")
                    }
                }.ifBlank { "Analyze the attached content." }

                if (imageAtts.isNotEmpty() && providerId.supportsVision) {
                    val parts = JSONArray()
                    parts.put(JSONObject().put("type", "text").put("text", textBody))
                    imageAtts.forEach { img ->
                        parts.put(
                            JSONObject()
                                .put("type", "image_url")
                                .put(
                                    "image_url",
                                    JSONObject().put("url", "data:${img.mimeType};base64,${img.base64Data}")
                                )
                        )
                    }
                    messagesJson.put(JSONObject().put("role", msg.role).put("content", parts))
                } else {
                    messagesJson.put(JSONObject().put("role", msg.role).put("content", textBody))
                }
            }

            val bodyJson = JSONObject()
                .put("model", config.modelId)
                .put("messages", messagesJson)
                .put("stream", config.stream)
                .put("temperature", config.temperature.toDouble())
                .put("max_tokens", config.maxTokens)

            val requestBuilder = Request.Builder()
                .url("${providerId.baseUrl}/chat/completions")
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))

            if (providerId == AiProviderId.OPENROUTER) {
                requestBuilder.addHeader("HTTP-Referer", "https://nexai.app")
                requestBuilder.addHeader("X-Title", "Nex AI")
            }

            HttpClientHolder.client.newCall(requestBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    val errText = response.body?.string().orEmpty()
                    val parsed = parseErrorMessage(response.code, errText)
                    emit(
                        AiStreamEvent.Error(
                            message = parsed,
                            isAuthError = response.code == 401 || response.code == 403,
                            isRateLimit = response.code == 429
                        )
                    )
                    return@flow
                }

                val responseBody = response.body ?: run {
                    emit(AiStreamEvent.Error("Empty response body from ${providerId.displayName}."))
                    return@flow
                }

                if (config.stream) {
                    val accumulated = StringBuilder()
                    BufferedReader(InputStreamReader(responseBody.byteStream())).use { reader ->
                        var line: String?
                        while (reader.readLine().also { line = it } != null) {
                            val trimmed = line?.trim().orEmpty()
                            if (!trimmed.startsWith("data:")) continue
                            val data = trimmed.removePrefix("data:").trim()
                            if (data == "[DONE]") break
                            if (data.isEmpty()) continue
                            try {
                                val chunkJson = JSONObject(data)
                                val choices = chunkJson.optJSONArray("choices") ?: continue
                                if (choices.length() == 0) continue
                                val deltaObj = choices.getJSONObject(0).optJSONObject("delta") ?: continue
                                val deltaText = deltaObj.optString("content", "")
                                if (deltaText.isNotEmpty()) {
                                    accumulated.append(deltaText)
                                    emit(AiStreamEvent.Delta(accumulated.toString()))
                                }
                            } catch (_: Exception) {
                                // Ignore malformed keep-alive SSE chunks
                            }
                        }
                    }
                    val finalStr = accumulated.toString()
                    if (finalStr.isBlank()) {
                        emit(AiStreamEvent.Error("${providerId.displayName} returned an empty stream."))
                    } else {
                        emit(AiStreamEvent.Complete(finalStr, config.modelId))
                    }
                } else {
                    val raw = responseBody.string()
                    val json = JSONObject(raw)
                    val content = json.optJSONArray("choices")
                        ?.optJSONObject(0)
                        ?.optJSONObject("message")
                        ?.optString("content")
                        .orEmpty()
                    if (content.isBlank()) {
                        emit(AiStreamEvent.Error("${providerId.displayName} returned an empty response."))
                    } else {
                        emit(AiStreamEvent.Complete(content, config.modelId))
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emit(AiStreamEvent.Error("${providerId.displayName} error: ${e.localizedMessage ?: "Network failure"}"))
        }
    }.flowOn(Dispatchers.IO)

    suspend fun generateImage(apiKey: String, prompt: String, modelId: String): Result<Bitmap> =
        withContext(Dispatchers.IO) {
            if (apiKey.isBlank()) {
                return@withContext Result.failure(IllegalStateException("${providerId.displayName} API key is required."))
            }
            try {
                val url = "${providerId.baseUrl}/images/generations"
                val payload = JSONObject()
                    .put("model", modelId)
                    .put("prompt", prompt)
                    .put("n", 1)
                    .put("size", "1024x1024")
                    .put("response_format", "b64_json")

                val req = Request.Builder()
                    .url(url)
                    .addHeader("Authorization", "Bearer $apiKey")
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                    .build()

                HttpClientHolder.client.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException(parseErrorMessage(resp.code, raw)))
                    }
                    val json = JSONObject(raw)
                    val first = json.optJSONArray("data")?.optJSONObject(0)
                    val b64 = first?.optString("b64_json").orEmpty()
                    if (b64.isNotBlank()) {
                        val decoded = Base64.decode(b64, Base64.DEFAULT)
                        val bmp = BitmapFactory.decodeByteArray(decoded, 0, decoded.size)
                            ?: return@withContext Result.failure(IllegalStateException("Failed to decode image bytes."))
                        return@withContext Result.success(bmp)
                    }
                    val imageUrl = first?.optString("url").orEmpty()
                    if (imageUrl.isNotBlank()) {
                        val imgReq = Request.Builder().url(imageUrl).build()
                        HttpClientHolder.client.newCall(imgReq).execute().use { imgResp ->
                            val bytes = imgResp.body?.bytes()
                            val bmp = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                            if (bmp != null) return@withContext Result.success(bmp)
                        }
                    }
                    Result.failure(IllegalStateException("Provider did not return image data."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun testConnection(apiKey: String): ConnectionTestResult = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext ConnectionTestResult(ConnectionStatus.AUTH_ERROR, "API key is empty.")
        }
        try {
            if (providerId.supportsDynamicModels) {
                val req = Request.Builder()
                    .url("${providerId.baseUrl}/models")
                    .addHeader("Authorization", "Bearer $apiKey")
                    .apply {
                        if (providerId == AiProviderId.OPENROUTER) {
                            addHeader("HTTP-Referer", "https://nexai.app")
                            addHeader("X-Title", "Nex AI")
                        }
                    }
                    .get()
                    .build()
                HttpClientHolder.client.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    return@withContext when {
                        resp.isSuccessful -> {
                            val discovered = parseOpenAiModelsList(raw)
                            ConnectionTestResult(
                                status = ConnectionStatus.CONNECTED,
                                message = "Connected (${discovered.size} models found)",
                                discoveredModels = discovered
                            )
                        }
                        resp.code == 401 || resp.code == 403 ->
                            ConnectionTestResult(ConnectionStatus.AUTH_ERROR, parseErrorMessage(resp.code, raw))
                        resp.code == 429 ->
                            ConnectionTestResult(ConnectionStatus.RATE_LIMITED, parseErrorMessage(resp.code, raw))
                        else ->
                            ConnectionTestResult(ConnectionStatus.NETWORK_ERROR, parseErrorMessage(resp.code, raw))
                    }
                }
            } else {
                // Lightweight chat ping for providers without /models (Perplexity, Hugging Face router)
                val model = AiProviderRegistry.defaultModelFor(providerId).id
                val payload = JSONObject()
                    .put("model", model)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", "Hi")))
                    .put("max_tokens", 8)
                val req = Request.Builder()
                    .url("${providerId.baseUrl}/chat/completions")
                    .addHeader("Authorization", "Bearer $apiKey")
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                    .build()
                HttpClientHolder.client.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    return@withContext when {
                        resp.isSuccessful -> ConnectionTestResult(ConnectionStatus.CONNECTED, "Connected ($model)")
                        resp.code == 401 || resp.code == 403 -> ConnectionTestResult(ConnectionStatus.AUTH_ERROR, parseErrorMessage(resp.code, raw))
                        resp.code == 429 -> ConnectionTestResult(ConnectionStatus.RATE_LIMITED, parseErrorMessage(resp.code, raw))
                        else -> ConnectionTestResult(ConnectionStatus.NETWORK_ERROR, parseErrorMessage(resp.code, raw))
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ConnectionTestResult(ConnectionStatus.NETWORK_ERROR, e.localizedMessage ?: "Network error")
        }
    }

    private fun parseOpenAiModelsList(raw: String): List<AiModelInfo> {
        return try {
            val arr = JSONObject(raw).optJSONArray("data") ?: return emptyList()
            val list = mutableListOf<AiModelInfo>()
            for (i in 0 until minOf(arr.length(), 40)) {
                val id = arr.optJSONObject(i)?.optString("id").orEmpty()
                if (id.isNotBlank()) {
                    list.add(
                        AiModelInfo(
                            id = id,
                            displayName = id.substringAfterLast('/'),
                            providerId = providerId,
                            supportsVision = providerId.supportsVision && ("vision" in id || "4o" in id || "4.1" in id || "pixtral" in id || "claude" in id || "gemini" in id),
                            supportsImageGen = "dall-e" in id || "flux" in id || "gpt-image" in id
                        )
                    )
                }
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }
}

class AnthropicClaudeAdapter : RemoteProviderAdapter {

    override fun streamChat(
        apiKey: String,
        history: List<ChatTurnMessage>,
        config: AiRequestConfig
    ): Flow<AiStreamEvent> = flow {
        if (apiKey.isBlank()) {
            emit(AiStreamEvent.Error("Anthropic Claude API key is required. Add it in AI Providers settings.", isAuthError = true))
            return@flow
        }
        try {
            val messagesJson = JSONArray()
            history.forEach { msg ->
                val role = if (msg.role == "assistant") "assistant" else "user"
                val imageAtts = msg.attachments.filter { it.isImage && !it.base64Data.isNullOrBlank() }
                val docAtts = msg.attachments.filter { !it.isImage && !it.extractedText.isNullOrBlank() }
                val textBody = buildString {
                    append(msg.content)
                    docAtts.forEach { doc -> append("\n\n[Document: ${doc.displayName}]\n${doc.extractedText}") }
                }.ifBlank { "Analyze the attached content." }

                if (imageAtts.isNotEmpty()) {
                    val blocks = JSONArray()
                    imageAtts.forEach { img ->
                        blocks.put(
                            JSONObject()
                                .put("type", "image")
                                .put(
                                    "source",
                                    JSONObject()
                                        .put("type", "base64")
                                        .put("media_type", img.mimeType)
                                        .put("data", img.base64Data)
                                )
                        )
                    }
                    blocks.put(JSONObject().put("type", "text").put("text", textBody))
                    messagesJson.put(JSONObject().put("role", role).put("content", blocks))
                } else {
                    messagesJson.put(JSONObject().put("role", role).put("content", textBody))
                }
            }

            val body = JSONObject()
                .put("model", config.modelId)
                .put("max_tokens", config.maxTokens)
                .put("temperature", config.temperature.toDouble())
                .put("stream", config.stream)
                .put("messages", messagesJson)
                .apply {
                    if (!config.systemPrompt.isNullOrBlank()) {
                        put("system", config.systemPrompt)
                    }
                }

            val req = Request.Builder()
                .url("${AiProviderId.ANTHROPIC.baseUrl}/messages")
                .addHeader("x-api-key", apiKey)
                .addHeader("anthropic-version", "2023-06-01")
                .addHeader("Content-Type", "application/json")
                .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            HttpClientHolder.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val err = resp.body?.string().orEmpty()
                    emit(
                        AiStreamEvent.Error(
                            message = parseErrorMessage(resp.code, err),
                            isAuthError = resp.code == 401 || resp.code == 403,
                            isRateLimit = resp.code == 429
                        )
                    )
                    return@flow
                }
                val respBody = resp.body ?: run {
                    emit(AiStreamEvent.Error("Empty response from Anthropic."))
                    return@flow
                }
                if (config.stream) {
                    val accumulated = StringBuilder()
                    BufferedReader(InputStreamReader(respBody.byteStream())).use { reader ->
                        var line: String?
                        while (reader.readLine().also { line = it } != null) {
                            val trimmed = line?.trim().orEmpty()
                            if (!trimmed.startsWith("data:")) continue
                            val data = trimmed.removePrefix("data:").trim()
                            if (data.isEmpty() || data == "[DONE]") continue
                            try {
                                val evt = JSONObject(data)
                                if (evt.optString("type") == "content_block_delta") {
                                    val deltaText = evt.optJSONObject("delta")?.optString("text", "").orEmpty()
                                    if (deltaText.isNotEmpty()) {
                                        accumulated.append(deltaText)
                                        emit(AiStreamEvent.Delta(accumulated.toString()))
                                    }
                                }
                            } catch (_: Exception) {
                            }
                        }
                    }
                    val full = accumulated.toString()
                    if (full.isBlank()) emit(AiStreamEvent.Error("Anthropic returned an empty response."))
                    else emit(AiStreamEvent.Complete(full, config.modelId))
                } else {
                    val json = JSONObject(respBody.string())
                    val text = json.optJSONArray("content")?.optJSONObject(0)?.optString("text").orEmpty()
                    if (text.isBlank()) emit(AiStreamEvent.Error("Anthropic returned an empty response."))
                    else emit(AiStreamEvent.Complete(text, config.modelId))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emit(AiStreamEvent.Error("Claude error: ${e.localizedMessage ?: "Network failure"}"))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun testConnection(apiKey: String): ConnectionTestResult = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext ConnectionTestResult(ConnectionStatus.AUTH_ERROR, "API key is empty.")
        try {
            val req = Request.Builder()
                .url("${AiProviderId.ANTHROPIC.baseUrl}/models")
                .addHeader("x-api-key", apiKey)
                .addHeader("anthropic-version", "2023-06-01")
                .get()
                .build()
            HttpClientHolder.client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                when {
                    resp.isSuccessful -> {
                        val arr = JSONObject(raw).optJSONArray("data")
                        val models = mutableListOf<AiModelInfo>()
                        if (arr != null) {
                            for (i in 0 until arr.length()) {
                                val obj = arr.optJSONObject(i) ?: continue
                                val id = obj.optString("id")
                                val name = obj.optString("display_name", id)
                                if (id.isNotBlank()) {
                                    models.add(AiModelInfo(id, name, AiProviderId.ANTHROPIC, supportsVision = true, contextLabel = "200K"))
                                }
                            }
                        }
                        ConnectionTestResult(ConnectionStatus.CONNECTED, "Connected (${models.size} models)", models)
                    }
                    resp.code == 401 || resp.code == 403 -> ConnectionTestResult(ConnectionStatus.AUTH_ERROR, parseErrorMessage(resp.code, raw))
                    resp.code == 429 -> ConnectionTestResult(ConnectionStatus.RATE_LIMITED, parseErrorMessage(resp.code, raw))
                    else -> ConnectionTestResult(ConnectionStatus.NETWORK_ERROR, parseErrorMessage(resp.code, raw))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ConnectionTestResult(ConnectionStatus.NETWORK_ERROR, e.localizedMessage ?: "Network failure")
        }
    }
}

class CohereAdapter : RemoteProviderAdapter {

    override fun streamChat(
        apiKey: String,
        history: List<ChatTurnMessage>,
        config: AiRequestConfig
    ): Flow<AiStreamEvent> = flow {
        if (apiKey.isBlank()) {
            emit(AiStreamEvent.Error("Cohere API key is required. Add it in AI Providers settings.", isAuthError = true))
            return@flow
        }
        try {
            val messagesJson = JSONArray()
            if (!config.systemPrompt.isNullOrBlank()) {
                messagesJson.put(JSONObject().put("role", "system").put("content", config.systemPrompt))
            }
            history.forEach { msg ->
                val content = buildString {
                    append(msg.content)
                    msg.attachments.filter { !it.isImage && !it.extractedText.isNullOrBlank() }.forEach { doc ->
                        append("\n\n[Document: ${doc.displayName}]\n${doc.extractedText}")
                    }
                }
                messagesJson.put(JSONObject().put("role", msg.role).put("content", content))
            }

            val body = JSONObject()
                .put("model", config.modelId)
                .put("messages", messagesJson)
                .put("stream", config.stream)
                .put("temperature", config.temperature.toDouble())
                .put("max_tokens", config.maxTokens)

            val req = Request.Builder()
                .url("${AiProviderId.COHERE.baseUrl}/chat")
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            HttpClientHolder.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val err = resp.body?.string().orEmpty()
                    emit(
                        AiStreamEvent.Error(
                            message = parseErrorMessage(resp.code, err),
                            isAuthError = resp.code == 401 || resp.code == 403,
                            isRateLimit = resp.code == 429
                        )
                    )
                    return@flow
                }
                val respBody = resp.body ?: run {
                    emit(AiStreamEvent.Error("Empty response from Cohere."))
                    return@flow
                }
                if (config.stream) {
                    val accumulated = StringBuilder()
                    BufferedReader(InputStreamReader(respBody.byteStream())).use { reader ->
                        var line: String?
                        while (reader.readLine().also { line = it } != null) {
                            val trimmed = line?.trim().orEmpty()
                            if (!trimmed.startsWith("data:")) continue
                            val data = trimmed.removePrefix("data:").trim()
                            if (data.isEmpty() || data == "[DONE]") continue
                            try {
                                val evt = JSONObject(data)
                                if (evt.optString("type") == "content-delta") {
                                    val deltaText = evt.optJSONObject("delta")
                                        ?.optJSONObject("message")
                                        ?.optJSONObject("content")
                                        ?.optString("text", "")
                                        .orEmpty()
                                    if (deltaText.isNotEmpty()) {
                                        accumulated.append(deltaText)
                                        emit(AiStreamEvent.Delta(accumulated.toString()))
                                    }
                                }
                            } catch (_: Exception) {
                            }
                        }
                    }
                    val full = accumulated.toString()
                    if (full.isBlank()) emit(AiStreamEvent.Error("Cohere returned an empty response."))
                    else emit(AiStreamEvent.Complete(full, config.modelId))
                } else {
                    val json = JSONObject(respBody.string())
                    val text = json.optJSONObject("message")
                        ?.optJSONArray("content")
                        ?.optJSONObject(0)
                        ?.optString("text")
                        .orEmpty()
                    if (text.isBlank()) emit(AiStreamEvent.Error("Cohere returned an empty response."))
                    else emit(AiStreamEvent.Complete(text, config.modelId))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emit(AiStreamEvent.Error("Cohere error: ${e.localizedMessage ?: "Network failure"}"))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun testConnection(apiKey: String): ConnectionTestResult = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext ConnectionTestResult(ConnectionStatus.AUTH_ERROR, "API key is empty.")
        try {
            val req = Request.Builder()
                .url("https://api.cohere.com/v1/models")
                .addHeader("Authorization", "Bearer $apiKey")
                .get()
                .build()
            HttpClientHolder.client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                when {
                    resp.isSuccessful -> {
                        val arr = JSONObject(raw).optJSONArray("models")
                        val list = mutableListOf<AiModelInfo>()
                        if (arr != null) {
                            for (i in 0 until minOf(arr.length(), 25)) {
                                val name = arr.optJSONObject(i)?.optString("name").orEmpty()
                                if (name.isNotBlank()) list.add(AiModelInfo(name, name, AiProviderId.COHERE))
                            }
                        }
                        ConnectionTestResult(ConnectionStatus.CONNECTED, "Connected (${list.size} models)", list)
                    }
                    resp.code == 401 || resp.code == 403 -> ConnectionTestResult(ConnectionStatus.AUTH_ERROR, parseErrorMessage(resp.code, raw))
                    resp.code == 429 -> ConnectionTestResult(ConnectionStatus.RATE_LIMITED, parseErrorMessage(resp.code, raw))
                    else -> ConnectionTestResult(ConnectionStatus.NETWORK_ERROR, parseErrorMessage(resp.code, raw))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ConnectionTestResult(ConnectionStatus.NETWORK_ERROR, e.localizedMessage ?: "Network error")
        }
    }
}

private fun parseErrorMessage(code: Int, rawBody: String): String {
    val detail = try {
        val obj = JSONObject(rawBody)
        when {
            obj.has("error") -> {
                val err = obj.opt("error")
                if (err is JSONObject) err.optString("message", rawBody) else err?.toString().orEmpty()
            }
            obj.has("message") -> obj.optString("message", rawBody)
            else -> rawBody
        }
    } catch (_: Exception) {
        rawBody
    }.take(180).ifBlank { "HTTP $code" }

    return when (code) {
        401 -> "Invalid or expired API key (401): $detail"
        403 -> "Access denied (403): $detail"
        429 -> "Rate limit or quota exceeded (429): $detail"
        else -> "API error ($code): $detail"
    }
}
