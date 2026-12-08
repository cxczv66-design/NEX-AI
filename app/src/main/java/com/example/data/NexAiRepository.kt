package com.example.data

import android.content.Context
import com.example.ai.AiModelInfo
import com.example.ai.AiOrchestrator
import com.example.ai.AiProviderId
import com.example.ai.AiProviderRegistry
import com.example.ai.ConnectionStatus
import com.example.ai.ConnectionTestResult
import com.example.ai.UserMemoryCodec
import com.example.data.local.ArenaSessionEntity
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.data.local.NexAiDatabase
import com.example.data.local.ProviderConfigEntity
import com.example.data.local.SavedResponseEntity
import com.example.data.prefs.UserPreferences
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.security.ApiKeyVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class NexAiRepository(private val context: Context) {

    private val db = NexAiDatabase.getInstance(context)
    private val dao = db.nexAiDao()
    val prefsRepo = UserPreferencesRepository(context)
    val apiKeyVault = ApiKeyVault(context)
    val orchestrator = AiOrchestrator(apiKeyVault)
    val cloudSync by lazy { com.example.data.cloud.FirestoreSyncRepository(context) }

    val preferencesFlow: Flow<UserPreferences> = prefsRepo.preferencesFlow
    val conversationsFlow: Flow<List<ConversationEntity>> = dao.observeConversations()
    val providerConfigsFlow: Flow<List<ProviderConfigEntity>> = dao.observeProviderConfigs()
    val savedResponsesFlow: Flow<List<SavedResponseEntity>> = dao.observeSavedResponses()
    val arenaSessionsFlow: Flow<List<ArenaSessionEntity>> = dao.observeArenaSessions()

    fun observeMessages(conversationId: String): Flow<List<MessageEntity>> =
        dao.observeMessages(conversationId)

    suspend fun getMessagesOnce(conversationId: String): List<MessageEntity> =
        dao.getMessagesOnce(conversationId)

    suspend fun getConversation(id: String): ConversationEntity? =
        dao.getConversation(id)

    suspend fun createOrGetConversation(
        id: String = UUID.randomUUID().toString(),
        title: String,
        providerId: AiProviderId,
        modelId: String,
        toolId: String? = null
    ): ConversationEntity {
        val existing = dao.getConversation(id)
        if (existing != null) return existing
        val created = ConversationEntity(
            id = id,
            title = title,
            providerId = providerId.id,
            modelId = modelId,
            toolId = toolId
        )
        dao.upsertConversation(created)
        return created
    }

    suspend fun upsertConversation(conversation: ConversationEntity) =
        dao.upsertConversation(conversation)

    suspend fun renameConversation(id: String, title: String) =
        dao.renameConversation(id, title)

    suspend fun updateConversationModel(id: String, providerId: AiProviderId, modelId: String) =
        dao.updateConversationModel(id, providerId.id, modelId)

    suspend fun deleteConversation(id: String) =
        dao.deleteConversation(id)

    suspend fun clearAllConversations() =
        dao.clearAllConversations()

    suspend fun deleteConversationsOlderThan(cutoffTimestamp: Long) =
        dao.deleteConversationsOlderThan(cutoffTimestamp)

    suspend fun clearAllLocalRecords() {
        dao.clearAllConversations()
        dao.clearAllSavedResponses()
        dao.clearAllArenaSessions()
    }

    suspend fun saveMessage(message: MessageEntity) =
        dao.upsertMessage(message)

    suspend fun setMessageFeedback(messageId: String, feedback: Int) =
        dao.updateMessageFeedback(messageId, feedback)

    suspend fun deleteMessagesFrom(conversationId: String, fromTimestamp: Long) =
        dao.deleteMessagesFrom(conversationId, fromTimestamp)

    suspend fun deleteMessagesAfter(conversationId: String, afterTimestamp: Long) =
        dao.deleteMessagesAfter(conversationId, afterTimestamp)

    suspend fun saveResponseBookmark(
        title: String,
        content: String,
        providerId: String,
        modelId: String,
        category: String = "Chat",
        syncToCloud: Boolean = false
    ) {
        val id = UUID.randomUUID().toString()
        dao.insertSavedResponse(
            SavedResponseEntity(
                id = id,
                title = title,
                content = content,
                providerId = providerId,
                modelId = modelId,
                category = category
            )
        )
        if (syncToCloud) {
            cloudSync.upsertSavedBookmark(id, title, content, providerId, modelId, category)
        }
    }

    suspend fun upsertLocalSavedResponse(entity: SavedResponseEntity) {
        dao.insertSavedResponse(entity)
    }

    suspend fun deleteSavedResponse(id: String, syncToCloud: Boolean = false) {
        dao.deleteSavedResponse(id)
        if (syncToCloud) {
            cloudSync.deleteSavedBookmark(id)
        }
    }

    suspend fun saveArenaSession(prompt: String, resultsJson: String) {
        dao.insertArenaSession(
            ArenaSessionEntity(
                id = UUID.randomUUID().toString(),
                prompt = prompt,
                resultsJson = resultsJson
            )
        )
    }

    suspend fun deleteArenaSession(id: String) =
        dao.deleteArenaSession(id)

    suspend fun ensureDefaultProviderConfigs() {
        val existing = dao.observeProviderConfigs().first().associateBy { it.providerId }
        AiProviderId.entries.forEach { provider ->
            if (!existing.containsKey(provider.id)) {
                val defaultModel = AiProviderRegistry.defaultModelFor(provider).id
                val status = if (provider == AiProviderId.GEMINI) ConnectionStatus.BUILT_IN_READY else ConnectionStatus.UNTESTED
                val message = if (provider == AiProviderId.GEMINI) {
                    "Built-in Firebase AI Logic active"
                } else {
                    "Add API key to enable"
                }
                dao.upsertProviderConfig(
                    ProviderConfigEntity(
                        providerId = provider.id,
                        enabled = provider == AiProviderId.GEMINI,
                        selectedModelId = defaultModel,
                        connectionStatus = status.name,
                        statusMessage = message
                    )
                )
            }
        }
    }

    suspend fun saveProviderApiKey(providerId: AiProviderId, apiKey: String) {
        withContext(Dispatchers.IO) {
            apiKeyVault.saveApiKey(providerId, apiKey)
        }
        val current = dao.getProviderConfig(providerId.id) ?: ProviderConfigEntity(
            providerId = providerId.id,
            selectedModelId = AiProviderRegistry.defaultModelFor(providerId).id
        )
        dao.upsertProviderConfig(
            current.copy(
                enabled = apiKey.isNotBlank() || providerId == AiProviderId.GEMINI,
                connectionStatus = if (apiKey.isBlank()) ConnectionStatus.UNTESTED.name else current.connectionStatus,
                statusMessage = if (apiKey.isBlank()) "Key removed" else "Key saved securely",
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeProviderApiKey(providerId: AiProviderId) {
        withContext(Dispatchers.IO) { apiKeyVault.removeApiKey(providerId) }
        val current = dao.getProviderConfig(providerId.id)
        if (current != null) {
            dao.upsertProviderConfig(
                current.copy(
                    enabled = providerId == AiProviderId.GEMINI,
                    connectionStatus = if (providerId == AiProviderId.GEMINI) ConnectionStatus.BUILT_IN_READY.name else ConnectionStatus.UNTESTED.name,
                    statusMessage = if (providerId == AiProviderId.GEMINI) "Built-in Firebase AI Logic active" else "API key removed",
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun setProviderEnabled(providerId: AiProviderId, enabled: Boolean) {
        val current = dao.getProviderConfig(providerId.id) ?: ProviderConfigEntity(
            providerId = providerId.id,
            selectedModelId = AiProviderRegistry.defaultModelFor(providerId).id
        )
        dao.upsertProviderConfig(current.copy(enabled = enabled, updatedAt = System.currentTimeMillis()))
    }

    suspend fun setProviderModel(providerId: AiProviderId, modelId: String) {
        val current = dao.getProviderConfig(providerId.id) ?: ProviderConfigEntity(
            providerId = providerId.id,
            selectedModelId = modelId
        )
        dao.upsertProviderConfig(current.copy(selectedModelId = modelId, updatedAt = System.currentTimeMillis()))
    }

    suspend fun testProviderConnection(providerId: AiProviderId, candidateKey: String? = null): ConnectionTestResult {
        if (!candidateKey.isNullOrBlank()) {
            withContext(Dispatchers.IO) { apiKeyVault.saveApiKey(providerId, candidateKey) }
        }
        val result = orchestrator.testConnection(providerId, candidateKey)
        val current = dao.getProviderConfig(providerId.id) ?: ProviderConfigEntity(
            providerId = providerId.id,
            selectedModelId = AiProviderRegistry.defaultModelFor(providerId).id
        )
        val cachedModelsJson = if (result.discoveredModels.isNotEmpty()) {
            JSONArray().apply {
                result.discoveredModels.forEach { m ->
                    put(
                        JSONObject()
                            .put("id", m.id)
                            .put("name", m.displayName)
                            .put("vision", m.supportsVision)
                            .put("imageGen", m.supportsImageGen)
                    )
                }
            }.toString()
        } else current.cachedModelsJson

        dao.upsertProviderConfig(
            current.copy(
                enabled = result.status == ConnectionStatus.CONNECTED || result.status == ConnectionStatus.BUILT_IN_READY || current.enabled,
                cachedModelsJson = cachedModelsJson,
                connectionStatus = result.status.name,
                statusMessage = result.message,
                updatedAt = System.currentTimeMillis()
            )
        )
        return result
    }

    fun parseCachedModels(providerId: AiProviderId, cachedJson: String): List<AiModelInfo> {
        val defaults = AiProviderRegistry.defaultModelsFor(providerId)
        if (cachedJson.isBlank()) return defaults
        return try {
            val arr = JSONArray(cachedJson)
            val discovered = (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val id = obj.optString("id")
                if (id.isBlank()) null else AiModelInfo(
                    id = id,
                    displayName = obj.optString("name", id),
                    providerId = providerId,
                    supportsVision = obj.optBoolean("vision", false),
                    supportsImageGen = obj.optBoolean("imageGen", false)
                )
            }
            (defaults + discovered).distinctBy { it.id }
        } catch (_: Exception) {
            defaults
        }
    }

    suspend fun exportAllDataAsJson(): String = withContext(Dispatchers.IO) {
        val prefs = prefsRepo.preferencesFlow.first()
        val conversations = dao.observeConversations().first()
        val saved = dao.observeSavedResponses().first()
        val root = JSONObject()
        root.put("app", "Clon ai")
        root.put("exportedAt", System.currentTimeMillis())
        root.put("profile", JSONObject().put("name", prefs.userName).put("language", prefs.languageCode))
        root.put("customInstructions", prefs.customInstructions)
        root.put(
            "memories",
            JSONArray().apply {
                UserMemoryCodec.decode(prefs.memoryItemsJson).forEach { put(it.fact) }
            }
        )
        val convArr = JSONArray()
        conversations.forEach { conv ->
            val msgs = dao.getMessagesOnce(conv.id)
            val msgArr = JSONArray()
            msgs.forEach { m ->
                msgArr.put(
                    JSONObject()
                        .put("role", m.role)
                        .put("content", m.content)
                        .put("provider", m.providerId)
                        .put("model", m.modelId)
                        .put("createdAt", m.createdAt)
                )
            }
            convArr.put(
                JSONObject()
                    .put("id", conv.id)
                    .put("title", conv.title)
                    .put("providerId", conv.providerId)
                    .put("modelId", conv.modelId)
                    .put("messages", msgArr)
            )
        }
        root.put("conversations", convArr)
        root.put("savedResponsesCount", saved.size)
        root.toString(2)
    }
}
