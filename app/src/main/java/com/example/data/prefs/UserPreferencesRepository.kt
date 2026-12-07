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
    val userName: String = "Hunter James",
    val userEmail: String = "hunter.james@nexai.app",
    val userPhotoUrl: String = "",
    val languageCode: String = "en", // "en" or "ar"
    val isDarkTheme: Boolean = true,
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
    val webSearchEnabled: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_PHOTO_URL = stringPreferencesKey("user_photo_url")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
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
    }

    val preferencesFlow: Flow<UserPreferences> = context.nexAiDataStore.data.map { prefs ->
        UserPreferences(
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
            userName = prefs[Keys.USER_NAME] ?: "Hunter James",
            userEmail = prefs[Keys.USER_EMAIL] ?: "hunter.james@nexai.app",
            userPhotoUrl = prefs[Keys.USER_PHOTO_URL] ?: "",
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
            isDarkTheme = prefs[Keys.IS_DARK_THEME] ?: true,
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
            webSearchEnabled = prefs[Keys.WEB_SEARCH_ENABLED] ?: false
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

    suspend fun setLanguage(code: String) {
        context.nexAiDataStore.edit { it[Keys.LANGUAGE_CODE] = code }
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.nexAiDataStore.edit { it[Keys.IS_DARK_THEME] = isDark }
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
