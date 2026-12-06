package com.example.ai

object AiProviderRegistry {

    fun defaultModelsFor(providerId: AiProviderId): List<AiModelInfo> = when (providerId) {
        AiProviderId.GEMINI -> listOf(
            AiModelInfo("gemini-4-hydrogen", "Gemini 4 Hydrogen", providerId, supportsVision = true, contextLabel = "1M"),
            AiModelInfo("gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite", providerId, supportsVision = true, contextLabel = "1M"),
            AiModelInfo("gemini-3.8-flash", "Gemini 3.8 Flash", providerId, supportsVision = true, contextLabel = "1M"),
            AiModelInfo("gemini-4-argon", "Gemini 4 Argon", providerId, supportsVision = true, contextLabel = "1M"),
            AiModelInfo("gemini-nano-banana-2.1", "Nano Banana 2.1 (Image)", providerId, supportsVision = true, supportsImageGen = true, contextLabel = "Image")
        )
        AiProviderId.OPENAI -> listOf(
            AiModelInfo("gpt-4o-mini", "GPT-4o mini", providerId, supportsVision = true, contextLabel = "128K"),
            AiModelInfo("gpt-4o", "GPT-4o", providerId, supportsVision = true, contextLabel = "128K"),
            AiModelInfo("gpt-4.1", "GPT-4.1", providerId, supportsVision = true, contextLabel = "1M"),
            AiModelInfo("gpt-4.1-mini", "GPT-4.1 mini", providerId, supportsVision = true, contextLabel = "1M"),
            AiModelInfo("o3-mini", "o3-mini", providerId, supportsVision = false, contextLabel = "200K"),
            AiModelInfo("dall-e-3", "DALL-E 3 (Image)", providerId, supportsImageGen = true, contextLabel = "Image")
        )
        AiProviderId.ANTHROPIC -> listOf(
            AiModelInfo("claude-sonnet-4-20250514", "Claude Sonnet 4", providerId, supportsVision = true, contextLabel = "200K"),
            AiModelInfo("claude-3-7-sonnet-20250219", "Claude 3.7 Sonnet", providerId, supportsVision = true, contextLabel = "200K"),
            AiModelInfo("claude-3-5-haiku-20241022", "Claude 3.5 Haiku", providerId, supportsVision = true, contextLabel = "200K")
        )
        AiProviderId.DEEPSEEK -> listOf(
            AiModelInfo("deepseek-chat", "DeepSeek V3 (Chat)", providerId, contextLabel = "64K"),
            AiModelInfo("deepseek-reasoner", "DeepSeek R1 (Reasoner)", providerId, contextLabel = "64K")
        )
        AiProviderId.XAI -> listOf(
            AiModelInfo("grok-3-mini", "Grok 3 Mini", providerId, contextLabel = "131K"),
            AiModelInfo("grok-3", "Grok 3", providerId, contextLabel = "131K"),
            AiModelInfo("grok-2-vision-1212", "Grok 2 Vision", providerId, supportsVision = true, contextLabel = "32K")
        )
        AiProviderId.MISTRAL -> listOf(
            AiModelInfo("mistral-large-latest", "Mistral Large", providerId, contextLabel = "128K"),
            AiModelInfo("mistral-small-latest", "Mistral Small", providerId, contextLabel = "32K"),
            AiModelInfo("codestral-latest", "Codestral", providerId, contextLabel = "256K"),
            AiModelInfo("pixtral-12b-2409", "Pixtral 12B", providerId, supportsVision = true, contextLabel = "128K")
        )
        AiProviderId.COHERE -> listOf(
            AiModelInfo("command-a-03-2025", "Command A", providerId, contextLabel = "256K"),
            AiModelInfo("command-r-plus-08-2024", "Command R+", providerId, contextLabel = "128K"),
            AiModelInfo("command-r-08-2024", "Command R", providerId, contextLabel = "128K")
        )
        AiProviderId.PERPLEXITY -> listOf(
            AiModelInfo("sonar", "Sonar (Web Search)", providerId, contextLabel = "128K"),
            AiModelInfo("sonar-pro", "Sonar Pro (Deep Search)", providerId, contextLabel = "200K"),
            AiModelInfo("sonar-reasoning-pro", "Sonar Reasoning Pro", providerId, contextLabel = "128K")
        )
        AiProviderId.GROQ -> listOf(
            AiModelInfo("llama-3.3-70b-versatile", "Llama 3.3 70B", providerId, contextLabel = "128K"),
            AiModelInfo("llama-3.1-8b-instant", "Llama 3.1 8B Instant", providerId, contextLabel = "128K"),
            AiModelInfo("mixtral-8x7b-32768", "Mixtral 8x7B", providerId, contextLabel = "32K")
        )
        AiProviderId.OPENROUTER -> listOf(
            AiModelInfo("openai/gpt-4o-mini", "OpenAI GPT-4o mini", providerId, supportsVision = true, contextLabel = "128K"),
            AiModelInfo("anthropic/claude-sonnet-4", "Anthropic Claude Sonnet 4", providerId, supportsVision = true, contextLabel = "200K"),
            AiModelInfo("google/gemini-2.5-flash-preview", "Google Gemini Flash", providerId, supportsVision = true, contextLabel = "1M"),
            AiModelInfo("meta-llama/llama-3.3-70b-instruct", "Llama 3.3 70B Instruct", providerId, contextLabel = "128K")
        )
        AiProviderId.TOGETHER -> listOf(
            AiModelInfo("meta-llama/Llama-3.3-70B-Instruct-Turbo", "Llama 3.3 70B Turbo", providerId, contextLabel = "128K"),
            AiModelInfo("Qwen/Qwen2.5-72B-Instruct-Turbo", "Qwen 2.5 72B Turbo", providerId, contextLabel = "32K"),
            AiModelInfo("black-forest-labs/FLUX.1-schnell-Free", "FLUX.1 Schnell (Image)", providerId, supportsImageGen = true, contextLabel = "Image")
        )
        AiProviderId.HUGGINGFACE -> listOf(
            AiModelInfo("meta-llama/Llama-3.3-70B-Instruct", "Llama 3.3 70B Instruct", providerId, contextLabel = "128K"),
            AiModelInfo("Qwen/Qwen2.5-Coder-32B-Instruct", "Qwen 2.5 Coder 32B", providerId, contextLabel = "32K"),
            AiModelInfo("mistralai/Mistral-7B-Instruct-v0.3", "Mistral 7B v0.3", providerId, contextLabel = "32K")
        )
    }

    fun defaultModelFor(providerId: AiProviderId): AiModelInfo =
        defaultModelsFor(providerId).first()

    fun displayNameForModel(providerId: AiProviderId, modelId: String): String {
        return defaultModelsFor(providerId).firstOrNull { it.id == modelId }?.displayName
            ?: modelId.substringAfterLast('/')
    }
}
