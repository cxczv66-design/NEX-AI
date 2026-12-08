package com.example.ui

import android.app.Application
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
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
import com.example.ai.FollowUpSuggestionsParser
import com.example.ai.LiveSpeechChunker
import com.example.ai.LiveVoicePhase
import com.example.ai.LiveVoiceSettings
import com.example.ai.LiveVoiceTurn
import com.example.ai.LiveVoiceUiState
import com.example.ai.MemoryExtractionParser
import com.example.ai.ResponseTransformMode
import com.example.ai.SpeechMarkdownSanitizer
import com.example.ai.UserMemoryCodec
import com.example.ai.VoicePersona
import com.example.ai.WebCitation
import com.example.ai.WebCitationsCodec
import com.example.data.NexAiRepository
import com.example.data.local.ArenaSessionEntity
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.data.local.MessageVersionsCodec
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
import kotlinx.coroutines.delay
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

    private val _streamingReasoning = MutableStateFlow("")
    val streamingReasoning: StateFlow<String> = _streamingReasoning.asStateFlow()

    private val _isSearchingWeb = MutableStateFlow(false)
    val isSearchingWeb: StateFlow<Boolean> = _isSearchingWeb.asStateFlow()

    private val _streamingCitations = MutableStateFlow<List<WebCitation>>(emptyList())
    val streamingCitations: StateFlow<List<WebCitation>> = _streamingCitations.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _isTemporaryChat = MutableStateFlow(false)
    val isTemporaryChat: StateFlow<Boolean> = _isTemporaryChat.asStateFlow()

    private val _memorySavedNotice = MutableStateFlow<String?>(null)
    val memorySavedNotice: StateFlow<String?> = _memorySavedNotice.asStateFlow()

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

    private val _voiceStatusNotice = MutableStateFlow<String?>(null)
    val voiceStatusNotice: StateFlow<String?> = _voiceStatusNotice.asStateFlow()

    private val _vaultRecoveryProviders = MutableStateFlow<List<String>>(emptyList())
    val vaultRecoveryProviders: StateFlow<List<String>> = _vaultRecoveryProviders.asStateFlow()

    private val _liveVoiceState = MutableStateFlow(LiveVoiceUiState())
    val liveVoiceState: StateFlow<LiveVoiceUiState> = _liveVoiceState.asStateFlow()

    private val _liveListenSignal = MutableStateFlow(0)
    val liveListenSignal: StateFlow<Int> = _liveListenSignal.asStateFlow()

    private val _truncatedMessageIds = MutableStateFlow<Set<String>>(emptySet())
    val truncatedMessageIds: StateFlow<Set<String>> = _truncatedMessageIds.asStateFlow()

    private val _suggestedFollowUps = MutableStateFlow<List<String>>(emptyList())
    val suggestedFollowUps: StateFlow<List<String>> = _suggestedFollowUps.asStateFlow()

    private var activeStreamingConversationId: String? = null
    private var activeStreamingIsTemporary: Boolean = false
    private var activeContinueTarget: MessageEntity? = null
    private var activeReplaceTarget: MessageEntity? = null
    private var followUpJob: Job? = null
    private var memoryExtractionJob: Job? = null
    private var liveVoiceJob: Job? = null
    private var liveLoopDelayJob: Job? = null
    private var liveStreamFinished: Boolean = true
    private val liveUtteranceLock = Any()
    private val pendingLiveUtterances = mutableSetOf<String>()
    private var liveUtteranceSeq: Long = 0L
    @Volatile
    private var currentLiveSessionToken: Long = 0L

    init {
        viewModelScope.launch {
            repository.ensureDefaultProviderConfigs()
            refreshKeyAvailability()
            val initialPrefs = repository.preferencesFlow.first()
            if (initialPrefs.autoDeleteDays > 0) {
                val cutoff = System.currentTimeMillis() - initialPrefs.autoDeleteDays * 86_400_000L
                repository.deleteConversationsOlderThan(cutoff)
            }
            val syncedPersona = when (initialPrefs.voiceStyle.lowercase()) {
                "warm" -> VoicePersona.EMBER
                "clear" -> VoicePersona.SOL
                "crisp" -> VoicePersona.NOVA
                else -> VoicePersona.SOL
            }
            _liveVoiceState.update { it.copy(settings = it.settings.copy(personaId = syncedPersona.id)) }
            preferences.collectLatest { prefs ->
                if (_activeConversationId.value == null && _activeMessages.value.isEmpty()) {
                    _activeProvider.value = AiProviderId.fromId(prefs.defaultProviderId)
                    _activeModelId.value = prefs.defaultModelId
                }
            }
        }
        tts = TextToSpeech(application, this)
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (ttsReady) {
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}

                override fun onDone(utteranceId: String?) {
                    _speakingMessageId.update { current ->
                        if (utteranceId == null || current == utteranceId) null else current
                    }
                    handleLiveUtteranceCompleted(utteranceId)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _speakingMessageId.update { current ->
                        if (utteranceId == null || current == utteranceId) null else current
                    }
                    handleLiveUtteranceCompleted(utteranceId)
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    _speakingMessageId.update { current ->
                        if (utteranceId == null || current == utteranceId) null else current
                    }
                    handleLiveUtteranceCompleted(utteranceId)
                }
            })
        }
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
        val corrupted = repository.apiKeyVault.corruptedProviders
        _vaultRecoveryProviders.value = corrupted.map { it.displayName }
    }

    fun dismissVaultRecoveryWarning() {
        repository.apiKeyVault.acknowledgeCorruptedKeys()
        _vaultRecoveryProviders.value = emptyList()
    }

    fun notifyStatus(message: String?) {
        _voiceStatusNotice.value = message
    }

    fun dismissStatusNotice() {
        _voiceStatusNotice.value = null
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

    fun setThemeMode(mode: String) {
        viewModelScope.launch { repository.prefsRepo.setThemeMode(mode) }
    }

    fun setAccentColorId(id: String) {
        viewModelScope.launch { repository.prefsRepo.setAccentColorId(id) }
    }

    fun setFontSizeScale(scale: String) {
        viewModelScope.launch { repository.prefsRepo.setFontSizeScale(scale) }
    }

    fun setChatDensity(density: String) {
        viewModelScope.launch { repository.prefsRepo.setChatDensity(density) }
    }

    fun setFontStyle(style: String) {
        viewModelScope.launch { repository.prefsRepo.setFontStyle(style) }
    }

    fun setBubbleStyle(style: String) {
        viewModelScope.launch { repository.prefsRepo.setBubbleStyle(style) }
    }

    fun setShowChatAvatars(show: Boolean) {
        viewModelScope.launch { repository.prefsRepo.setShowChatAvatars(show) }
    }

    fun setBackgroundWaves(enabled: Boolean) {
        viewModelScope.launch { repository.prefsRepo.setBackgroundWaves(enabled) }
    }

    fun setHighContrast(enabled: Boolean) {
        viewModelScope.launch { repository.prefsRepo.setHighContrast(enabled) }
    }

    fun setReduceMotion(enabled: Boolean) {
        viewModelScope.launch { repository.prefsRepo.setReduceMotion(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.prefsRepo.setNotificationsEnabled(enabled) }
    }

    fun setAiResponseMode(mode: String) {
        viewModelScope.launch { repository.prefsRepo.setAiResponseMode(mode) }
    }

    fun setCodeFileToolsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.prefsRepo.setCodeFileToolsEnabled(enabled) }
    }

    fun setVoiceStyle(style: String) {
        viewModelScope.launch { repository.prefsRepo.setVoiceStyle(style) }
        val persona = when (style.lowercase()) {
            "warm" -> VoicePersona.EMBER
            "clear" -> VoicePersona.SOL
            "crisp" -> VoicePersona.NOVA
            else -> VoicePersona.SOL
        }
        _liveVoiceState.update { it.copy(settings = it.settings.copy(personaId = persona.id)) }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.prefsRepo.setHapticFeedbackEnabled(enabled) }
    }

    fun setAutoScrollChat(enabled: Boolean) {
        viewModelScope.launch { repository.prefsRepo.setAutoScrollChat(enabled) }
    }

    fun setImproveModelEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.prefsRepo.setImproveModelEnabled(enabled) }
    }

    fun setAutoDeleteDays(days: Int) {
        viewModelScope.launch {
            repository.prefsRepo.setAutoDeleteDays(days)
            if (days > 0) {
                val cutoff = System.currentTimeMillis() - days * 86_400_000L
                repository.deleteConversationsOlderThan(cutoff)
            }
        }
    }

    fun setAutoDetectLanguage(enabled: Boolean) {
        viewModelScope.launch { repository.prefsRepo.setAutoDetectLanguage(enabled) }
    }

    fun setResponseLanguageMode(mode: String) {
        viewModelScope.launch { repository.prefsRepo.setResponseLanguageMode(mode) }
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

    fun toggleDeepThinking() {
        viewModelScope.launch {
            repository.prefsRepo.setDeepThinkingEnabled(!preferences.value.deepThinkingEnabled)
        }
    }

    fun toggleWebSearch() {
        viewModelScope.launch {
            repository.prefsRepo.setWebSearchEnabled(!preferences.value.webSearchEnabled)
        }
    }

    fun setCustomInstructions(instructions: String) {
        viewModelScope.launch { repository.prefsRepo.setCustomInstructions(instructions) }
    }

    fun addManualMemory(fact: String) {
        if (fact.isBlank()) return
        viewModelScope.launch { repository.prefsRepo.addMemoryFact(fact, category = "manual") }
    }

    fun removeMemoryItem(id: String) {
        viewModelScope.launch { repository.prefsRepo.removeMemoryFact(id) }
    }

    fun clearAllMemories() {
        viewModelScope.launch { repository.prefsRepo.clearMemoryFacts() }
    }

    fun dismissMemoryNotice() {
        _memorySavedNotice.value = null
    }

    fun toggleTemporaryChat() {
        val next = !_isTemporaryChat.value
        activeChatStreamJob?.cancel()
        followUpJob?.cancel()
        memoryExtractionJob?.cancel()
        messageObserverJob?.cancel()
        activeStreamingConversationId = null
        activeStreamingIsTemporary = false
        activeContinueTarget = null
        activeReplaceTarget = null
        _truncatedMessageIds.value = emptySet()
        _suggestedFollowUps.value = emptyList()
        _memorySavedNotice.value = null
        _activeConversationId.value = null
        _activeMessages.value = emptyList()
        _streamingMessage.value = null
        _streamingReasoning.value = ""
        _isSearchingWeb.value = false
        _streamingCitations.value = emptyList()
        _isSending.value = false
        _isTemporaryChat.value = next
    }

    fun selectActiveModel(providerId: AiProviderId, modelId: String, saveAsDefault: Boolean = false) {
        _activeProvider.value = providerId
        _activeModelId.value = modelId
        viewModelScope.launch {
            if (!_isTemporaryChat.value) {
                _activeConversationId.value?.let { convId ->
                    repository.updateConversationModel(convId, providerId, modelId)
                }
            }
            if (saveAsDefault) {
                repository.prefsRepo.setDefaultModel(providerId.id, modelId)
            }
        }
    }

    fun startNewConversation(initialToolId: String? = null) {
        activeChatStreamJob?.cancel()
        followUpJob?.cancel()
        memoryExtractionJob?.cancel()
        messageObserverJob?.cancel()
        activeStreamingConversationId = null
        activeStreamingIsTemporary = false
        activeContinueTarget = null
        activeReplaceTarget = null
        _isTemporaryChat.value = false
        _truncatedMessageIds.value = emptySet()
        _suggestedFollowUps.value = emptyList()
        _memorySavedNotice.value = null
        _activeConversationId.value = null
        _activeMessages.value = emptyList()
        _streamingMessage.value = null
        _streamingReasoning.value = ""
        _isSearchingWeb.value = false
        _streamingCitations.value = emptyList()
        _isSending.value = false
        val prefs = preferences.value
        _activeProvider.value = AiProviderId.fromId(prefs.defaultProviderId)
        _activeModelId.value = prefs.defaultModelId
    }

    fun openConversation(conversationId: String) {
        activeChatStreamJob?.cancel()
        followUpJob?.cancel()
        memoryExtractionJob?.cancel()
        activeStreamingConversationId = null
        activeStreamingIsTemporary = false
        activeContinueTarget = null
        activeReplaceTarget = null
        _isTemporaryChat.value = false
        _truncatedMessageIds.value = emptySet()
        _suggestedFollowUps.value = emptyList()
        _memorySavedNotice.value = null
        _activeConversationId.value = conversationId
        _streamingMessage.value = null
        _streamingReasoning.value = ""
        _isSearchingWeb.value = false
        _streamingCitations.value = emptyList()
        _isSending.value = false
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
            } else {
                val isAr = preferences.value.languageCode == "ar"
                _voiceStatusNotice.value = if (isAr) {
                    "تعذر تحميل الصورة المرفقة."
                } else {
                    "Could not load the selected image."
                }
            }
        }
    }

    fun attachDocumentUri(uri: Uri) {
        viewModelScope.launch {
            val att = AttachmentProcessor.processDocumentUri(getApplication(), uri)
            if (att != null) {
                _pendingAttachments.update { it + att }
            } else {
                val isAr = preferences.value.languageCode == "ar"
                _voiceStatusNotice.value = if (isAr) {
                    "تعذر قراءة الملف المرفق (صيغة غير مدعومة أو الحجم كبير جداً)."
                } else {
                    "Could not read attachment (unsupported format or file too large)."
                }
            }
        }
    }

    fun removePendingAttachment(id: String) {
        _pendingAttachments.update { list -> list.filterNot { it.id == id } }
    }

    fun sendChatMessage(
        rawPrompt: String,
        systemPromptOverride: String? = null,
        toolId: String? = null,
        forceImageGeneration: Boolean = false
    ) {
        val attachments = _pendingAttachments.value
        val prompt = rawPrompt.trim()
        if (prompt.isBlank() && attachments.isEmpty()) return
        if (_isSending.value) return

        val provider = _activeProvider.value
        val modelId = _activeModelId.value
        val prefs = preferences.value
        val isTemp = _isTemporaryChat.value || !prefs.saveConversationHistory

        followUpJob?.cancel()
        _suggestedFollowUps.value = emptyList()
        activeChatStreamJob?.cancel()
        activeChatStreamJob = viewModelScope.launch {
            _isSending.value = true
            _streamingMessage.value = ""
            _streamingReasoning.value = ""
            _isSearchingWeb.value = false
            _streamingCitations.value = emptyList()
            _pendingAttachments.value = emptyList()

            val convId = if (isTemp) {
                TEMP_CONVERSATION_ID
            } else {
                _activeConversationId.value ?: UUID.randomUUID().toString().also { newId ->
                    val title = prompt.ifBlank { attachments.firstOrNull()?.displayName ?: "New Chat" }.take(44)
                    repository.createOrGetConversation(
                        id = newId,
                        title = title,
                        providerId = provider,
                        modelId = modelId,
                        toolId = toolId
                    )
                    openConversation(newId)
                    _isSending.value = true
                    _streamingMessage.value = ""
                    _streamingReasoning.value = ""
                }
            }
            activeStreamingConversationId = convId
            activeStreamingIsTemporary = isTemp
            activeContinueTarget = null
            activeReplaceTarget = null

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
            persistOrUpdateMessage(userMsg, isTemp)

            val historyBefore = getSessionMessagesOnce(convId, isTemp)
            val historyLimit = if (prefs.memoryEnabled) 20 else 12
            val turns = buildList {
                historyBefore.dropLast(1)
                    .filter { !it.isError && it.content.isNotBlank() }
                    .takeLast(historyLimit)
                    .forEach { msg ->
                        add(ChatTurnMessage(role = msg.role, content = msg.content))
                    }
                add(ChatTurnMessage(role = "user", content = userMsg.content, attachments = attachments))
            }

            val conv = if (isTemp) null else repository.getConversation(convId)
            val resolvedSystemPrompt = buildSystemPrompt(
                langCode = prefs.languageCode,
                prefs = prefs,
                toolId = conv?.toolId ?: toolId,
                isTempChat = isTemp,
                overridePrompt = systemPromptOverride
            )

            val effectiveTemp = when (prefs.aiResponseMode.lowercase()) {
                "fast" -> minOf(prefs.temperature, 0.35f)
                "creative" -> maxOf(prefs.temperature, 0.85f)
                else -> prefs.temperature
            }
            val effectiveMaxTokens = when (prefs.aiResponseMode.lowercase()) {
                "fast" -> minOf(prefs.maxTokens, 2048)
                else -> prefs.maxTokens
            }
            val config = AiRequestConfig(
                providerId = provider,
                modelId = modelId,
                systemPrompt = resolvedSystemPrompt,
                temperature = effectiveTemp,
                maxTokens = effectiveMaxTokens,
                stream = prefs.streamResponses,
                deepThinking = prefs.deepThinkingEnabled,
                webSearch = prefs.webSearchEnabled
            )

            // Check if user selected an image generation model or toggled Create Image mode in composer
            val isImageGenModel = forceImageGeneration || AiProviderRegistry.defaultModelsFor(provider)
                .firstOrNull { it.id == modelId }?.supportsImageGen == true
            if (isImageGenModel) {
                val targetImgModel = when {
                    AiProviderRegistry.defaultModelsFor(provider).any { it.id == modelId && it.supportsImageGen } -> modelId
                    provider == AiProviderId.OPENAI -> "dall-e-3"
                    provider == AiProviderId.TOGETHER -> "black-forest-labs/FLUX.1-schnell-Free"
                    else -> "gemini-nano-banana-2.1"
                }
                val imgProvider = if (provider == AiProviderId.OPENAI || provider == AiProviderId.TOGETHER) provider else AiProviderId.GEMINI
                val refBmp = attachments.firstOrNull { it.isImage }?.let { AttachmentProcessor.decodeBase64ToBitmap(it.base64Data) }
                val res = repository.orchestrator.generateImage(imgProvider, targetImgModel, userMsg.content, refBmp)
                res.onSuccess { bmp ->
                    val path = AttachmentProcessor.saveBitmapToCache(getApplication(), bmp, "chat_gen")
                    saveAssistantReply(convId, "Generated visual concept for: **${userMsg.content}**", imgProvider, targetImgModel, generatedPath = path, isTemp = isTemp)
                }.onFailure { err ->
                    saveAssistantReply(convId, err.localizedMessage ?: "Image generation failed.", imgProvider, targetImgModel, isError = true, isTemp = isTemp)
                }
                activeStreamingConversationId = null
                activeStreamingIsTemporary = false
                _streamingMessage.value = null
                _streamingReasoning.value = ""
                _isSearchingWeb.value = false
                _streamingCitations.value = emptyList()
                _isSending.value = false
                return@launch
            }

            try {
                var finalModel = modelId
                var finalText = ""
                var finalReasoning = ""
                var finalCitations: List<WebCitation> = emptyList()
                var finalSearchHtml = ""
                var reachedTokenLimit = false
                var errorText: String? = null
                repository.orchestrator.streamChat(turns, config).collect { event ->
                    when (event) {
                        is AiStreamEvent.SearchingWeb -> {
                            _isSearchingWeb.value = true
                        }
                        is AiStreamEvent.Delta -> {
                            _isSearchingWeb.value = false
                            _streamingMessage.value = event.text
                            if (event.reasoningText.isNotEmpty()) {
                                _streamingReasoning.value = event.reasoningText
                            }
                            if (event.citations.isNotEmpty()) {
                                _streamingCitations.value = event.citations
                            }
                            if (event.searchSuggestionsHtml.isNotBlank()) {
                                finalSearchHtml = event.searchSuggestionsHtml
                            }
                        }
                        is AiStreamEvent.Complete -> {
                            _isSearchingWeb.value = false
                            finalText = event.fullText
                            finalReasoning = event.reasoningText.ifBlank { _streamingReasoning.value }
                            finalModel = event.modelUsed
                            reachedTokenLimit = event.reachedTokenLimit
                            finalCitations = event.citations.ifEmpty { _streamingCitations.value }
                            finalSearchHtml = event.searchSuggestionsHtml.ifBlank { finalSearchHtml }
                        }
                        is AiStreamEvent.Error -> {
                            _isSearchingWeb.value = false
                            errorText = event.message
                        }
                    }
                }
                if (errorText != null) {
                    saveAssistantReply(convId, errorText!!, provider, finalModel, isError = true, isTemp = isTemp)
                } else if (finalText.isNotBlank()) {
                    val savedId = saveAssistantReply(
                        convId = convId,
                        content = finalText,
                        provider = provider,
                        modelId = finalModel,
                        reasoningText = finalReasoning,
                        citationsJson = WebCitationsCodec.encode(finalCitations),
                        searchSuggestionsHtml = finalSearchHtml,
                        isTemp = isTemp
                    )
                    if (reachedTokenLimit) {
                        _truncatedMessageIds.update { it + savedId }
                    }
                    scheduleFollowUpSuggestions(convId, userMsg.content, finalText, provider, finalModel, prefs.languageCode, isTemp)
                    scheduleMemoryExtraction(userMsg.content, finalText, provider, finalModel)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("NexAiViewModel", "Chat stream failed", e)
                saveAssistantReply(convId, e.localizedMessage ?: "Unexpected error.", provider, modelId, isError = true, isTemp = isTemp)
            } finally {
                activeStreamingConversationId = null
                activeStreamingIsTemporary = false
                activeContinueTarget = null
                activeReplaceTarget = null
                _streamingMessage.value = null
                _streamingReasoning.value = ""
                _isSearchingWeb.value = false
                _streamingCitations.value = emptyList()
                _isSending.value = false
            }
        }
    }

    fun stopGeneration() {
        val partial = _streamingMessage.value?.trim().orEmpty()
        val partialReasoning = _streamingReasoning.value.trim()
        val partialCitationsJson = WebCitationsCodec.encode(_streamingCitations.value)
        val convId = activeStreamingConversationId
        val isTemp = activeStreamingIsTemporary
        val continueTarget = activeContinueTarget
        val replaceTarget = activeReplaceTarget
        val provider = _activeProvider.value
        val modelId = _activeModelId.value

        followUpJob?.cancel()
        activeChatStreamJob?.cancel()
        activeChatStreamJob = null
        activeStreamingConversationId = null
        activeStreamingIsTemporary = false
        activeContinueTarget = null
        activeReplaceTarget = null
        _streamingMessage.value = null
        _streamingReasoning.value = ""
        _isSearchingWeb.value = false
        _streamingCitations.value = emptyList()
        _isSending.value = false

        if (partial.isNotBlank() && convId != null) {
            viewModelScope.launch {
                when {
                    continueTarget != null -> {
                        val updated = mergeContinuationIntoMessage(
                            continueTarget,
                            partial,
                            modelId,
                            partialReasoning,
                            partialCitationsJson
                        )
                        persistOrUpdateMessage(updated, isTemp)
                        if (!isTemp) updateConversationPreview(convId, updated.content)
                    }
                    replaceTarget != null -> {
                        val updated = MessageVersionsCodec.appendVersion(
                            existing = replaceTarget,
                            newContent = partial,
                            providerId = provider.id,
                            modelId = modelId,
                            reasoningText = partialReasoning,
                            citationsJson = partialCitationsJson
                        )
                        persistOrUpdateMessage(updated, isTemp)
                        if (!isTemp) updateConversationPreview(convId, partial)
                    }
                    else -> {
                        saveAssistantReply(
                            convId = convId,
                            content = partial,
                            provider = provider,
                            modelId = modelId,
                            reasoningText = partialReasoning,
                            citationsJson = partialCitationsJson,
                            isTemp = isTemp
                        )
                    }
                }
            }
        }
    }

    private suspend fun persistOrUpdateMessage(msg: MessageEntity, isTemp: Boolean) {
        if (isTemp) {
            _activeMessages.update { list ->
                val idx = list.indexOfFirst { it.id == msg.id }
                if (idx >= 0) {
                    list.toMutableList().apply { set(idx, msg) }
                } else {
                    list + msg
                }
            }
        } else {
            repository.saveMessage(msg)
        }
    }

    private suspend fun deleteMessagesAfterInSession(convId: String, afterTimestamp: Long, isTemp: Boolean) {
        if (isTemp) {
            _activeMessages.update { list -> list.filter { it.createdAt <= afterTimestamp } }
        } else {
            repository.deleteMessagesAfter(convId, afterTimestamp)
        }
    }

    private suspend fun getSessionMessagesOnce(convId: String, isTemp: Boolean): List<MessageEntity> =
        if (isTemp) _activeMessages.value else repository.getMessagesOnce(convId)

    private suspend fun updateConversationPreview(convId: String, content: String) {
        if (convId == TEMP_CONVERSATION_ID) return
        repository.getConversation(convId)?.let { conv ->
            repository.upsertConversation(
                conv.copy(
                    preview = content.take(90),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    private suspend fun saveAssistantReply(
        convId: String,
        content: String,
        provider: AiProviderId,
        modelId: String,
        isError: Boolean = false,
        generatedPath: String = "",
        reasoningText: String = "",
        citationsJson: String = "",
        searchSuggestionsHtml: String = "",
        isTemp: Boolean = false
    ): String {
        val assistantMsg = MessageEntity(
            id = UUID.randomUUID().toString(),
            conversationId = convId,
            role = "assistant",
            content = content,
            providerId = provider.id,
            modelId = modelId,
            generatedImagePaths = generatedPath,
            isError = isError,
            reasoningText = reasoningText,
            citationsJson = citationsJson,
            searchSuggestionsHtml = searchSuggestionsHtml
        )
        persistOrUpdateMessage(assistantMsg, isTemp)
        if (!isTemp) updateConversationPreview(convId, content)
        return assistantMsg.id
    }

    private fun mergeContinuation(existing: String, continuation: String): String {
        val left = existing.trimEnd()
        val right = continuation.trimStart()
        return if (left.isEmpty()) right else "$left\n$right"
    }

    private fun mergeContinuationIntoMessage(
        target: MessageEntity,
        continuation: String,
        usedModel: String,
        extraReasoning: String = "",
        extraCitationsJson: String = "",
        extraSearchHtml: String = ""
    ): MessageEntity {
        val merged = mergeContinuation(target.content, continuation)
        val mergedReasoning = when {
            extraReasoning.isBlank() -> target.reasoningText
            target.reasoningText.isBlank() -> extraReasoning
            else -> "${target.reasoningText.trimEnd()}\n\n$extraReasoning"
        }
        val mergedCitations = WebCitationsCodec.encode(
            WebCitationsCodec.decode(target.citationsJson) + WebCitationsCodec.decode(extraCitationsJson)
        )
        val mergedSearchHtml = extraSearchHtml.ifBlank { target.searchSuggestionsHtml }
        if (target.versionsJson.isBlank()) {
            return target.copy(
                content = merged,
                modelId = usedModel,
                reasoningText = mergedReasoning,
                citationsJson = mergedCitations,
                searchSuggestionsHtml = mergedSearchHtml
            )
        }
        val versions = MessageVersionsCodec.decode(target).toMutableList()
        val idx = target.activeVersionIndex.coerceIn(0, (versions.size - 1).coerceAtLeast(0))
        if (versions.isNotEmpty()) {
            versions[idx] = versions[idx].copy(
                content = merged,
                modelId = usedModel,
                reasoningText = mergedReasoning,
                citationsJson = mergedCitations,
                searchSuggestionsHtml = mergedSearchHtml
            )
        }
        return target.copy(
            content = merged,
            modelId = usedModel,
            reasoningText = mergedReasoning,
            citationsJson = mergedCitations,
            searchSuggestionsHtml = mergedSearchHtml,
            versionsJson = MessageVersionsCodec.encode(versions)
        )
    }

    fun switchMessageVersion(messageId: String, targetIndex: Int) {
        val msg = _activeMessages.value.firstOrNull { it.id == messageId } ?: return
        val isTemp = _isTemporaryChat.value || msg.conversationId == TEMP_CONVERSATION_ID
        val updated = MessageVersionsCodec.selectVersion(msg, targetIndex)
        viewModelScope.launch {
            persistOrUpdateMessage(updated, isTemp)
            if (!isTemp && _activeMessages.value.lastOrNull()?.id == messageId) {
                updateConversationPreview(msg.conversationId, updated.content)
            }
        }
    }

    fun editAndResendMessage(userMessage: MessageEntity, newContent: String) {
        val trimmed = newContent.trim()
        if (trimmed.isBlank() || _isSending.value) return
        val convId = userMessage.conversationId
        val isTemp = _isTemporaryChat.value || convId == TEMP_CONVERSATION_ID

        followUpJob?.cancel()
        _suggestedFollowUps.value = emptyList()
        activeChatStreamJob?.cancel()
        activeChatStreamJob = viewModelScope.launch {
            deleteMessagesAfterInSession(convId, userMessage.createdAt, isTemp)
            val updatedUser = userMessage.copy(content = trimmed)
            persistOrUpdateMessage(updatedUser, isTemp)

            activeStreamingConversationId = convId
            activeStreamingIsTemporary = isTemp
            activeContinueTarget = null
            activeReplaceTarget = null
            _isSending.value = true
            _streamingMessage.value = ""
            _streamingReasoning.value = ""
            _isSearchingWeb.value = false
            _streamingCitations.value = emptyList()

            val provider = _activeProvider.value
            val modelId = _activeModelId.value
            val prefs = preferences.value
            val conv = if (isTemp) null else repository.getConversation(convId)
            val resolvedSystemPrompt = buildSystemPrompt(
                langCode = prefs.languageCode,
                prefs = prefs,
                toolId = conv?.toolId,
                isTempChat = isTemp
            )

            val allAfter = getSessionMessagesOnce(convId, isTemp)
            val historyLimit = if (prefs.memoryEnabled) 20 else 12
            val turns = allAfter
                .filter { !it.isError && it.content.isNotBlank() }
                .takeLast(historyLimit)
                .map { ChatTurnMessage(it.role, it.content) }

            val config = AiRequestConfig(
                providerId = provider,
                modelId = modelId,
                systemPrompt = resolvedSystemPrompt,
                temperature = prefs.temperature,
                maxTokens = prefs.maxTokens,
                stream = prefs.streamResponses,
                deepThinking = prefs.deepThinkingEnabled,
                webSearch = prefs.webSearchEnabled
            )
            try {
                var finalText = ""
                var finalReasoning = ""
                var finalCitations: List<WebCitation> = emptyList()
                var finalSearchHtml = ""
                var usedModel = modelId
                var reachedTokenLimit = false
                var err: String? = null
                repository.orchestrator.streamChat(turns, config).collect { evt ->
                    when (evt) {
                        is AiStreamEvent.SearchingWeb -> _isSearchingWeb.value = true
                        is AiStreamEvent.Delta -> {
                            _isSearchingWeb.value = false
                            _streamingMessage.value = evt.text
                            if (evt.reasoningText.isNotEmpty()) _streamingReasoning.value = evt.reasoningText
                            if (evt.citations.isNotEmpty()) _streamingCitations.value = evt.citations
                            if (evt.searchSuggestionsHtml.isNotBlank()) finalSearchHtml = evt.searchSuggestionsHtml
                        }
                        is AiStreamEvent.Complete -> {
                            _isSearchingWeb.value = false
                            finalText = evt.fullText
                            finalReasoning = evt.reasoningText.ifBlank { _streamingReasoning.value }
                            usedModel = evt.modelUsed
                            reachedTokenLimit = evt.reachedTokenLimit
                            finalCitations = evt.citations.ifEmpty { _streamingCitations.value }
                            finalSearchHtml = evt.searchSuggestionsHtml.ifBlank { finalSearchHtml }
                        }
                        is AiStreamEvent.Error -> {
                            _isSearchingWeb.value = false
                            err = evt.message
                        }
                    }
                }
                if (err != null) {
                    saveAssistantReply(convId, err!!, provider, usedModel, isError = true, isTemp = isTemp)
                } else if (finalText.isNotBlank()) {
                    val savedId = saveAssistantReply(
                        convId = convId,
                        content = finalText,
                        provider = provider,
                        modelId = usedModel,
                        reasoningText = finalReasoning,
                        citationsJson = WebCitationsCodec.encode(finalCitations),
                        searchSuggestionsHtml = finalSearchHtml,
                        isTemp = isTemp
                    )
                    if (reachedTokenLimit) {
                        _truncatedMessageIds.update { it + savedId }
                    }
                    scheduleFollowUpSuggestions(convId, trimmed, finalText, provider, usedModel, prefs.languageCode, isTemp)
                    scheduleMemoryExtraction(trimmed, finalText, provider, usedModel)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("NexAiViewModel", "Edit & resend failed", e)
                saveAssistantReply(convId, e.localizedMessage ?: "Unexpected error.", provider, modelId, isError = true, isTemp = isTemp)
            } finally {
                activeStreamingConversationId = null
                activeStreamingIsTemporary = false
                activeContinueTarget = null
                activeReplaceTarget = null
                _streamingMessage.value = null
                _streamingReasoning.value = ""
                _isSearchingWeb.value = false
                _streamingCitations.value = emptyList()
                _isSending.value = false
            }
        }
    }

    fun regenerateResponse(assistantMessage: MessageEntity) {
        if (_isSending.value) return
        val convId = assistantMessage.conversationId
        val isTemp = _isTemporaryChat.value || convId == TEMP_CONVERSATION_ID
        followUpJob?.cancel()
        _suggestedFollowUps.value = emptyList()
        activeChatStreamJob?.cancel()
        activeChatStreamJob = viewModelScope.launch {
            val all = getSessionMessagesOnce(convId, isTemp)
            val idx = all.indexOfFirst { it.id == assistantMessage.id }
            if (idx <= 0) return@launch
            val priorUser = all.take(idx).lastOrNull { it.role == "user" } ?: return@launch
            _truncatedMessageIds.update { it - assistantMessage.id }
            deleteMessagesAfterInSession(convId, assistantMessage.createdAt, isTemp)

            activeStreamingConversationId = convId
            activeStreamingIsTemporary = isTemp
            activeContinueTarget = null
            activeReplaceTarget = assistantMessage
            _isSending.value = true
            _streamingMessage.value = ""
            _streamingReasoning.value = ""
            _isSearchingWeb.value = false
            _streamingCitations.value = emptyList()
            val provider = _activeProvider.value
            val modelId = _activeModelId.value
            val prefs = preferences.value
            val conv = if (isTemp) null else repository.getConversation(convId)
            val resolvedSystemPrompt = buildSystemPrompt(
                langCode = prefs.languageCode,
                prefs = prefs,
                toolId = conv?.toolId,
                isTempChat = isTemp
            )

            val historyLimit = if (prefs.memoryEnabled) 20 else 12
            val turns = all.take(idx)
                .filter { !it.isError && it.content.isNotBlank() }
                .takeLast(historyLimit)
                .map { ChatTurnMessage(it.role, it.content) }
            if (turns.isEmpty()) {
                activeStreamingConversationId = null
                activeStreamingIsTemporary = false
                activeReplaceTarget = null
                _streamingMessage.value = null
                _streamingReasoning.value = ""
                _isSearchingWeb.value = false
                _streamingCitations.value = emptyList()
                _isSending.value = false
                return@launch
            }

            val config = AiRequestConfig(
                providerId = provider,
                modelId = modelId,
                systemPrompt = resolvedSystemPrompt,
                temperature = prefs.temperature,
                maxTokens = prefs.maxTokens,
                stream = prefs.streamResponses,
                deepThinking = prefs.deepThinkingEnabled,
                webSearch = prefs.webSearchEnabled
            )
            try {
                var finalText = ""
                var finalReasoning = ""
                var finalCitations: List<WebCitation> = emptyList()
                var finalSearchHtml = ""
                var usedModel = modelId
                var reachedTokenLimit = false
                var err: String? = null
                repository.orchestrator.streamChat(turns, config).collect { evt ->
                    when (evt) {
                        is AiStreamEvent.SearchingWeb -> _isSearchingWeb.value = true
                        is AiStreamEvent.Delta -> {
                            _isSearchingWeb.value = false
                            _streamingMessage.value = evt.text
                            if (evt.reasoningText.isNotEmpty()) _streamingReasoning.value = evt.reasoningText
                            if (evt.citations.isNotEmpty()) _streamingCitations.value = evt.citations
                            if (evt.searchSuggestionsHtml.isNotBlank()) finalSearchHtml = evt.searchSuggestionsHtml
                        }
                        is AiStreamEvent.Complete -> {
                            _isSearchingWeb.value = false
                            finalText = evt.fullText
                            finalReasoning = evt.reasoningText.ifBlank { _streamingReasoning.value }
                            usedModel = evt.modelUsed
                            reachedTokenLimit = evt.reachedTokenLimit
                            finalCitations = evt.citations.ifEmpty { _streamingCitations.value }
                            finalSearchHtml = evt.searchSuggestionsHtml.ifBlank { finalSearchHtml }
                        }
                        is AiStreamEvent.Error -> {
                            _isSearchingWeb.value = false
                            err = evt.message
                        }
                    }
                }
                if (err != null) {
                    saveAssistantReply(convId, err!!, provider, usedModel, isError = true, isTemp = isTemp)
                } else if (finalText.isNotBlank()) {
                    val updated = MessageVersionsCodec.appendVersion(
                        existing = assistantMessage,
                        newContent = finalText,
                        providerId = provider.id,
                        modelId = usedModel,
                        reasoningText = finalReasoning,
                        citationsJson = WebCitationsCodec.encode(finalCitations),
                        searchSuggestionsHtml = finalSearchHtml
                    )
                    persistOrUpdateMessage(updated, isTemp)
                    if (!isTemp) updateConversationPreview(convId, finalText)
                    if (reachedTokenLimit) {
                        _truncatedMessageIds.update { it + updated.id }
                    }
                    scheduleFollowUpSuggestions(convId, priorUser.content, finalText, provider, usedModel, prefs.languageCode, isTemp)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("NexAiViewModel", "Regenerate stream failed", e)
                saveAssistantReply(convId, e.localizedMessage ?: "Unexpected error.", provider, modelId, isError = true, isTemp = isTemp)
            } finally {
                activeStreamingConversationId = null
                activeStreamingIsTemporary = false
                activeContinueTarget = null
                activeReplaceTarget = null
                _streamingMessage.value = null
                _streamingReasoning.value = ""
                _isSearchingWeb.value = false
                _streamingCitations.value = emptyList()
                _isSending.value = false
            }
        }
    }

    fun transformResponse(assistantMessage: MessageEntity, mode: ResponseTransformMode) {
        if (_isSending.value || assistantMessage.isError) return
        val convId = assistantMessage.conversationId
        val isTemp = _isTemporaryChat.value || convId == TEMP_CONVERSATION_ID
        followUpJob?.cancel()
        _suggestedFollowUps.value = emptyList()
        activeChatStreamJob?.cancel()
        activeChatStreamJob = viewModelScope.launch {
            val all = getSessionMessagesOnce(convId, isTemp)
            val idx = all.indexOfFirst { it.id == assistantMessage.id }
            if (idx < 0) return@launch
            _truncatedMessageIds.update { it - assistantMessage.id }

            activeStreamingConversationId = convId
            activeStreamingIsTemporary = isTemp
            activeContinueTarget = null
            activeReplaceTarget = assistantMessage
            _isSending.value = true
            _streamingMessage.value = ""
            _streamingReasoning.value = ""
            _isSearchingWeb.value = false
            _streamingCitations.value = emptyList()

            val provider = _activeProvider.value
            val modelId = _activeModelId.value
            val prefs = preferences.value
            val isArabic = prefs.languageCode == "ar" || assistantMessage.content.any { it in '\u0600'..'\u06FF' }
            val conv = if (isTemp) null else repository.getConversation(convId)
            val resolvedSystemPrompt = buildSystemPrompt(
                langCode = prefs.languageCode,
                prefs = prefs,
                toolId = conv?.toolId,
                isTempChat = isTemp
            )

            val priorContext = all.take(idx)
                .filter { !it.isError && it.content.isNotBlank() }
                .takeLast(8)
                .map { ChatTurnMessage(it.role, it.content) }
            val transformPrompt = buildString {
                append(mode.instruction(isArabic))
                append("\n\n---\n")
                append(assistantMessage.content)
            }
            val turns = priorContext + ChatTurnMessage("user", transformPrompt)

            val config = AiRequestConfig(
                providerId = provider,
                modelId = modelId,
                systemPrompt = resolvedSystemPrompt,
                temperature = prefs.temperature,
                maxTokens = prefs.maxTokens,
                stream = prefs.streamResponses,
                deepThinking = prefs.deepThinkingEnabled
            )
            try {
                var finalText = ""
                var finalReasoning = ""
                var usedModel = modelId
                var reachedTokenLimit = false
                var err: String? = null
                repository.orchestrator.streamChat(turns, config).collect { evt ->
                    when (evt) {
                        is AiStreamEvent.SearchingWeb -> _isSearchingWeb.value = true
                        is AiStreamEvent.Delta -> {
                            _isSearchingWeb.value = false
                            _streamingMessage.value = evt.text
                            if (evt.reasoningText.isNotEmpty()) _streamingReasoning.value = evt.reasoningText
                        }
                        is AiStreamEvent.Complete -> {
                            _isSearchingWeb.value = false
                            finalText = evt.fullText
                            finalReasoning = evt.reasoningText.ifBlank { _streamingReasoning.value }
                            usedModel = evt.modelUsed
                            reachedTokenLimit = evt.reachedTokenLimit
                        }
                        is AiStreamEvent.Error -> {
                            _isSearchingWeb.value = false
                            err = evt.message
                        }
                    }
                }
                if (err != null) {
                    saveAssistantReply(convId, err!!, provider, usedModel, isError = true, isTemp = isTemp)
                } else if (finalText.isNotBlank()) {
                    val updated = MessageVersionsCodec.appendVersion(
                        existing = assistantMessage,
                        newContent = finalText,
                        providerId = provider.id,
                        modelId = usedModel,
                        reasoningText = finalReasoning,
                        citationsJson = assistantMessage.citationsJson,
                        searchSuggestionsHtml = assistantMessage.searchSuggestionsHtml
                    )
                    persistOrUpdateMessage(updated, isTemp)
                    if (!isTemp && all.lastOrNull()?.id == assistantMessage.id) {
                        updateConversationPreview(convId, finalText)
                    }
                    if (reachedTokenLimit) {
                        _truncatedMessageIds.update { it + updated.id }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("NexAiViewModel", "Transform stream failed", e)
                saveAssistantReply(convId, e.localizedMessage ?: "Unexpected error.", provider, modelId, isError = true, isTemp = isTemp)
            } finally {
                activeStreamingConversationId = null
                activeStreamingIsTemporary = false
                activeContinueTarget = null
                activeReplaceTarget = null
                _streamingMessage.value = null
                _streamingReasoning.value = ""
                _isSearchingWeb.value = false
                _streamingCitations.value = emptyList()
                _isSending.value = false
            }
        }
    }

    fun continueResponse(assistantMessage: MessageEntity) {
        if (_isSending.value) return
        val convId = assistantMessage.conversationId
        val isTemp = _isTemporaryChat.value || convId == TEMP_CONVERSATION_ID
        followUpJob?.cancel()
        _suggestedFollowUps.value = emptyList()
        activeChatStreamJob?.cancel()
        activeChatStreamJob = viewModelScope.launch {
            val all = getSessionMessagesOnce(convId, isTemp)
            val idx = all.indexOfFirst { it.id == assistantMessage.id }
            if (idx < 0) return@launch
            _truncatedMessageIds.update { it - assistantMessage.id }

            activeStreamingConversationId = convId
            activeStreamingIsTemporary = isTemp
            activeContinueTarget = assistantMessage
            activeReplaceTarget = null
            _isSending.value = true
            _streamingMessage.value = ""
            _streamingReasoning.value = ""
            _isSearchingWeb.value = false
            _streamingCitations.value = emptyList()
            val provider = _activeProvider.value
            val modelId = _activeModelId.value
            val prefs = preferences.value
            val conv = if (isTemp) null else repository.getConversation(convId)
            val resolvedSystemPrompt = buildSystemPrompt(
                langCode = prefs.languageCode,
                prefs = prefs,
                toolId = conv?.toolId,
                isTempChat = isTemp
            )

            val historyTurns = all.take(idx + 1)
                .filter { !it.isError && it.content.isNotBlank() }
                .takeLast(15)
                .map { ChatTurnMessage(it.role, it.content) }
            val turns = historyTurns + ChatTurnMessage(
                role = "user",
                content = "Continue directly from where you stopped without repeating previous text."
            )

            val config = AiRequestConfig(
                providerId = provider,
                modelId = modelId,
                systemPrompt = resolvedSystemPrompt,
                temperature = prefs.temperature,
                maxTokens = prefs.maxTokens,
                stream = prefs.streamResponses,
                deepThinking = prefs.deepThinkingEnabled,
                webSearch = prefs.webSearchEnabled
            )
            try {
                var finalText = ""
                var finalReasoning = ""
                var finalCitations: List<WebCitation> = emptyList()
                var finalSearchHtml = ""
                var usedModel = modelId
                var reachedTokenLimit = false
                var err: String? = null
                repository.orchestrator.streamChat(turns, config).collect { evt ->
                    when (evt) {
                        is AiStreamEvent.SearchingWeb -> _isSearchingWeb.value = true
                        is AiStreamEvent.Delta -> {
                            _isSearchingWeb.value = false
                            _streamingMessage.value = evt.text
                            if (evt.reasoningText.isNotEmpty()) _streamingReasoning.value = evt.reasoningText
                            if (evt.citations.isNotEmpty()) _streamingCitations.value = evt.citations
                            if (evt.searchSuggestionsHtml.isNotBlank()) finalSearchHtml = evt.searchSuggestionsHtml
                        }
                        is AiStreamEvent.Complete -> {
                            _isSearchingWeb.value = false
                            finalText = evt.fullText
                            finalReasoning = evt.reasoningText.ifBlank { _streamingReasoning.value }
                            usedModel = evt.modelUsed
                            reachedTokenLimit = evt.reachedTokenLimit
                            finalCitations = evt.citations.ifEmpty { _streamingCitations.value }
                            finalSearchHtml = evt.searchSuggestionsHtml.ifBlank { finalSearchHtml }
                        }
                        is AiStreamEvent.Error -> {
                            _isSearchingWeb.value = false
                            err = evt.message
                        }
                    }
                }
                if (err != null) {
                    saveAssistantReply(convId, err!!, provider, usedModel, isError = true, isTemp = isTemp)
                } else if (finalText.isNotBlank()) {
                    val updated = mergeContinuationIntoMessage(
                        assistantMessage,
                        finalText,
                        usedModel,
                        finalReasoning,
                        WebCitationsCodec.encode(finalCitations),
                        finalSearchHtml
                    )
                    persistOrUpdateMessage(updated, isTemp)
                    if (!isTemp) updateConversationPreview(convId, updated.content)
                    if (reachedTokenLimit) {
                        _truncatedMessageIds.update { it + assistantMessage.id }
                    } else {
                        val lastUser = all.take(idx).lastOrNull { it.role == "user" }?.content.orEmpty()
                        scheduleFollowUpSuggestions(convId, lastUser, updated.content, provider, usedModel, prefs.languageCode, isTemp)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("NexAiViewModel", "Continue stream failed", e)
                saveAssistantReply(convId, e.localizedMessage ?: "Unexpected error.", provider, modelId, isError = true, isTemp = isTemp)
            } finally {
                activeStreamingConversationId = null
                activeStreamingIsTemporary = false
                activeContinueTarget = null
                activeReplaceTarget = null
                _streamingMessage.value = null
                _streamingReasoning.value = ""
                _isSearchingWeb.value = false
                _streamingCitations.value = emptyList()
                _isSending.value = false
            }
        }
    }

    private fun scheduleFollowUpSuggestions(
        convId: String,
        userPrompt: String,
        assistantReply: String,
        provider: AiProviderId,
        modelId: String,
        langCode: String,
        isTemp: Boolean = false
    ) {
        if (assistantReply.trim().length < 30) return
        followUpJob?.cancel()
        followUpJob = viewModelScope.launch {
            try {
                val followModel = if (provider == AiProviderId.GEMINI) "gemini-3.5-flash-lite" else modelId
                val replyArabic = assistantReply.any { it in '\u0600'..'\u06FF' }
                val langDirective = if (langCode == "ar" || replyArabic) {
                    "Write the 3 short follow-up questions in Arabic."
                } else {
                    "Write the 3 short follow-up questions in the same language as the reply."
                }
                val prompt = buildString {
                    append("Suggest 3 concise, high-value follow-up questions or next actions (under 65 chars each) that the user would naturally ask next. ")
                    append(langDirective)
                    append(" Return ONLY a JSON array of 3 strings, with no extra text.\n\n")
                    if (userPrompt.isNotBlank()) {
                        append("User asked: ").append(userPrompt.take(300)).append("\n\n")
                    }
                    append("Assistant replied: ").append(assistantReply.take(900))
                }
                val config = AiRequestConfig(
                    providerId = provider,
                    modelId = followModel,
                    systemPrompt = "You generate 3 short contextual follow-up prompts as a strict JSON array of strings.",
                    temperature = 0.4f,
                    maxTokens = 220,
                    stream = false
                )
                var resultText = ""
                repository.orchestrator.streamChat(
                    listOf(ChatTurnMessage("user", prompt)),
                    config
                ).collect { evt ->
                    if (evt is AiStreamEvent.Complete) {
                        resultText = evt.fullText
                    }
                }
                val stillSameSession = if (isTemp) _isTemporaryChat.value else _activeConversationId.value == convId
                if (stillSameSession && !_isSending.value) {
                    val suggestions = FollowUpSuggestionsParser.parse(resultText)
                    if (suggestions.isNotEmpty()) {
                        _suggestedFollowUps.value = suggestions
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Non-critical background enhancement; never disrupt chat UX
            }
        }
    }

    private fun scheduleMemoryExtraction(
        userPrompt: String,
        assistantReply: String,
        provider: AiProviderId,
        modelId: String
    ) {
        val prefs = preferences.value
        if (!prefs.memoryEnabled || _isTemporaryChat.value || userPrompt.trim().length < 16) return
        memoryExtractionJob?.cancel()
        memoryExtractionJob = viewModelScope.launch {
            try {
                val extractModel = if (provider == AiProviderId.GEMINI) "gemini-3.5-flash-lite" else modelId
                val existingFacts = UserMemoryCodec.decode(prefs.memoryItemsJson).map { it.fact }
                val extractionPrompt = buildString {
                    append("Identify ONLY durable, long-term personal facts, preferences, skills, tools, or ongoing projects explicitly revealed by the USER (not one-off trivia questions). ")
                    append("Write each fact concisely in the user's language (under 140 chars). ")
                    append("Do NOT repeat already known facts. Return ONLY a JSON array of 0 to 2 strings (or [] if none).\n\n")
                    if (existingFacts.isNotEmpty()) {
                        append("Already known:\n")
                        existingFacts.takeLast(12).forEach { append("- ").append(it).append('\n') }
                        append('\n')
                    }
                    append("User message: ").append(userPrompt.take(700)).append('\n')
                    append("Assistant reply context: ").append(assistantReply.take(250))
                }
                val config = AiRequestConfig(
                    providerId = provider,
                    modelId = extractModel,
                    systemPrompt = "You extract durable user profile facts into a strict JSON array of strings. Output [] whenever there are no lasting personal facts or preferences.",
                    temperature = 0.1f,
                    maxTokens = 160,
                    stream = false
                )
                var rawOut = ""
                repository.orchestrator.streamChat(
                    listOf(ChatTurnMessage("user", extractionPrompt)),
                    config
                ).collect { evt ->
                    if (evt is AiStreamEvent.Complete) {
                        rawOut = evt.fullText
                    }
                }
                val facts = MemoryExtractionParser.parse(rawOut)
                var latestAdded: String? = null
                facts.forEach { fact ->
                    if (repository.prefsRepo.addMemoryFact(fact, category = "auto")) {
                        latestAdded = fact
                    }
                }
                if (latestAdded != null && !_isTemporaryChat.value) {
                    _memorySavedNotice.value = latestAdded
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Silent background memory enhancement
            }
        }
    }

    fun setMessageFeedback(messageId: String, feedback: Int) {
        val isTemp = _isTemporaryChat.value
        if (isTemp) {
            _activeMessages.update { list ->
                list.map { if (it.id == messageId) it.copy(feedback = feedback) else it }
            }
        } else {
            viewModelScope.launch { repository.setMessageFeedback(messageId, feedback) }
        }
    }

    fun toggleSpeakMessage(messageId: String, text: String) {
        val isArabicPref = preferences.value.languageCode == "ar"
        if (!ttsReady || tts == null) {
            _voiceStatusNotice.value = if (isArabicPref) {
                "محرك القراءة الصوتية غير جاهز أو غير مدعوم على الجهاز."
            } else {
                "Text-to-speech engine is still initializing or unavailable."
            }
            return
        }
        if (_speakingMessageId.value == messageId) {
            tts?.stop()
            _speakingMessageId.value = null
            return
        }
        val cleanText = SpeechMarkdownSanitizer.sanitizeForSpeech(
            markdown = text,
            isArabicFallback = isArabicPref
        )
        if (cleanText.isBlank()) return

        tts?.stop()
        val useArabicVoice = SpeechMarkdownSanitizer.containsArabic(cleanText) || isArabicPref
        val targetLocale = if (useArabicVoice) Locale("ar") else Locale.US
        val langResult = tts?.setLanguage(targetLocale) ?: TextToSpeech.LANG_NOT_SUPPORTED
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.setLanguage(Locale.getDefault())
            _voiceStatusNotice.value = if (isArabicPref) {
                "حزمة الصوت لهذه اللغة غير مثبتة؛ سيتم استخدام الصوت الافتراضي."
            } else {
                "Voice pack for this language is missing; playing fallback voice."
            }
        }
        _speakingMessageId.value = messageId
        val speakStatus = tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, messageId)
        if (speakStatus == TextToSpeech.ERROR) {
            _speakingMessageId.value = null
        }
    }

    // ==================== Interactive Live Voice Studio ====================

    fun openLiveVoiceSession(startListeningImmediately: Boolean = true) {
        if (_isSending.value) stopGeneration()
        tts?.stop()
        _speakingMessageId.value = null
        liveLoopDelayJob?.cancel()
        liveVoiceJob?.cancel()
        synchronized(liveUtteranceLock) {
            pendingLiveUtterances.clear()
            currentLiveSessionToken++
        }
        liveStreamFinished = true

        val recent = _activeMessages.value
            .filter { !it.isError && it.content.isNotBlank() }
            .takeLast(6)
            .map { LiveVoiceTurn(id = it.id, role = it.role, text = it.content) }

        val initialPhase = if (startListeningImmediately) LiveVoicePhase.LISTENING else LiveVoicePhase.PAUSED
        _liveVoiceState.value = LiveVoiceUiState(
            isActive = true,
            phase = initialPhase,
            isMuted = !startListeningImmediately,
            recentTurns = recent,
            settings = _liveVoiceState.value.settings
        )
        if (startListeningImmediately) {
            _liveListenSignal.update { it + 1 }
        }
    }

    fun closeLiveVoiceSession() {
        liveLoopDelayJob?.cancel()
        liveVoiceJob?.cancel()
        liveVoiceJob = null
        synchronized(liveUtteranceLock) {
            pendingLiveUtterances.clear()
            currentLiveSessionToken++
        }
        liveStreamFinished = true
        tts?.stop()
        tts?.setPitch(1.0f)
        tts?.setSpeechRate(1.0f)
        _liveVoiceState.update { LiveVoiceUiState(settings = it.settings) }
    }

    fun updateLiveMicRms(rmsdB: Float) {
        if (!_liveVoiceState.value.isActive) return
        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
        _liveVoiceState.update { it.copy(micAmplitude = normalized) }
    }

    fun updateLivePartialTranscript(partial: String) {
        if (!_liveVoiceState.value.isActive || partial.isBlank()) return
        _liveVoiceState.update { it.copy(liveTranscript = partial.trim()) }
    }

    fun onLiveRecognizerError(message: String?, keepListening: Boolean = false) {
        if (!_liveVoiceState.value.isActive) return
        if (_liveVoiceState.value.phase != LiveVoicePhase.LISTENING) return
        if (keepListening && !_liveVoiceState.value.isMuted) {
            _liveListenSignal.update { it + 1 }
        } else {
            _liveVoiceState.update {
                it.copy(
                    phase = LiveVoicePhase.PAUSED,
                    micAmplitude = 0f,
                    statusNotice = message
                )
            }
        }
    }

    fun toggleLiveMute() {
        val state = _liveVoiceState.value
        if (!state.isActive) return
        val nextMuted = !state.isMuted
        if (nextMuted) {
            liveLoopDelayJob?.cancel()
            _liveVoiceState.update {
                it.copy(
                    isMuted = true,
                    micAmplitude = 0f,
                    phase = if (it.phase == LiveVoicePhase.LISTENING) LiveVoicePhase.PAUSED else it.phase
                )
            }
        } else {
            _liveVoiceState.update { it.copy(isMuted = false, statusNotice = null) }
            if (state.phase == LiveVoicePhase.PAUSED || state.phase == LiveVoicePhase.ERROR) {
                resumeLiveListening()
            }
        }
    }

    fun resumeLiveListening() {
        val state = _liveVoiceState.value
        if (!state.isActive) return
        if (state.phase == LiveVoicePhase.SPEAKING || state.phase == LiveVoicePhase.THINKING) {
            interruptLiveTurn()
            return
        }
        liveLoopDelayJob?.cancel()
        _liveVoiceState.update {
            it.copy(
                isMuted = false,
                phase = LiveVoicePhase.LISTENING,
                liveTranscript = "",
                statusNotice = null
            )
        }
        _liveListenSignal.update { it + 1 }
    }

    fun interruptLiveTurn() {
        val state = _liveVoiceState.value
        if (!state.isActive) return
        liveLoopDelayJob?.cancel()
        liveVoiceJob?.cancel()
        liveVoiceJob = null
        synchronized(liveUtteranceLock) {
            pendingLiveUtterances.clear()
            currentLiveSessionToken++
        }
        liveStreamFinished = true
        tts?.stop()
        val nextPhase = if (state.isMuted) LiveVoicePhase.PAUSED else LiveVoicePhase.LISTENING
        _liveVoiceState.update {
            it.copy(
                phase = nextPhase,
                isSearchingWeb = false,
                micAmplitude = 0f,
                liveTranscript = "",
                statusNotice = null
            )
        }
        if (nextPhase == LiveVoicePhase.LISTENING) {
            _liveListenSignal.update { it + 1 }
        }
    }

    fun pauseLiveSession() {
        val state = _liveVoiceState.value
        if (!state.isActive) return
        liveLoopDelayJob?.cancel()
        liveVoiceJob?.cancel()
        synchronized(liveUtteranceLock) {
            pendingLiveUtterances.clear()
            currentLiveSessionToken++
        }
        liveStreamFinished = true
        tts?.stop()
        _liveVoiceState.update {
            it.copy(
                phase = LiveVoicePhase.PAUSED,
                micAmplitude = 0f,
                isSearchingWeb = false
            )
        }
    }

    fun updateLiveVoiceSettings(settings: LiveVoiceSettings) {
        _liveVoiceState.update { it.copy(settings = settings) }
    }

    fun submitLiveVoiceTurn(rawSpokenText: String) {
        val spoken = rawSpokenText.trim()
        if (spoken.isBlank()) {
            onLiveRecognizerError(null, keepListening = false)
            return
        }
        if (!_liveVoiceState.value.isActive) return

        liveLoopDelayJob?.cancel()
        liveVoiceJob?.cancel()
        tts?.stop()

        val turnToken: Long
        synchronized(liveUtteranceLock) {
            pendingLiveUtterances.clear()
            currentLiveSessionToken++
            turnToken = currentLiveSessionToken
        }
        liveStreamFinished = false

        val provider = _activeProvider.value
        val modelId = _activeModelId.value
        val prefs = preferences.value
        val isTemp = _isTemporaryChat.value
        val userTurnId = UUID.randomUUID().toString()

        _liveVoiceState.update { state ->
            state.copy(
                phase = LiveVoicePhase.THINKING,
                micAmplitude = 0f,
                liveTranscript = spoken,
                aiCaptionText = "",
                statusNotice = null,
                isSearchingWeb = false,
                recentTurns = (state.recentTurns + LiveVoiceTurn(userTurnId, "user", spoken)).takeLast(8)
            )
        }

        liveVoiceJob = viewModelScope.launch {
            val convId = if (isTemp) {
                TEMP_CONVERSATION_ID
            } else {
                _activeConversationId.value ?: UUID.randomUUID().toString().also { newId ->
                    repository.createOrGetConversation(
                        id = newId,
                        title = spoken.take(44),
                        providerId = provider,
                        modelId = modelId
                    )
                    _activeConversationId.value = newId
                    messageObserverJob?.cancel()
                    messageObserverJob = viewModelScope.launch {
                        repository.observeMessages(newId).collectLatest { list ->
                            _activeMessages.value = list
                        }
                    }
                }
            }

            val userMsg = MessageEntity(
                id = userTurnId,
                conversationId = convId,
                role = "user",
                content = spoken,
                providerId = provider.id,
                modelId = modelId
            )
            persistOrUpdateMessage(userMsg, isTemp)

            val historyBefore = getSessionMessagesOnce(convId, isTemp)
            val historyLimit = if (prefs.memoryEnabled) 16 else 10
            val turns = buildList {
                historyBefore.dropLast(1)
                    .filter { !it.isError && it.content.isNotBlank() }
                    .takeLast(historyLimit)
                    .forEach { msg -> add(ChatTurnMessage(msg.role, msg.content)) }
                add(ChatTurnMessage("user", spoken))
            }

            val conv = if (isTemp) null else repository.getConversation(convId)
            val voiceDirective = buildString {
                append("\n\n[Live Voice Conversation Mode]\n")
                append("The user is speaking to you live via voice. Respond naturally in clear, concise, conversational sentences suitable for listening aloud. ")
                append("Avoid dense markdown tables, excessive formatting symbols, or long raw code blocks unless specifically requested.")
            }
            val systemPrompt = buildSystemPrompt(
                langCode = prefs.languageCode,
                prefs = prefs,
                toolId = conv?.toolId,
                isTempChat = isTemp
            ) + voiceDirective

            val config = AiRequestConfig(
                providerId = provider,
                modelId = modelId,
                systemPrompt = systemPrompt,
                temperature = prefs.temperature,
                maxTokens = prefs.maxTokens.coerceAtMost(2048),
                stream = true,
                deepThinking = false,
                webSearch = prefs.webSearchEnabled
            )

            val isArabicSession = SpeechMarkdownSanitizer.containsArabic(spoken) || prefs.languageCode == "ar"
            val chunker = LiveSpeechChunker(isArabicFallback = isArabicSession)
            var isFirstAudioChunk = true
            var fullText = ""
            var finalModel = modelId
            var finalCitations: List<WebCitation> = emptyList()
            var finalSearchHtml = ""
            var errorMessage: String? = null

            try {
                repository.orchestrator.streamChat(turns, config).collect { event ->
                    when (event) {
                        is AiStreamEvent.SearchingWeb -> {
                            _liveVoiceState.update { it.copy(isSearchingWeb = true) }
                        }
                        is AiStreamEvent.Delta -> {
                            _liveVoiceState.update {
                                it.copy(
                                    isSearchingWeb = false,
                                    aiCaptionText = event.text
                                )
                            }
                            val readyChunks = chunker.pushDelta(event.text)
                            readyChunks.forEach { sentence ->
                                if (enqueueLiveSpeechChunk(sentence, isArabicSession, turnToken, isFirstAudioChunk)) {
                                    isFirstAudioChunk = false
                                }
                            }
                        }
                        is AiStreamEvent.Complete -> {
                            fullText = event.fullText
                            finalModel = event.modelUsed
                            finalCitations = event.citations
                            finalSearchHtml = event.searchSuggestionsHtml
                            _liveVoiceState.update {
                                it.copy(
                                    isSearchingWeb = false,
                                    aiCaptionText = fullText
                                )
                            }
                        }
                        is AiStreamEvent.Error -> {
                            errorMessage = event.message
                        }
                    }
                }

                if (errorMessage != null) {
                    liveStreamFinished = true
                    _liveVoiceState.update {
                        it.copy(
                            phase = LiveVoicePhase.ERROR,
                            isSearchingWeb = false,
                            statusNotice = errorMessage
                        )
                    }
                } else if (fullText.isNotBlank()) {
                    val tailChunks = chunker.flushRemaining(fullText)
                    tailChunks.forEach { tail ->
                        if (enqueueLiveSpeechChunk(tail, isArabicSession, turnToken, isFirstAudioChunk)) {
                            isFirstAudioChunk = false
                        }
                    }
                    liveStreamFinished = true

                    val savedId = saveAssistantReply(
                        convId = convId,
                        content = fullText,
                        provider = provider,
                        modelId = finalModel,
                        citationsJson = WebCitationsCodec.encode(finalCitations),
                        searchSuggestionsHtml = finalSearchHtml,
                        isTemp = isTemp
                    )
                    _liveVoiceState.update { state ->
                        state.copy(
                            recentTurns = (state.recentTurns + LiveVoiceTurn(savedId, "assistant", fullText)).takeLast(8)
                        )
                    }
                    scheduleMemoryExtraction(spoken, fullText, provider, finalModel)

                    val hasQueuedAudio = synchronized(liveUtteranceLock) { pendingLiveUtterances.isNotEmpty() }
                    if (!hasQueuedAudio) {
                        if (!ttsReady) {
                            val isArabicPref = preferences.value.languageCode == "ar"
                            val notice = if (isArabicPref) {
                                "محرك النطق غير جاهز — يمكنك متابعة القراءة من الشاشة."
                            } else {
                                "Voice output unavailable — reading captions."
                            }
                            _liveVoiceState.update {
                                it.copy(phase = LiveVoicePhase.PAUSED, micAmplitude = 0f, statusNotice = notice)
                            }
                        } else {
                            transitionAfterLiveSpeechCompleted(turnToken)
                        }
                    }
                } else {
                    liveStreamFinished = true
                    transitionAfterLiveSpeechCompleted(turnToken)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                liveStreamFinished = true
                _liveVoiceState.update {
                    it.copy(
                        phase = LiveVoicePhase.ERROR,
                        isSearchingWeb = false,
                        statusNotice = e.localizedMessage ?: "Live voice failed."
                    )
                }
            }
        }
    }

    private fun enqueueLiveSpeechChunk(
        spokenChunk: String,
        isArabicHint: Boolean,
        sessionToken: Long,
        flushQueue: Boolean
    ): Boolean {
        if (!ttsReady || tts == null || spokenChunk.isBlank()) return false
        if (!_liveVoiceState.value.isActive || sessionToken != currentLiveSessionToken) return false

        val settings = _liveVoiceState.value.settings
        val persona = VoicePersona.fromId(settings.personaId)
        val useArabic = SpeechMarkdownSanitizer.containsArabic(spokenChunk) || isArabicHint
        val locale = if (useArabic) Locale("ar") else Locale.US
        val langResult = tts?.setLanguage(locale) ?: TextToSpeech.LANG_NOT_SUPPORTED
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.setLanguage(Locale.getDefault())
        }
        tts?.setPitch(persona.pitch.coerceIn(0.6f, 1.5f))
        tts?.setSpeechRate((settings.speechRate * persona.rateMultiplier).coerceIn(0.6f, 1.8f))

        val uttId = synchronized(liveUtteranceLock) {
            if (sessionToken != currentLiveSessionToken) return false
            liveUtteranceSeq++
            val id = "live_${sessionToken}_${liveUtteranceSeq}"
            pendingLiveUtterances.add(id)
            id
        }

        _liveVoiceState.update {
            if (it.isActive && sessionToken == currentLiveSessionToken) {
                it.copy(phase = LiveVoicePhase.SPEAKING)
            } else it
        }

        val queueMode = if (flushQueue) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        val status = tts?.speak(spokenChunk, queueMode, null, uttId) ?: TextToSpeech.ERROR
        if (status == TextToSpeech.ERROR) {
            synchronized(liveUtteranceLock) { pendingLiveUtterances.remove(uttId) }
            return false
        }
        return true
    }

    private fun handleLiveUtteranceCompleted(utteranceId: String?) {
        if (utteranceId == null || !utteranceId.startsWith("live_")) return
        val token = currentLiveSessionToken
        if (!utteranceId.startsWith("live_${token}_")) return

        val allDone = synchronized(liveUtteranceLock) {
            pendingLiveUtterances.remove(utteranceId)
            pendingLiveUtterances.isEmpty() && liveStreamFinished
        }
        if (allDone && _liveVoiceState.value.isActive) {
            transitionAfterLiveSpeechCompleted(token)
        }
    }

    private fun transitionAfterLiveSpeechCompleted(sessionToken: Long) {
        liveLoopDelayJob?.cancel()
        liveLoopDelayJob = viewModelScope.launch {
            val current = _liveVoiceState.value
            if (!current.isActive || sessionToken != currentLiveSessionToken) return@launch
            if (current.settings.autoListenLoop && !current.isMuted) {
                // Short acoustic guard delay prevents device speaker echo from triggering mic
                delay(380L)
                val fresh = _liveVoiceState.value
                if (fresh.isActive && sessionToken == currentLiveSessionToken && !fresh.isMuted &&
                    (fresh.phase == LiveVoicePhase.SPEAKING || fresh.phase == LiveVoicePhase.THINKING)
                ) {
                    _liveVoiceState.update {
                        it.copy(
                            phase = LiveVoicePhase.LISTENING,
                            liveTranscript = "",
                            micAmplitude = 0f
                        )
                    }
                    _liveListenSignal.update { it + 1 }
                }
            } else {
                _liveVoiceState.update {
                    it.copy(phase = LiveVoicePhase.PAUSED, micAmplitude = 0f)
                }
            }
        }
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
                        is AiStreamEvent.SearchingWeb -> Unit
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
                                is AiStreamEvent.SearchingWeb -> Unit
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

    suspend fun buildSharedTranscriptText(conversationId: String): String {
        val conv = repository.getConversation(conversationId)
        val msgs = repository.getMessagesOnce(conversationId)
        return buildString {
            append(conv?.title ?: "Clon ai Chat").append("\n")
            append("=".repeat(32)).append("\n\n")
            msgs.forEach { msg ->
                val who = if (msg.role == "user") "You" else "Clon ai (${msg.modelId})"
                append(who).append(":\n").append(msg.content).append("\n\n")
            }
        }
    }

    fun computeCacheSizeLabel(): String {
        val cacheDir = getApplication<Application>().cacheDir
        var bytes = 0L
        cacheDir?.walkTopDown()?.forEach { file ->
            if (file.isFile) bytes += file.length()
        }
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb < 0.1) "0.1 MB" else String.format(Locale.US, "%.1f MB", mb)
    }

    fun clearAppCache(): String {
        val cacheDir = getApplication<Application>().cacheDir
        cacheDir?.listFiles()?.forEach { child ->
            if (child.name != "datastore") {
                child.deleteRecursively()
            }
        }
        return computeCacheSizeLabel()
    }

    suspend fun deleteAllLocalDataAndResetProfile() {
        stopCloudSync()
        repository.clearAllLocalRecords()
        runCatching {
            java.io.File(getApplication<Application>().filesDir, "generated_images").deleteRecursively()
        }
        clearAppCache()
        repository.prefsRepo.clearMemoryFacts()
        repository.prefsRepo.setCustomInstructions("")
        repository.prefsRepo.resetProfileToGuest()
        startNewConversation()
    }

    private fun buildSystemPrompt(
        langCode: String,
        prefs: UserPreferences,
        toolId: String?,
        isTempChat: Boolean,
        overridePrompt: String? = null
    ): String {
        val base = overridePrompt
            ?: toolId?.let { id -> AiToolType.entries.firstOrNull { it.id == id }?.systemPrompt }
            ?: defaultChatSystemPrompt(langCode, prefs)
        if (isTempChat) return base

        return buildString {
            append(base)
            when (prefs.aiResponseMode.lowercase()) {
                "fast" -> append("\nBe direct, concise, and prioritize fast readable answers.")
                "creative" -> append("\nBe imaginative, expressive, and explore rich creative angles.")
            }
            if (prefs.codeFileToolsEnabled) {
                append("\nWhen providing code, interactive HTML/SVG/CSS demos, CSV datasets, or Mermaid diagrams, wrap them cleanly in fenced code blocks.")
            }
            if (prefs.customInstructions.isNotBlank()) {
                append("\n\n[User Custom Instructions]\n")
                append(prefs.customInstructions.trim())
            }
            if (prefs.memoryEnabled) {
                val memories = UserMemoryCodec.decode(prefs.memoryItemsJson)
                if (memories.isNotEmpty()) {
                    append("\n\n[Remembered User Context — apply naturally when relevant without repeating verbatim unless asked]\n")
                    memories.takeLast(15).forEach { item ->
                        append("- ").append(item.fact).append('\n')
                    }
                }
            }
        }
    }

    private fun defaultChatSystemPrompt(langCode: String, prefs: UserPreferences = UserPreferences()): String {
        val targetLang = when (prefs.responseLanguageMode.lowercase()) {
            "en" -> "Always respond in English."
            "ar" -> "Always respond in clear, natural Arabic."
            "fr" -> "Always respond in natural French."
            "es" -> "Always respond in natural Spanish."
            "de" -> "Always respond in natural German."
            "tr" -> "Always respond in natural Turkish."
            else -> if (prefs.autoDetectLanguage) {
                "Respond naturally in the same language as the user's message."
            } else {
                when (langCode.lowercase()) {
                    "ar" -> "Respond naturally in Arabic."
                    "fr" -> "Respond naturally in French."
                    "es" -> "Respond naturally in Spanish."
                    "de" -> "Respond naturally in German."
                    "tr" -> "Respond naturally in Turkish."
                    else -> "Respond clearly in English."
                }
            }
        }
        return "You are Clon ai, a refined, accurate, and thoughtful intelligent assistant. $targetLang Format answers cleanly with Markdown when helpful."
    }

    private companion object {
        const val TEMP_CONVERSATION_ID = "__temporary_chat__"
    }
}
