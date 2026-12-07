package com.example.ai

import androidx.compose.ui.graphics.Color

enum class AiProviderId(
    val id: String,
    val displayName: String,
    val shortCode: String,
    val accentColorHex: Long,
    val baseUrl: String,
    val requiresUserApiKey: Boolean,
    val supportsStreaming: Boolean,
    val supportsVision: Boolean,
    val supportsImageGen: Boolean,
    val supportsDynamicModels: Boolean,
    val keyPlaceholder: String
) {
    GEMINI(
        id = "gemini",
        displayName = "Google Gemini",
        shortCode = "GM",
        accentColorHex = 0xFF4285F4,
        baseUrl = "firebase-ai-logic",
        requiresUserApiKey = false,
        supportsStreaming = true,
        supportsVision = true,
        supportsImageGen = true,
        supportsDynamicModels = false,
        keyPlaceholder = "Built-in via Firebase AI Logic (optional key)"
    ),
    OPENAI(
        id = "openai",
        displayName = "OpenAI",
        shortCode = "OA",
        accentColorHex = 0xFF10A37F,
        baseUrl = "https://api.openai.com/v1",
        requiresUserApiKey = true,
        supportsStreaming = true,
        supportsVision = true,
        supportsImageGen = true,
        supportsDynamicModels = true,
        keyPlaceholder = "sk-..."
    ),
    ANTHROPIC(
        id = "anthropic",
        displayName = "Anthropic Claude",
        shortCode = "CL",
        accentColorHex = 0xFFD97757,
        baseUrl = "https://api.anthropic.com/v1",
        requiresUserApiKey = true,
        supportsStreaming = true,
        supportsVision = true,
        supportsImageGen = false,
        supportsDynamicModels = true,
        keyPlaceholder = "sk-ant-..."
    ),
    DEEPSEEK(
        id = "deepseek",
        displayName = "DeepSeek",
        shortCode = "DS",
        accentColorHex = 0xFF4D6BFE,
        baseUrl = "https://api.deepseek.com/v1",
        requiresUserApiKey = true,
        supportsStreaming = true,
        supportsVision = false,
        supportsImageGen = false,
        supportsDynamicModels = true,
        keyPlaceholder = "sk-..."
    ),
    XAI(
        id = "xai",
        displayName = "xAI Grok",
        shortCode = "GK",
        accentColorHex = 0xFFE5E7EB,
        baseUrl = "https://api.x.ai/v1",
        requiresUserApiKey = true,
        supportsStreaming = true,
        supportsVision = true,
        supportsImageGen = false,
        supportsDynamicModels = true,
        keyPlaceholder = "xai-..."
    ),
    MISTRAL(
        id = "mistral",
        displayName = "Mistral AI",
        shortCode = "MS",
        accentColorHex = 0xFFFF7000,
        baseUrl = "https://api.mistral.ai/v1",
        requiresUserApiKey = true,
        supportsStreaming = true,
        supportsVision = true,
        supportsImageGen = false,
        supportsDynamicModels = true,
        keyPlaceholder = "..."
    ),
    COHERE(
        id = "cohere",
        displayName = "Cohere",
        shortCode = "CH",
        accentColorHex = 0xFF39594D,
        baseUrl = "https://api.cohere.com/v2",
        requiresUserApiKey = true,
        supportsStreaming = true,
        supportsVision = false,
        supportsImageGen = false,
        supportsDynamicModels = true,
        keyPlaceholder = "..."
    ),
    PERPLEXITY(
        id = "perplexity",
        displayName = "Perplexity",
        shortCode = "PX",
        accentColorHex = 0xFF20B2AA,
        baseUrl = "https://api.perplexity.ai",
        requiresUserApiKey = true,
        supportsStreaming = true,
        supportsVision = false,
        supportsImageGen = false,
        supportsDynamicModels = false,
        keyPlaceholder = "pplx-..."
    ),
    GROQ(
        id = "groq",
        displayName = "Groq",
        shortCode = "GQ",
        accentColorHex = 0xFFF55036,
        baseUrl = "https://api.groq.com/openai/v1",
        requiresUserApiKey = true,
        supportsStreaming = true,
        supportsVision = true,
        supportsImageGen = false,
        supportsDynamicModels = true,
        keyPlaceholder = "gsk_..."
    ),
    OPENROUTER(
        id = "openrouter",
        displayName = "OpenRouter",
        shortCode = "OR",
        accentColorHex = 0xFF6466F1,
        baseUrl = "https://openrouter.ai/api/v1",
        requiresUserApiKey = true,
        supportsStreaming = true,
        supportsVision = true,
        supportsImageGen = false,
        supportsDynamicModels = true,
        keyPlaceholder = "sk-or-..."
    ),
    TOGETHER(
        id = "together",
        displayName = "Together AI",
        shortCode = "TG",
        accentColorHex = 0xFF0EA5E9,
        baseUrl = "https://api.together.xyz/v1",
        requiresUserApiKey = true,
        supportsStreaming = true,
        supportsVision = true,
        supportsImageGen = true,
        supportsDynamicModels = true,
        keyPlaceholder = "..."
    ),
    HUGGINGFACE(
        id = "huggingface",
        displayName = "Hugging Face",
        shortCode = "HF",
        accentColorHex = 0xFFFFD21E,
        baseUrl = "https://router.huggingface.co/v1",
        requiresUserApiKey = true,
        supportsStreaming = true,
        supportsVision = true,
        supportsImageGen = false,
        supportsDynamicModels = false,
        keyPlaceholder = "hf_..."
    );

    val accentColor: Color
        get() = Color(accentColorHex)

    companion object {
        fun fromId(id: String): AiProviderId =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: GEMINI
    }
}

data class AiModelInfo(
    val id: String,
    val displayName: String,
    val providerId: AiProviderId,
    val supportsVision: Boolean = false,
    val supportsImageGen: Boolean = false,
    val contextLabel: String = "128K"
)

data class AiAttachment(
    val id: String,
    val displayName: String,
    val mimeType: String,
    val uriString: String,
    val isImage: Boolean,
    val base64Data: String? = null,
    val extractedText: String? = null
)

data class ChatTurnMessage(
    val role: String, // "user" | "assistant" | "system"
    val content: String,
    val attachments: List<AiAttachment> = emptyList()
)

data class AiRequestConfig(
    val providerId: AiProviderId,
    val modelId: String,
    val systemPrompt: String? = null,
    val temperature: Float = 0.7f,
    val maxTokens: Int = 4096,
    val stream: Boolean = true,
    val deepThinking: Boolean = false,
    val webSearch: Boolean = false
)

sealed interface AiStreamEvent {
    data class SearchingWeb(val query: String = "") : AiStreamEvent
    data class Delta(
        val text: String,
        val reasoningText: String = "",
        val citations: List<WebCitation> = emptyList(),
        val searchSuggestionsHtml: String = ""
    ) : AiStreamEvent
    data class Complete(
        val fullText: String,
        val modelUsed: String,
        val reachedTokenLimit: Boolean = false,
        val reasoningText: String = "",
        val citations: List<WebCitation> = emptyList(),
        val searchSuggestionsHtml: String = ""
    ) : AiStreamEvent
    data class Error(val message: String, val isAuthError: Boolean = false, val isRateLimit: Boolean = false) : AiStreamEvent
}

enum class ConnectionStatus {
    UNTESTED,
    CONNECTED,
    AUTH_ERROR,
    NETWORK_ERROR,
    RATE_LIMITED,
    BUILT_IN_READY
}

data class ConnectionTestResult(
    val status: ConnectionStatus,
    val message: String,
    val discoveredModels: List<AiModelInfo> = emptyList()
)

enum class AiToolType(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val subtitleEn: String,
    val subtitleAr: String,
    val systemPrompt: String
) {
    SPACE_DESIGNER(
        id = "space_designer",
        titleEn = "AI Space Designer Pro",
        titleAr = "مصمم المساحات الذكي",
        subtitleEn = "Interior architecture concepts, palettes & materials",
        subtitleAr = "تصاميم داخلية احترافية وتنسيق ألوان وخامات",
        systemPrompt = "You are AI Space Designer Pro, a senior luxury interior architect. Provide concrete architectural layouts, material palettes, lighting schemes, furniture specs, and color codes."
    ),
    IMAGE_GEN(
        id = "image_gen",
        titleEn = "AI Image Generation",
        titleAr = "توليد الصور بالذكاء الاصطناعي",
        subtitleEn = "Generate high-resolution visual concepts with AI",
        subtitleAr = "إنشاء صور وتصاميم عالية الدقة بالذكاء الاصطناعي",
        systemPrompt = "Generate vivid, high-detail visual artwork from the user's prompt."
    ),
    IMAGE_ANALYSIS(
        id = "image_analysis",
        titleEn = "AI Image Analysis",
        titleAr = "تحليل الصور الذكي",
        subtitleEn = "Inspect photos, UI screens, interiors & objects",
        subtitleAr = "تحليل الصور والمشاهد والواجهات بدقة عالية",
        systemPrompt = "You are a multimodal vision analyst. Describe details accurately, identify objects/materials/text, and answer the user's question thoroughly."
    ),
    TRANSLATOR(
        id = "translator",
        titleEn = "Translator",
        titleAr = "المترجم الذكي",
        subtitleEn = "Translate any languages with natural nuance",
        subtitleAr = "ترجمة احترافية دقيقة بين جميع اللغات",
        systemPrompt = "You are an expert multilingual translator. Preserve tone, idioms, and formatting accurately."
    ),
    WRITER(
        id = "writer",
        titleEn = "AI Writer",
        titleAr = "الكاتب الذكي",
        subtitleEn = "Create, rewrite, polish & summarize copy",
        subtitleAr = "إنشاء وإعادة صياغة وتدقيق النصوص باحترافية",
        systemPrompt = "You are an editorial AI Writer. Craft clear, engaging, publication-ready prose tailored to the requested tone and format."
    ),
    RESEARCHER(
        id = "researcher",
        titleEn = "AI Researcher",
        titleAr = "الباحث الذكي",
        subtitleEn = "Deep structured research, briefs & synthesis",
        subtitleAr = "بحث وتحليل متعمق وتقارير منظمة",
        systemPrompt = "You are a rigorous AI Research Analyst. Break down complex topics with structured headings, key takeaways, trade-offs, and clear reasoning."
    ),
    CODING(
        id = "coding",
        titleEn = "AI Coding Assistant",
        titleAr = "مساعد البرمجة الذكي",
        subtitleEn = "Architecture, clean code, debugging & reviews",
        subtitleAr = "كتابة الأكواد وحل الأخطاء ومراجعة البنية البرمجية",
        systemPrompt = "You are a principal software engineer. Provide production-ready code inside fenced markdown code blocks with concise explanations and edge-case notes."
    ),
    PDF_ASSISTANT(
        id = "pdf_assistant",
        titleEn = "AI PDF Assistant",
        titleAr = "مساعد ملفات PDF",
        subtitleEn = "Read, extract insights & summarize documents",
        subtitleAr = "قراءة وتحليل وتلخيص مستندات PDF",
        systemPrompt = "You are a document analysis specialist. Extract key facts, structured summaries, action items, and answer questions grounded in the uploaded document text."
    ),
    VOICE_ASSISTANT(
        id = "voice_assistant",
        titleEn = "AI Voice Assistant",
        titleAr = "المساعد الصوتي الذكي",
        subtitleEn = "Hands-free voice input with spoken AI replies",
        subtitleAr = "محادثة صوتية تفاعلية مع نطق الردود",
        systemPrompt = "You are a concise, natural conversational voice assistant. Keep answers clear, well-paced, and easy to listen to aloud."
    ),
    SUMMARIZER(
        id = "summarizer",
        titleEn = "AI Summarizer",
        titleAr = "الملخص الذكي",
        subtitleEn = "Distill long articles, notes & transcripts",
        subtitleAr = "تلخيص المقالات والملاحظات الطويلة في نقاط واضحة",
        systemPrompt = "You are an executive summarizer. Produce a crisp TL;DR followed by structured bullet takeaways and key metrics."
    );

    fun title(isArabic: Boolean): String = if (isArabic) titleAr else titleEn
    fun subtitle(isArabic: Boolean): String = if (isArabic) subtitleAr else subtitleEn
}
