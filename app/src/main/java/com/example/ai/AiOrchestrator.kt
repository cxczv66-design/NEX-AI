package com.example.ai

import android.graphics.Bitmap
import com.example.data.security.ApiKeyVault
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class AiOrchestrator(
    private val apiKeyVault: ApiKeyVault,
    private val firebaseGeminiAdapter: FirebaseGeminiAdapter = FirebaseGeminiAdapter()
) {

    private fun adapterFor(providerId: AiProviderId): RemoteProviderAdapter? = when (providerId) {
        AiProviderId.GEMINI -> null
        AiProviderId.ANTHROPIC -> AnthropicClaudeAdapter()
        AiProviderId.COHERE -> CohereAdapter()
        AiProviderId.OPENAI,
        AiProviderId.DEEPSEEK,
        AiProviderId.XAI,
        AiProviderId.MISTRAL,
        AiProviderId.PERPLEXITY,
        AiProviderId.GROQ,
        AiProviderId.OPENROUTER,
        AiProviderId.TOGETHER,
        AiProviderId.HUGGINGFACE -> OpenAiCompatibleAdapter(providerId)
    }

    fun streamChat(
        history: List<ChatTurnMessage>,
        config: AiRequestConfig
    ): Flow<AiStreamEvent> {
        if (config.providerId == AiProviderId.GEMINI) {
            return firebaseGeminiAdapter.streamChat(history, config)
        }
        val apiKey = apiKeyVault.getApiKey(config.providerId)
        val adapter = adapterFor(config.providerId)
            ?: return firebaseGeminiAdapter.streamChat(history, config)

        val latest = history.lastOrNull()
        val detectedUrls = latest?.let { WebUrlExtractor.extractUrls(it.content, maxUrls = 2) }.orEmpty()
        val needsClientWebContext = latest != null && (
            detectedUrls.isNotEmpty() ||
                (config.webSearch && config.providerId != AiProviderId.PERPLEXITY)
            )
        if (!needsClientWebContext) {
            return adapter.streamChat(apiKey, history, config)
        }

        return flow {
            emit(AiStreamEvent.SearchingWeb(WebUrlExtractor.stripUrls(latest!!.content).take(80)))
            val webCtx = WebSearchAndReaderService.prepareWebContext(
                userPrompt = latest.content,
                includeWebSearch = config.webSearch && config.providerId != AiProviderId.PERPLEXITY
            )
            val groundedHistory = if (webCtx.promptBlock.isNotBlank()) {
                history.dropLast(1) + latest.copy(
                    content = "${latest.content}\n\n${webCtx.promptBlock}"
                )
            } else history

            adapter.streamChat(apiKey, groundedHistory, config).collect { evt ->
                when (evt) {
                    is AiStreamEvent.Delta -> emit(
                        evt.copy(citations = WebCitationsCodec.deduplicate(webCtx.citations + evt.citations))
                    )
                    is AiStreamEvent.Complete -> emit(
                        evt.copy(citations = WebCitationsCodec.deduplicate(webCtx.citations + evt.citations))
                    )
                    else -> emit(evt)
                }
            }
        }
    }

    suspend fun generateImage(
        providerId: AiProviderId,
        modelId: String,
        prompt: String,
        referenceBitmap: Bitmap? = null
    ): Result<Bitmap> {
        return when (providerId) {
            AiProviderId.GEMINI -> firebaseGeminiAdapter.generateImage(prompt, referenceBitmap)
            AiProviderId.OPENAI, AiProviderId.TOGETHER -> {
                val key = apiKeyVault.getApiKey(providerId)
                OpenAiCompatibleAdapter(providerId).generateImage(key, prompt, modelId)
            }
            else -> firebaseGeminiAdapter.generateImage(prompt, referenceBitmap)
        }
    }

    suspend fun testConnection(providerId: AiProviderId, candidateKey: String? = null): ConnectionTestResult {
        if (providerId == AiProviderId.GEMINI) {
            return firebaseGeminiAdapter.testConnection()
        }
        val key = candidateKey ?: apiKeyVault.getApiKey(providerId)
        val adapter = adapterFor(providerId)
            ?: return ConnectionTestResult(ConnectionStatus.NETWORK_ERROR, "Unsupported provider")
        return adapter.testConnection(key)
    }
}
