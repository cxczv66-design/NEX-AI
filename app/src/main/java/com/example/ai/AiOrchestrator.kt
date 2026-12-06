package com.example.ai

import android.graphics.Bitmap
import com.example.data.security.ApiKeyVault
import kotlinx.coroutines.flow.Flow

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
        return adapter.streamChat(apiKey, history, config)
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
