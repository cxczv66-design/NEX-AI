package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ai.AiProviderId
import com.example.ai.UserMemoryCodec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nexAiDataStore: DataStore<Preferences> by preferencesDataStore(name = "nex_ai_preferences")

data class UserPreferences(
    val hasCompletedOnboarding: Boolean = false,
    val userName: String = "Clon Explorer",
    val userEmail: String = "guest@clonai.app",
    val userPhotoUrl: String = "",
    val languageCode: String = "en", // "en", "ar", "fr", "es", "de", "tr"
    val isDarkTheme: Boolean = false,
    val themeMode: String = "light", // "light", "dark", "auto"
    val accentColorId: String = "orange", // "orange", "amber", "green", "blue", "plum"
    val fontSizeScale: String = "medium", // "small", "medium", "large"
    val chatDensity: String = "cozy", // "compact", "cozy"
    val fontStyle: String = "sans", // "sans", "serif", "mono"
    val bubbleStyle: String = "rounded", // "rounded", "flat"
    val showChatAvatars: Boolean = true,
    val backgroundWaves: Boolean = true,
    val highContrast: Boolean = false,
    val reduceMotion: Boolean = false,
    val defaultProviderId: String = AiProviderId.GEMINI.id,
    val defaultModelId: String = "gemini-4-hydrogen",
    val temperature: Float = 0.7f,
    val maxTokens: Int = 4096,
    val streamResponses: Boolean = true,
    val saveConversationHistory: Boolean = true,
    val memoryEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val favoriteAssistants: Set<String> = setOf("translator", "space_designer", "coding"),
    val customInstructions: String = "",
    val memoryItemsJson: String = "",
    val deepThinkingEnabled: Boolean = false,
    val webSearchEnabled: Boolean = false,
    val aiResponseMode: String = "balanced", // "fast", "balanced", "creative"
    val codeFileToolsEnabled: Boolean = true,
    val voiceStyle: String = "natural", // "natural", "warm", "clear", "crisp"
    val hapticFeedbackEnabled: Boolean = true,
    val autoScrollChat: Boolean = true,
    val improveModelEnabled: Boolean = false,
    val autoDeleteDays: Int = 0, // 0 = Off, 7, 30
    val autoDetectLanguage: Boolean = true,
    val responseLanguageMode: String = "match" // "match", "en", "ar", "fr", "es", "de", "tr"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_PHOTO_URL = stringPreferencesKey("user_photo_url")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR_ID = stringPreferencesKey("accent_color_id")
        val FONT_SIZE_SCALE = stringPreferencesKey("font_size_scale")
        val CHAT_DENSITY = stringPreferencesKey("chat_density")
        val FONT_STYLE = stringPreferencesKey("font_style")
        val BUBBLE_STYLE = stringPreferencesKey("bubble_style")
        val SHOW_CHAT_AVATARS = booleanPreferencesKey("show_chat_avatars")
        val BACKGROUND_WAVES = booleanPreferencesKey("background_waves")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val DEFAULT_PROVIDER_ID = stringPreferencesKey("default_provider_id")
        val DEFAULT_MODEL_ID = stringPreferencesKey("default_model_id")
        val TEMPERATURE = floatPreferencesKey("temperature")
        val MAX_TOKENS = intPreferencesKey("max_tokens")
        val STREAM_RESPONSES = booleanPreferencesKey("stream_responses")
        val SAVE_HISTORY = booleanPreferencesKey("save_history")
        val MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val FAVORITE_ASSISTANTS = stringSetPreferencesKey("favorite_assistants")
        val CUSTOM_INSTRUCTIONS = stringPreferencesKey("custom_instructions")
        val MEMORY_ITEMS_JSON = stringPreferencesKey("memory_items_json")
        val DEEP_THINKING_ENABLED = booleanPreferencesKey("deep_thinking_enabled")
        val WEB_SEARCH_ENABLED = booleanPreferencesKey("web_search_enabled")
        val AI_RESPONSE_MODE = stringPreferencesKey("ai_response_mode")
        val CODE_FILE_TOOLS_ENABLED = booleanPreferencesKey("code_file_tools_enabled")
        val VOICE_STYLE = stringPreferencesKey("voice_style")
        val HAPTIC_FEEDBACK_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")
        val AUTO_SCROLL_CHAT = booleanPreferencesKey("auto_scroll_chat")
        val IMPROVE_MODEL_ENABLED = booleanPreferencesKey("improve_model_enabled")
        val AUTO_DELETE_DAYS = intPreferencesKey("auto_delete_days")
        val AUTO_DETECT_LANGUAGE = booleanPreferencesKey("auto_detect_language")
        val RESPONSE_LANGUAGE_MODE = stringPreferencesKey("response_language_mode")
    }

    val preferencesFlow: Flow<UserPreferences> = context.nexAiDataStore.data.map { prefs ->
        val legacyDark = prefs[Keys.IS_DARK_THEME] ?: false
        val themeMode = prefs[Keys.THEME_MODE] ?: if (legacyDark) "dark" else "light"
        UserPreferences(
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
            userName = prefs[Keys.USER_NAME] ?: "Clon Explorer",
            userEmail = prefs[Keys.USER_EMAIL] ?: "guest@clonai.app",
            userPhotoUrl = prefs[Keys.USER_PHOTO_URL] ?: "",
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
            isDarkTheme = themeMode == "dark",
            themeMode = themeMode,
            accentColorId = prefs[Keys.ACCENT_COLOR_ID] ?: "orange",
            fontSizeScale = prefs[Keys.FONT_SIZE_SCALE] ?: "medium",
            chatDensity = prefs[Keys.CHAT_DENSITY] ?: "cozy",
            fontStyle = prefs[Keys.FONT_STYLE] ?: "sans",
            bubbleStyle = prefs[Keys.BUBBLE_STYLE] ?: "rounded",
            showChatAvatars = prefs[Keys.SHOW_CHAT_AVATARS] ?: true,
            backgroundWaves = prefs[Keys.BACKGROUND_WAVES] ?: true,
            highContrast = prefs[Keys.HIGH_CONTRAST] ?: false,
            reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false,
            defaultProviderId = prefs[Keys.DEFAULT_PROVIDER_ID] ?: AiProviderId.GEMINI.id,
            defaultModelId = prefs[Keys.DEFAULT_MODEL_ID] ?: "gemini-4-hydrogen",
            temperature = prefs[Keys.TEMPERATURE] ?: 0.7f,
            maxTokens = prefs[Keys.MAX_TOKENS] ?: 4096,
            streamResponses = prefs[Keys.STREAM_RESPONSES] ?: true,
            saveConversationHistory = prefs[Keys.SAVE_HISTORY] ?: true,
            memoryEnabled = prefs[Keys.MEMORY_ENABLED] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            favoriteAssistants = prefs[Keys.FAVORITE_ASSISTANTS]
                ?: setOf("translator", "space_designer", "coding"),
            customInstructions = prefs[Keys.CUSTOM_INSTRUCTIONS] ?: "",
            memoryItemsJson = prefs[Keys.MEMORY_ITEMS_JSON] ?: "",
            deepThinkingEnabled = prefs[Keys.DEEP_THINKING_ENABLED] ?: false,
            webSearchEnabled = prefs[Keys.WEB_SEARCH_ENABLED] ?: false,
            aiResponseMode = prefs[Keys.AI_RESPONSE_MODE] ?: "balanced",
            codeFileToolsEnabled = prefs[Keys.CODE_FILE_TOOLS_ENABLED] ?: true,
            voiceStyle = prefs[Keys.VOICE_STYLE] ?: "natural",
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK_ENABLED] ?: true,
            autoScrollChat = prefs[Keys.AUTO_SCROLL_CHAT] ?: true,
            improveModelEnabled = prefs[Keys.IMPROVE_MODEL_ENABLED] ?: false,
            autoDeleteDays = prefs[Keys.AUTO_DELETE_DAYS] ?: 0,
            autoDetectLanguage = prefs[Keys.AUTO_DETECT_LANGUAGE] ?: true,
            responseLanguageMode = prefs[Keys.RESPONSE_LANGUAGE_MODE] ?: "match"
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.nexAiDataStore.edit { it[Keys.HAS_COMPLETED_ONBOARDING] = completed }
    }

    suspend fun updateProfile(name: String, email: String, photoUrl: String? = null) {
        context.nexAiDataStore.edit {
            if (name.isNotBlank()) it[Keys.USER_NAME] = name.trim()
            if (email.isNotBlank()) it[Keys.USER_EMAIL] = email.trim()
            if (photoUrl != null) it[Keys.USER_PHOTO_URL] = photoUrl
        }
    }

    suspend fun resetProfileToGuest() {
        context.nexAiDataStore.edit {
            it[Keys.USER_NAME] = "Clon Explorer"
            it[Keys.USER_EMAIL] = "guest@clonai.app"
            it[Keys.USER_PHOTO_URL] = ""
        }
    }

    suspend fun setLanguage(code: String) {
        context.nexAiDataStore.edit { it[Keys.LANGUAGE_CODE] = code }
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.nexAiDataStore.edit {
            it[Keys.IS_DARK_THEME] = isDark
            it[Keys.THEME_MODE] = if (isDark) "dark" else "light"
        }
    }

    suspend fun setThemeMode(mode: String) {
        context.nexAiDataStore.edit {
            it[Keys.THEME_MODE] = mode
            it[Keys.IS_DARK_THEME] = mode == "dark"
        }
    }

    suspend fun setAccentColorId(id: String) {
        context.nexAiDataStore.edit { it[Keys.ACCENT_COLOR_ID] = id }
    }

    suspend fun setFontSizeScale(scale: String) {
        context.nexAiDataStore.edit { it[Keys.FONT_SIZE_SCALE] = scale }
    }

    suspend fun setChatDensity(density: String) {
        context.nexAiDataStore.edit { it[Keys.CHAT_DENSITY] = density }
    }

    suspend fun setFontStyle(style: String) {
        context.nexAiDataStore.edit { it[Keys.FONT_STYLE] = style }
    }

    suspend fun setBubbleStyle(style: String) {
        context.nexAiDataStore.edit { it[Keys.BUBBLE_STYLE] = style }
    }

    suspend fun setShowChatAvatars(show: Boolean) {
        context.nexAiDataStore.edit { it[Keys.SHOW_CHAT_AVATARS] = show }
    }

    suspend fun setBackgroundWaves(enabled: Boolean) {
        context.nexAiDataStore.edit { it[Keys.BACKGROUND_WAVES] = enabled }
    }

    suspend fun setHighContrast(enabled: Boolean) {
        context.nexAiDataStore.edit { it[Keys.HIGH_CONTRAST] = enabled }
    }

    suspend fun setReduceMotion(enabled: Boolean) {
        context.nexAiDataStore.edit { it[Keys.REDUCE_MOTION] = enabled }
    }

    suspend fun setDefaultModel(providerId: String, modelId: String) {
        context.nexAiDataStore.edit {
            it[Keys.DEFAULT_PROVIDER_ID] = providerId
            it[Keys.DEFAULT_MODEL_ID] = modelId
        }
    }

    suspend fun setChatParams(temperature: Float, maxTokens: Int, stream: Boolean) {
        context.nexAiDataStore.edit {
            it[Keys.TEMPERATURE] = temperature
            it[Keys.MAX_TOKENS] = maxTokens
            it[Keys.STREAM_RESPONSES] = stream
        }
    }

    suspend fun setPrivacySettings(saveHistory: Boolean, memoryEnabled: Boolean, notifications: Boolean) {
        context.nexAiDataStore.edit {
            it[Keys.SAVE_HISTORY] = saveHistory
            it[Keys.MEMORY_ENABLED] = memoryEnabled
            it[Keys.NOTIFICATIONS_ENABLED] = notifications
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.nexAiDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setAiResponseMode(mode: String) {
        context.nexAiDataStore.edit {
            it[Keys.AI_RESPONSE_MODE] = mode
            it[Keys.TEMPERATURE] = when (mode.lowercase()) {
                "fast" -> 0.35f
                "creative" -> 0.95f
                else -> 0.7f
            }
        }
    }

    suspend fun setCodeFileToolsEnabled(enabled: Boolean) {
        context.nexAiDataStore.edit { it[Keys.CODE_FILE_TOOLS_ENABLED] = enabled }
    }

    suspend fun setVoiceStyle(style: String) {
        context.nexAiDataStore.edit { it[Keys.VOICE_STYLE] = style }
    }

    suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        context.nexAiDataStore.edit { it[Keys.HAPTIC_FEEDBACK_ENABLED] = enabled }
    }

    suspend fun setAutoScrollChat(enabled: Boolean) {
        context.nexAiDataStore.edit { it[Keys.AUTO_SCROLL_CHAT] = enabled }
    }

    suspend fun setImproveModelEnabled(enabled: Boolean) {
        context.nexAiDataStore.edit { it[Keys.IMPROVE_MODEL_ENABLED] = enabled }
    }

    suspend fun setAutoDeleteDays(days: Int) {
        context.nexAiDataStore.edit { it[Keys.AUTO_DELETE_DAYS] = days }
    }

    suspend fun setAutoDetectLanguage(enabled: Boolean) {
        context.nexAiDataStore.edit { it[Keys.AUTO_DETECT_LANGUAGE] = enabled }
    }

    suspend fun setResponseLanguageMode(mode: String) {
        context.nexAiDataStore.edit { it[Keys.RESPONSE_LANGUAGE_MODE] = mode }
    }

    suspend fun toggleFavoriteAssistant(toolId: String) {
        context.nexAiDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_ASSISTANTS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(toolId)) current.remove(toolId)
            prefs[Keys.FAVORITE_ASSISTANTS] = current
        }
    }

    suspend fun setDeepThinkingEnabled(enabled: Boolean) {
        context.nexAiDataStore.edit { it[Keys.DEEP_THINKING_ENABLED] = enabled }
    }

    suspend fun setWebSearchEnabled(enabled: Boolean) {
        context.nexAiDataStore.edit { it[Keys.WEB_SEARCH_ENABLED] = enabled }
    }

    suspend fun setCustomInstructions(instructions: String) {
        context.nexAiDataStore.edit {
            it[Keys.CUSTOM_INSTRUCTIONS] = instructions.trim().take(1200)
        }
    }

    suspend fun addMemoryFact(fact: String, category: String = "general"): Boolean {
        var added = false
        context.nexAiDataStore.edit { prefs ->
            val current = UserMemoryCodec.decode(prefs[Keys.MEMORY_ITEMS_JSON].orEmpty())
            val next = UserMemoryCodec.addFact(current, fact, category)
            if (next.size > current.size) {
                added = true
                prefs[Keys.MEMORY_ITEMS_JSON] = UserMemoryCodec.encode(next)
            }
        }
        return added
    }

    suspend fun removeMemoryFact(id: String) {
        context.nexAiDataStore.edit { prefs ->
            val current = UserMemoryCodec.decode(prefs[Keys.MEMORY_ITEMS_JSON].orEmpty())
            val next = UserMemoryCodec.removeFact(current, id)
            prefs[Keys.MEMORY_ITEMS_JSON] = UserMemoryCodec.encode(next)
        }
    }

    suspend fun clearMemoryFacts() {
        context.nexAiDataStore.edit { it[Keys.MEMORY_ITEMS_JSON] = "" }
    }
}
