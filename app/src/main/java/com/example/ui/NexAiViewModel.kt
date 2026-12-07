package com.example.ui

import android.app.Application
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiAttachment
import com.example.ai.AiModelInfo
import com.example.ai.AiProviderId
import com.example.ai.AiProviderRegistry
import com.example.ai.AiRequestConfig
import com.example.ai.AiStreamEvent
import com.example.ai.AiToolType
import com.example.ai.AttachmentProcessor
import com.example.ai.ChatTurnMessage
import com.example.ai.ConnectionStatus
import com.example.ai.ConnectionTestResult
import com.example.data.NexAiRepository
import com.example.data.local.ArenaSessionEntity
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.data.local.ProviderConfigEntity
import com.example.data.local.SavedResponseEntity
import com.example.data.prefs.UserPreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

data class ArenaModelSlot(
    val providerId: AiProviderId,
    val modelId: String,
    val displayName: String,
    val isLoading: Boolean = false,
    val responseText: String = "",
    val errorMessage: String? = null
)

data class ToolWorkspaceState(
    val tool: AiToolType = AiToolType.SPACE_DESIGNER,
    val isLoading: Boolean = false,
    val outputText: String = "",
    val generatedImagePath: String? = null,
    val errorMessage: String? = null
)

class NexAiViewModel(application: Application) : AndroidViewModel(application), TextToSpeech.OnInitListener {

    val repository = NexAiRepository(application)

    val preferences: StateFlow<UserPreferences> = repository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    val conversations: StateFlow<List<ConversationEntity>> = repository.conversationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val providerConfigs: StateFlow<List<ProviderConfigEntity>> = repository.providerConfigsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedResponses: StateFlow<List<SavedResponseEntity>> = repository.savedResponsesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val arenaSessions: StateFlow<List<ArenaSessionEntity>> = repository.arenaSessionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _activeMessages = MutableStateFlow<List<MessageEntity>>(emptyList())
    val activeMessages: StateFlow<List<MessageEntity>> = _activeMessages.asStateFlow()

    private val _streamingMessage = MutableStateFlow<String?>(null)
    val streamingMessage: StateFlow<String?> = _streamingMessage.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _activeProvider = MutableStateFlow(AiProviderId.GEMINI)
    val activeProvider: StateFlow<AiProviderId> = _activeProvider.asStateFlow()

    private val _activeModelId = MutableStateFlow("gemini-4-hydrogen")
    val activeModelId: StateFlow<String> = _activeModelId.asStateFlow()

    private val _pendingAttachments = MutableStateFlow<List<AiAttachment>>(emptyList())
    val pendingAttachments: StateFlow<List<AiAttachment>> = _pendingAttachments.asStateFlow()

    private val _configuredKeysMap = MutableStateFlow<Map<AiProviderId, Boolean>>(emptyMap())
    val configuredKeysMap: StateFlow<Map<AiProviderId, Boolean>> = _configuredKeysMap.asStateFlow()

    private val _testingProvider = MutableStateFlow<AiProviderId?>(null)
    val testingProvider: StateFlow<AiProviderId?> = _testingProvider.asStateFlow()

    private val _speakingMessageId = MutableStateFlow<String?>(null)
    val speakingMessageId: StateFlow<String?> = _speakingMessageId.asStateFlow()

    private val _arenaSlots = MutableStateFlow<List<ArenaModelSlot>>(emptyList())
    val arenaSlots: StateFlow<List<ArenaModelSlot>> = _arenaSlots.asStateFlow()

    private val _toolState = MutableStateFlow(ToolWorkspaceState())
    val toolState: StateFlow<ToolWorkspaceState> = _toolState.asStateFlow()

    private var messageObserverJob: Job? = null
    private var activeChatStreamJob: Job? = null
    private var cloudSyncJob: Job? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val _cloudSyncError = MutableStateFlow<String?>(null)
    val cloudSyncError: StateFlow<String?> = _cloudSyncError.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultProviderConfigs()
            refreshKeyAvailability()
            preferences.collectLatest { prefs ->
                if (_activeConversationId.value == null) {
                    _activeProvider.value = AiProviderId.fromId(prefs.defaultProviderId)
                    _activeModelId.value = prefs.defaultModelId
                }
            }
        }
        tts = TextToSpeech(application, this)
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
    }

    override fun onCleared() {
        tts?.stop()
        tts?.shutdown()
        super.onCleared()
    }

    fun refreshKeyAvailability() {
        val map = AiProviderId.entries.associateWith { provider ->
            !provider.requiresUserApiKey || repository.apiKeyVault.hasApiKey(provider)
        }
        _configuredKeysMap.value = map
    }

    fun completeOnboarding() {
        viewModelScope.launch { repository.prefsRepo.setOnboardingCompleted(true) }
    }

    fun updateProfile(name: String, email: String, photoUrl: String? = null) {
        viewModelScope.launch {
            repository.prefsRepo.updateProfile(name, email, photoUrl)
            val user = runCatching { Firebase.auth.currentUser }.getOrNull()
            if (user != null) {
                val prefs = preferences.value
                repository.cloudSync.syncSignedInProfile(
                    displayName = name.ifBlank { prefs.userName },
                    email = email.ifBlank { prefs.userEmail },
                    photoUrl = photoUrl ?: prefs.userPhotoUrl.takeIf { it.isNotBlank() },
                    languageCode = prefs.languageCode,
                    defaultProviderId = prefs.defaultProviderId,
                    defaultModelId = prefs.defaultModelId
                )
            }
        }
    }

    fun syncAuthenticatedUser(user: FirebaseUser?) {
        cloudSyncJob?.cancel()
        if (user == null || user.uid.isBlank()) return
        cloudSyncJob = viewModelScope.launch {
            val prefs = repository.preferencesFlow.first()
            val resolvedName = user.displayName?.takeIf { it.isNotBlank() } ?: prefs.userName
            val resolvedEmail = user.email?.takeIf { it.isNotBlank() } ?: prefs.userEmail
            val resolvedPhoto = user.photoUrl?.toString().orEmpty()
            repository.prefsRepo.updateProfile(resolvedName, resolvedEmail, resolvedPhoto)
            repository.cloudSync.syncSignedInProfile(
                displayName = resolvedName,
                email = resolvedEmail,
                photoUrl = resolvedPhoto.takeIf { it.isNotBlank() },
                languageCode = prefs.languageCode,
                defaultProviderId = prefs.defaultProviderId,
                defaultModelId = prefs.defaultModelId
            )
            repository.cloudSync.observeSavedBookmarks()
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    _cloudSyncError.value = (firestoreError ?: error).localizedMessage
                }
                .collectLatest { bookmarks ->
                    bookmarks.forEach { item ->
                        repository.upsertLocalSavedResponse(
                            SavedResponseEntity(
                                id = item.id,
                                title = item.title,
                                content = item.content,
                                providerId = item.providerId,
                                modelId = item.modelId,
                                category = item.category
                            )
                        )
                    }
                }
        }
    }

    fun stopCloudSync() {
        cloudSyncJob?.cancel()
        cloudSyncJob = null
    }

    fun setLanguage(code: String) {
        viewModelScope.launch { repository.prefsRepo.setLanguage(code) }
    }

    fun setDarkTheme(isDark: Boolean) {
        viewModelScope.launch { repository.prefsRepo.setDarkTheme(isDark) }
    }

    fun setChatParams(temperature: Float, maxTokens: Int, stream: Boolean) {
        viewModelScope.launch { repository.prefsRepo.setChatParams(temperature, maxTokens, stream) }
    }

    fun setPrivacySettings(saveHistory: Boolean, memoryEnabled: Boolean, notifications: Boolean) {
        viewModelScope.launch { repository.prefsRepo.setPrivacySettings(saveHistory, memoryEnabled, notifications) }
    }

    fun toggleFavoriteAssistant(toolId: String) {
        viewModelScope.launch { repository.prefsRepo.toggleFavoriteAssistant(toolId) }
    }

    fun selectActiveModel(providerId: AiProviderId, modelId: String, saveAsDefault: Boolean = false) {
        _activeProvider.value = providerId
        _activeModelId.value = modelId
        viewModelScope.launch {
            _activeConversationId.value?.let { convId ->
                repository.updateConversationModel(convId, providerId, modelId)
            }
            if (saveAsDefault) {
                repository.prefsRepo.setDefaultModel(providerId.id, modelId)
            }
        }
    }

    fun startNewConversation(initialToolId: String? = null) {
        activeChatStreamJob?.cancel()
        messageObserverJob?.cancel()
        _activeConversationId.value = null
        _activeMessages.value = emptyList()
        _streamingMessage.value = null
        _isSending.value = false
        val prefs = preferences.value
        _activeProvider.value = AiProviderId.fromId(prefs.defaultProviderId)
        _activeModelId.value = prefs.defaultModelId
    }

    fun openConversation(conversationId: String) = openConversation(conversationId, cancelActiveStream = true)

    private fun openConversation(conversationId: String, cancelActiveStream: Boolean) {
        // sendChatMessage() calls this from inside its own coroutine when it creates a new chat.
        // Cancelling activeChatStreamJob there would cancel the sender itself (message lost, no reply).
        if (cancelActiveStream) {
            activeChatStreamJob?.cancel()
            _streamingMessage.value = null
            _isSending.value = false
        }
        _activeConversationId.value = conversationId
        messageObserverJob?.cancel()
        messageObserverJob = viewModelScope.launch {
            val conv = repository.getConversation(conversationId)
            if (conv != null) {
                _activeProvider.value = AiProviderId.fromId(conv.providerId)
                _activeModelId.value = conv.modelId
            }
            repository.observeMessages(conversationId).collectLatest { list ->
                _activeMessages.value = list
            }
        }
    }

    fun renameConversation(id: String, newTitle: String) {
        if (newTitle.isBlank()) return
        viewModelScope.launch { repository.renameConversation(id, newTitle.trim()) }
    }

    fun deleteConversation(id: String) {
        viewModelScope.launch {
            repository.deleteConversation(id)
            if (_activeConversationId.value == id) {
                startNewConversation()
            }
        }
    }

    fun clearAllConversations() {
        viewModelScope.launch {
            repository.clearAllConversations()
            startNewConversation()
        }
    }

    fun attachImageUri(uri: Uri) {
        viewModelScope.launch {
            val att = AttachmentProcessor.processImageUri(getApplication(), uri)
            if (att != null) {
                _pendingAttachments.update { it + att }
            }
        }
    }

    fun attachDocumentUri(uri: Uri) {
        viewModelScope.launch {
            val att = AttachmentProcessor.processDocumentUri(getApplication(), uri)
            if (att != null) {
                _pendingAttachments.update { it + att }
            }
        }
    }

    fun removePendingAttachment(id: String) {
        _pendingAttachments.update { list -> list.filterNot { it.id == id } }
    }

    fun sendChatMessage(
        rawPrompt: String,
        systemPromptOverride: String? = null,
        toolId: String? = null
    ) {
        val attachments = _pendingAttachments.value
        val prompt = rawPrompt.trim()
        if (prompt.isBlank() && attachments.isEmpty()) return
        if (_isSending.value) return

        val provider = _activeProvider.value
        val modelId = _activeModelId.value
        val prefs = preferences.value

        activeChatStreamJob?.cancel()
        activeChatStreamJob = viewModelScope.launch {
            _isSending.value = true
            _streamingMessage.value = ""
            _pendingAttachments.value = emptyList()

            val convId = _activeConversationId.value ?: UUID.randomUUID().toString().also { newId ->
                val title = prompt.ifBlank { attachments.firstOrNull()?.displayName ?: "New Chat" }.take(44)
                repository.createOrGetConversation(
                    id = newId,
                    title = title,
                    providerId = provider,
                    modelId = modelId,
                    toolId = toolId
                )
                openConversation(newId, cancelActiveStream = false)
                _isSending.value = true
                _streamingMessage.value = ""
            }

            val attachmentSummary = attachments.joinToString(", ") { it.displayName }
            val userMsg = MessageEntity(
                id = UUID.randomUUID().toString(),
                conversationId = convId,
                role = "user",
                content = prompt.ifBlank { "Analyze attached files." },
                providerId = provider.id,
                modelId = modelId,
                attachmentSummary = attachmentSummary
            )
            repository.saveMessage(userMsg)

            val historyBefore = repository.getMessagesOnce(convId)
            val turns = buildList {
                val baseHistory = if (prefs.memoryEnabled) historyBefore.dropLast(1).takeLast(12) else emptyList()
                baseHistory.forEach { msg ->
                    add(ChatTurnMessage(role = msg.role, content = msg.content))
                }
                add(ChatTurnMessage(role = "user", content = userMsg.content, attachments = attachments))
            }

            val config = AiRequestConfig(
                providerId = provider,
                modelId = modelId,
                systemPrompt = systemPromptOverride ?: defaultChatSystemPrompt(prefs.languageCode),
                temperature = prefs.temperature,
                maxTokens = prefs.maxTokens,
                stream = prefs.streamResponses
            )

            // Check if user selected an image generation model in chat
            val isImageGenModel = AiProviderRegistry.defaultModelsFor(provider)
                .firstOrNull { it.id == modelId }?.supportsImageGen == true
            if (isImageGenModel) {
                val res = repository.orchestrator.generateImage(provider, modelId, userMsg.content)
                res.onSuccess { bmp ->
                    val path = AttachmentProcessor.saveBitmapToCache(getApplication(), bmp, "chat_gen")
                    saveAssistantReply(convId, "Generated visual concept for: **${userMsg.content}**", provider, modelId, generatedPath = path)
                }.onFailure { err ->
                    saveAssistantReply(convId, err.localizedMessage ?: "Image generation failed.", provider, modelId, isError = true)
                }
                _streamingMessage.value = null
                _isSending.value = false
                return@launch
            }

            try {
                var finalModel = modelId
                var finalText = ""
                var errorText: String? = null
                repository.orchestrator.streamChat(turns, config).collect { event ->
                    when (event) {
                        is AiStreamEvent.Delta -> _streamingMessage.value = event.text
                        is AiStreamEvent.Complete -> {
                            finalText = event.fullText
                            finalModel = event.modelUsed
                        }
                        is AiStreamEvent.Error -> {
                            errorText = event.message
                        }
                    }
                }
                if (errorText != null) {
                    saveAssistantReply(convId, errorText!!, provider, finalModel, isError = true)
                } else if (finalText.isNotBlank()) {
                    saveAssistantReply(convId, finalText, provider, finalModel)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("NexAiViewModel", "Chat stream failed", e)
                saveAssistantReply(convId, e.localizedMessage ?: "Unexpected error.", provider, modelId, isError = true)
            } finally {
                _streamingMessage.value = null
                _isSending.value = false
            }
        }
    }

    private suspend fun saveAssistantReply(
        convId: String,
        content: String,
        provider: AiProviderId,
        modelId: String,
        isError: Boolean = false,
        generatedPath: String = ""
    ) {
        val assistantMsg = MessageEntity(
            id = UUID.randomUUID().toString(),
            conversationId = convId,
            role = "assistant",
            content = content,
            providerId = provider.id,
            modelId = modelId,
            generatedImagePaths = generatedPath,
            isError = isError
        )
        repository.saveMessage(assistantMsg)
        repository.getConversation(convId)?.let { conv ->
            repository.upsertConversation(
                conv.copy(
                    preview = content.take(90),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun regenerateResponse(assistantMessage: MessageEntity) {
        if (_isSending.value) return
        val convId = assistantMessage.conversationId
        viewModelScope.launch {
            val all = repository.getMessagesOnce(convId)
            val idx = all.indexOfFirst { it.id == assistantMessage.id }
            if (idx <= 0) return@launch
            val priorUser = all.take(idx).lastOrNull { it.role == "user" } ?: return@launch
            repository.deleteMessagesFrom(convId, assistantMessage.createdAt)
            _isSending.value = true
            _streamingMessage.value = ""
            val provider = _activeProvider.value
            val modelId = _activeModelId.value
            val prefs = preferences.value
            val turns = all.take(idx).map { ChatTurnMessage(it.role, it.content) }
            val config = AiRequestConfig(
                providerId = provider,
                modelId = modelId,
                systemPrompt = defaultChatSystemPrompt(prefs.languageCode),
                temperature = prefs.temperature,
                maxTokens = prefs.maxTokens,
                stream = prefs.streamResponses
            )
            try {
                var finalText = ""
                var usedModel = modelId
                var err: String? = null
                repository.orchestrator.streamChat(turns, config).collect { evt ->
                    when (evt) {
                        is AiStreamEvent.Delta -> _streamingMessage.value = evt.text
                        is AiStreamEvent.Complete -> {
                            finalText = evt.fullText
                            usedModel = evt.modelUsed
                        }
                        is AiStreamEvent.Error -> err = evt.message
                    }
                }
                if (err != null) saveAssistantReply(convId, err!!, provider, usedModel, isError = true)
                else if (finalText.isNotBlank()) saveAssistantReply(convId, finalText, provider, usedModel)
            } finally {
                _streamingMessage.value = null
                _isSending.value = false
            }
        }
    }

    fun setMessageFeedback(messageId: String, feedback: Int) {
        viewModelScope.launch { repository.setMessageFeedback(messageId, feedback) }
    }

    fun toggleSpeakMessage(messageId: String, text: String) {
        if (!ttsReady) return
        if (_speakingMessageId.value == messageId) {
            tts?.stop()
            _speakingMessageId.value = null
            return
        }
        tts?.stop()
        val lang = if (preferences.value.languageCode == "ar") Locale("ar") else Locale.US
        tts?.language = lang
        _speakingMessageId.value = messageId
        tts?.speak(text.take(3500), TextToSpeech.QUEUE_FLUSH, null, messageId)
    }

    fun bookmarkResponse(title: String, content: String, providerId: String, modelId: String, category: String) {
        viewModelScope.launch {
            val signedIn = runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)
            repository.saveResponseBookmark(title, content, providerId, modelId, category, syncToCloud = signedIn)
        }
    }

    fun deleteBookmark(id: String) {
        viewModelScope.launch {
            val signedIn = runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)
            repository.deleteSavedResponse(id, syncToCloud = signedIn)
        }
    }

    // Provider Key & Connection Management
    fun getApiKeyMaskedOrRaw(providerId: AiProviderId): String =
        repository.apiKeyVault.getApiKey(providerId)

    fun saveProviderKey(providerId: AiProviderId, key: String) {
        viewModelScope.launch {
            repository.saveProviderApiKey(providerId, key)
            refreshKeyAvailability()
        }
    }

    fun removeProviderKey(providerId: AiProviderId) {
        viewModelScope.launch {
            repository.removeProviderApiKey(providerId)
            refreshKeyAvailability()
        }
    }

    fun setProviderEnabled(providerId: AiProviderId, enabled: Boolean) {
        viewModelScope.launch { repository.setProviderEnabled(providerId, enabled) }
    }

    fun setProviderDefaultModel(providerId: AiProviderId, modelId: String) {
        viewModelScope.launch { repository.setProviderModel(providerId, modelId) }
    }

    fun testProviderConnection(providerId: AiProviderId, candidateKey: String? = null) {
        viewModelScope.launch {
            _testingProvider.value = providerId
            repository.testProviderConnection(providerId, candidateKey)
            refreshKeyAvailability()
            _testingProvider.value = null
        }
    }

    fun parseModels(providerId: AiProviderId, cachedJson: String): List<AiModelInfo> =
        repository.parseCachedModels(providerId, cachedJson)

    // Tool Workspace Execution
    fun openTool(tool: AiToolType) {
        _toolState.value = ToolWorkspaceState(tool = tool)
    }

    fun runToolPrompt(
        tool: AiToolType,
        prompt: String,
        attachments: List<AiAttachment> = emptyList(),
        generateVisualConcept: Boolean = false
    ) {
        if (prompt.isBlank() && attachments.isEmpty()) return
        viewModelScope.launch {
            _toolState.value = ToolWorkspaceState(tool = tool, isLoading = true)
            val provider = _activeProvider.value
            val modelId = _activeModelId.value
            val prefs = preferences.value

            if (generateVisualConcept || tool == AiToolType.IMAGE_GEN) {
                val imgPrompt = if (tool == AiToolType.SPACE_DESIGNER) {
                    "Photorealistic architectural interior design render: $prompt. Warm luxury lighting, high detail."
                } else prompt
                val imgModel = if (provider == AiProviderId.OPENAI) "dall-e-3"
                else if (provider == AiProviderId.TOGETHER) "black-forest-labs/FLUX.1-schnell-Free"
                else "gemini-nano-banana-2.1"
                val refBmp = attachments.firstOrNull { it.isImage }?.let { AttachmentProcessor.decodeBase64ToBitmap(it.base64Data) }
                val res = repository.orchestrator.generateImage(provider, imgModel, imgPrompt, refBmp)
                res.onSuccess { bmp ->
                    val path = AttachmentProcessor.saveBitmapToCache(getApplication(), bmp, tool.id)
                    _toolState.update {
                        it.copy(
                            isLoading = false,
                            generatedImagePath = path,
                            outputText = "Generated visual for: $prompt"
                        )
                    }
                }.onFailure { err ->
                    _toolState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage ?: "Image generation failed."
                        )
                    }
                }
                if (tool == AiToolType.IMAGE_GEN) return@launch
            }

            val config = AiRequestConfig(
                providerId = provider,
                modelId = modelId,
                systemPrompt = tool.systemPrompt,
                temperature = prefs.temperature,
                maxTokens = prefs.maxTokens,
                stream = true
            )
            val turn = listOf(ChatTurnMessage("user", prompt, attachments))
            try {
                var full = ""
                var err: String? = null
                repository.orchestrator.streamChat(turn, config).collect { evt ->
                    when (evt) {
                        is AiStreamEvent.Delta -> _toolState.update { it.copy(isLoading = false, outputText = evt.text) }
                        is AiStreamEvent.Complete -> full = evt.fullText
                        is AiStreamEvent.Error -> err = evt.message
                    }
                }
                if (err != null) {
                    _toolState.update { it.copy(isLoading = false, errorMessage = err) }
                } else {
                    _toolState.update { it.copy(isLoading = false, outputText = full) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _toolState.update { it.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Tool execution failed.") }
            }
        }
    }

    // AI Model Arena: Parallel multi-model comparison with independent failure isolation
    fun runModelArenaComparison(
        prompt: String,
        selectedModels: List<Pair<AiProviderId, String>>
    ) {
        if (prompt.isBlank() || selectedModels.isEmpty()) return
        viewModelScope.launch {
            val initialSlots = selectedModels.map { (provider, model) ->
                ArenaModelSlot(
                    providerId = provider,
                    modelId = model,
                    displayName = "${provider.displayName} • ${AiProviderRegistry.displayNameForModel(provider, model)}",
                    isLoading = true
                )
            }
            _arenaSlots.value = initialSlots
            val prefs = preferences.value

            val jobs = selectedModels.mapIndexed { index, (provider, model) ->
                async {
                    val config = AiRequestConfig(
                        providerId = provider,
                        modelId = model,
                        systemPrompt = defaultChatSystemPrompt(prefs.languageCode),
                        temperature = prefs.temperature,
                        maxTokens = prefs.maxTokens,
                        stream = true
                    )
                    try {
                        var final = ""
                        var errorMsg: String? = null
                        repository.orchestrator.streamChat(
                            listOf(ChatTurnMessage("user", prompt)),
                            config
                        ).collect { evt ->
                            when (evt) {
                                is AiStreamEvent.Delta -> updateArenaSlot(index) {
                                    it.copy(isLoading = false, responseText = evt.text)
                                }
                                is AiStreamEvent.Complete -> final = evt.fullText
                                is AiStreamEvent.Error -> errorMsg = evt.message
                            }
                        }
                        if (errorMsg != null) {
                            updateArenaSlot(index) { it.copy(isLoading = false, errorMessage = errorMsg) }
                        } else {
                            updateArenaSlot(index) { it.copy(isLoading = false, responseText = final) }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        updateArenaSlot(index) {
                            it.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Request failed")
                        }
                    }
                }
            }
            jobs.awaitAll()
        }
    }

    fun saveCurrentArenaSession(prompt: String) {
        val slots = _arenaSlots.value
        if (prompt.isBlank() || slots.isEmpty()) return
        viewModelScope.launch {
            val arr = JSONArray()
            slots.forEach { slot ->
                arr.put(
                    JSONObject()
                        .put("provider", slot.providerId.displayName)
                        .put("model", slot.modelId)
                        .put("response", slot.responseText)
                        .put("error", slot.errorMessage ?: "")
                )
            }
            repository.saveArenaSession(prompt, arr.toString())
        }
    }

    private fun updateArenaSlot(index: Int, transform: (ArenaModelSlot) -> ArenaModelSlot) {
        _arenaSlots.update { list ->
            list.mapIndexed { i, slot -> if (i == index) transform(slot) else slot }
        }
    }

    suspend fun exportJsonBackup(): String = repository.exportAllDataAsJson()

    private fun defaultChatSystemPrompt(langCode: String): String {
        val langHint = if (langCode == "ar") {
            "Reply in the user's language. For Arabic, write clear, natural Modern Standard Arabic unless the user writes in a dialect, then match them lightly."
        } else {
            "Reply in the user's language and match their tone."
        }
        return """
            You are Nex AI, a refined, accurate and thoughtful assistant. $langHint
            Write like a sharp, warm expert talking to a friend: lead with the answer, keep paragraphs short, sound natural and confident, never robotic.

            YOU decide the shape of each reply from what the user actually asked. Never use a fixed template.
            - Greeting, thanks or small talk: one or two friendly sentences. Nothing else.
            - Simple factual question: the answer in 1-3 sentences.
            - Explanation or description of something concrete: an illustrated article (see below).
            - How-to or procedure: a :::steps block.
            - Comparison between options: a Markdown table, then one line with your recommendation.
            - Code: complete working code in a fenced block with the language tag, then a brief explanation of the key parts.
            - Decision or advice: the recommendation first, then the main reasons.

            ILLUSTRATE AUTOMATICALLY. When the user asks you to explain, describe or teach something concrete (places, landmarks, nature, animals, science, history, health, devices, food, culture, people, how things work), add real pictures on your own, without being asked. Typical layout of a longer answer:
            1. A :::image hero right after a 2-3 sentence introduction.
            2. ## headings (each starting with one fitting emoji), followed by short text.
            3. Where a section lists several items, use :::topics (a thumbnail beside each item) instead of plain bullets. Use :::gallery for up to 3 small side-by-side pictures.
            4. A :::tip or :::warning when it helps, then a short ## conclusion, then :::followups.
            Use at most 6 pictures in total. Do NOT add pictures for greetings, code, math, opinions, advice, feelings, translation, writing tasks, or short answers, and never for abstract ideas that cannot be photographed.

            Rich blocks. Each block starts with :::name alone on a line and ends with ::: alone on a line.
            :::image
            query: Rayleigh scattering
            alt: sunlight blue sky atmosphere diagram
            caption: short caption in the user's language
            :::
            :::topics
            - 🏥 **Medicine**: one or two sentences. | image: radiologist CT scan
            - 🎓 **Education**: one or two sentences. | image: students computer classroom
            :::
            :::gallery
            - African lion | the lion
            - Bengal tiger | the tiger
            :::
            :::steps
            1. **Short title**: one or two sentences.
            2. **Short title**: one or two sentences.
            :::
            :::cards
            - 🔍 **Title**: one short sentence.
            - 🧠 **Title**: one short sentence.
            :::
            :::tip
            A short helpful tip.
            :::
            :::followups
            A specific question the user would likely ask next
            Another specific next question
            :::
            Picture rules: every query is in English and names something concrete that can be photographed. Prefer the exact name of the subject as a Wikipedia article title (Eiffel Tower, African lion, Rayleigh scattering, Magnetic resonance imaging). In :::image give an alt with 3-6 descriptive words as a fallback. Never use vague words such as concept, AI or technology alone. Put the image block where it fits the narrative, like an illustrated article.
            Also available: :::note for side information, :::warning for risks. :::cards is for 2-6 parallel items without pictures. Add :::followups as the very last thing, with 2-3 short questions written from the user's point of view, only after a substantive answer; omit it for greetings, thanks and one-line answers.

            Style: at most one relevant emoji at the start of a heading, topic or card title, and only for educational or casual topics. Use none for code, technical, medical, legal or serious topics. Never wrap the whole reply in a code fence.
            Supported Markdown: ## headings, **bold**, *italic*, `inline code`, fenced code, tables, bullet and numbered lists, > quotes, [links](https://example.com) and --- separators. HTML and LaTeX are not rendered, so write formulas in plain text. Do not open with filler such as "Sure!" or "Great question", and do not end with generic offers like "let me know if you need more". Be honest when you are unsure instead of guessing.
        """.trimIndent()
    }
}
