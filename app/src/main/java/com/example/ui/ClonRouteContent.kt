package com.example.ui

import androidx.compose.runtime.Composable
import com.example.ai.AiAttachment
import com.example.ai.AiModelInfo
import com.example.ai.AiProviderId
import com.example.ai.AiToolType
import com.example.ai.WebCitation
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.data.local.ProviderConfigEntity
import com.example.data.local.SavedResponseEntity
import com.example.data.prefs.UserPreferences
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AppearanceSettingsScreen
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DataControlsScreen
import com.example.ui.screens.GeneralSettingsScreen
import com.example.ui.screens.HelpSupportScreen
import com.example.ui.screens.LanguageSettingsScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ModelArenaScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.ProvidersSettingsScreen
import com.example.ui.screens.SettingsHomeScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.ToolWorkspaceScreen
import com.example.ui.screens.ToolsHubScreen
import com.google.firebase.auth.FirebaseUser

@Composable
fun ClonRouteContent(
    route: NexRoute,
    previousRoute: NexRoute,
    viewModel: NexAiViewModel,
    preferences: UserPreferences,
    currentUser: FirebaseUser?,
    isAuthLoading: Boolean,
    authError: String?,
    conversations: List<ConversationEntity>,
    activeConvId: String?,
    messages: List<MessageEntity>,
    streamingText: String?,
    isSending: Boolean,
    activeProvider: AiProviderId,
    activeModelId: String,
    pendingAttachments: List<AiAttachment>,
    providerConfigs: List<ProviderConfigEntity>,
    configuredKeysMap: Map<AiProviderId, Boolean>,
    testingProvider: AiProviderId?,
    speakingMessageId: String?,
    arenaSlots: List<ArenaModelSlot>,
    toolState: ToolWorkspaceState,
    savedResponses: List<SavedResponseEntity>,
    truncatedMessageIds: Set<String>,
    suggestedFollowUps: List<String>,
    streamingReasoning: String,
    isSearchingWeb: Boolean,
    streamingCitations: List<WebCitation>,
    isTemporaryChat: Boolean,
    memorySavedNotice: String?,
    vaultRecoveryProviders: List<String>,
    composerText: String,
    voiceDictationForTool: String,
    isListening: Boolean,
    isVoicePaused: Boolean,
    voiceElapsedSeconds: Int,
    voiceAmplitudeHistory: List<Float>,
    isCreateImageMode: Boolean,
    isAnalyzeCodeMode: Boolean,
    onComposerTextChange: (String) -> Unit,
    onClearVoiceDictationForTool: () -> Unit,
    onToggleCreateImageMode: () -> Unit,
    onToggleAnalyzeCodeMode: () -> Unit,
    onSendChat: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenModelSelector: () -> Unit,
    onOpenDefaultModelSelector: () -> Unit,
    onAttachImageClick: () -> Unit,
    onAttachFileClick: () -> Unit,
    onCameraClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onCancelVoice: () -> Unit,
    onTogglePauseVoice: () -> Unit,
    onSendVoice: () -> Unit,
    onOpenLiveVoice: () -> Unit,
    onNavigateTo: (NexRoute) -> Unit,
    onSetRoute: (NexRoute) -> Unit,
    onSplashFinished: () -> Unit,
    onGoogleSignIn: (Boolean) -> Unit,
    onEmailSignIn: (String, String) -> Unit,
    onEmailSignUp: (String, String, String) -> Unit,
    onForgotPassword: (String) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    when (route) {
        NexRoute.Splash -> {
            SplashScreen(onFinished = onSplashFinished)
        }

        NexRoute.Onboarding -> {
            OnboardingScreen(
                currentUser = currentUser,
                isAuthLoading = isAuthLoading,
                authError = authError,
                onGoogleSignInClick = { onGoogleSignIn(true) },
                onEmailSignInClick = onEmailSignIn,
                onEmailSignUpClick = onEmailSignUp,
                onForgotPasswordClick = onForgotPassword,
                onContinue = {
                    viewModel.completeOnboarding()
                    onSetRoute(NexRoute.Chat)
                }
            )
        }

        NexRoute.Chat -> {
            ChatScreen(
                messages = messages,
                conversations = conversations,
                activeConversationId = activeConvId,
                activeProvider = activeProvider,
                activeModelId = activeModelId,
                streamingText = streamingText,
                isSending = isSending,
                speakingMessageId = speakingMessageId,
                composerText = composerText,
                pendingAttachments = pendingAttachments,
                isListening = isListening,
                onBack = onOpenDrawer,
                onOpenDrawer = onOpenDrawer,
                onComposerTextChange = onComposerTextChange,
                onSend = onSendChat,
                onNewChat = { viewModel.startNewConversation() },
                onSelectConversation = viewModel::openConversation,
                onRenameConversation = viewModel::renameConversation,
                onDeleteConversation = viewModel::deleteConversation,
                onCameraClick = onCameraClick,
                onAttachFileClick = onAttachFileClick,
                onAttachImageClick = onAttachImageClick,
                onRemoveAttachment = viewModel::removePendingAttachment,
                onVoiceClick = onVoiceClick,
                isVoicePaused = isVoicePaused,
                voiceElapsedSeconds = voiceElapsedSeconds,
                voiceAmplitudeHistory = voiceAmplitudeHistory,
                onCancelVoice = onCancelVoice,
                onTogglePauseVoice = onTogglePauseVoice,
                onSendVoice = onSendVoice,
                onOpenModelSelector = onOpenModelSelector,
                onOpenProvidersSettings = { onNavigateTo(NexRoute.ProvidersSettings) },
                onOpenModelArena = { onNavigateTo(NexRoute.ModelArena) },
                onFeedback = viewModel::setMessageFeedback,
                onRegenerate = viewModel::regenerateResponse,
                onSpeakToggle = viewModel::toggleSpeakMessage,
                onBookmark = { msg ->
                    viewModel.bookmarkResponse(
                        title = msg.content.take(40),
                        content = msg.content,
                        providerId = msg.providerId,
                        modelId = msg.modelId,
                        category = "Chat"
                    )
                },
                truncatedMessageIds = truncatedMessageIds,
                suggestedFollowUps = suggestedFollowUps,
                onStop = viewModel::stopGeneration,
                onContinue = viewModel::continueResponse,
                onEditUserMessage = viewModel::editAndResendMessage,
                onSwitchVersion = viewModel::switchMessageVersion,
                onTransformResponse = viewModel::transformResponse,
                onSelectFollowUp = { prompt -> viewModel.sendChatMessage(prompt) },
                streamingReasoning = streamingReasoning,
                isDeepThinking = preferences.deepThinkingEnabled,
                isTemporaryChat = isTemporaryChat,
                memorySavedNotice = memorySavedNotice,
                onToggleDeepThinking = viewModel::toggleDeepThinking,
                onToggleTemporaryChat = viewModel::toggleTemporaryChat,
                onDismissMemoryNotice = viewModel::dismissMemoryNotice,
                isSearchingWeb = isSearchingWeb,
                streamingCitations = streamingCitations,
                isWebSearch = preferences.webSearchEnabled,
                onToggleWebSearch = viewModel::toggleWebSearch,
                isCreateImageMode = isCreateImageMode,
                onToggleCreateImageMode = onToggleCreateImageMode,
                isAnalyzeCodeMode = isAnalyzeCodeMode,
                onToggleAnalyzeCodeMode = onToggleAnalyzeCodeMode,
                autoScrollChat = preferences.autoScrollChat,
                onOpenLiveVoice = onOpenLiveVoice
            )
        }

        NexRoute.Tools -> {
            ToolsHubScreen(
                favoriteToolIds = preferences.favoriteAssistants,
                onToggleFavorite = viewModel::toggleFavoriteAssistant,
                onOpenTool = { tool ->
                    viewModel.openTool(tool)
                    onNavigateTo(NexRoute.ToolWorkspace(tool))
                },
                onOpenModelArena = { onNavigateTo(NexRoute.ModelArena) },
                onOpenProviders = { onNavigateTo(NexRoute.ProvidersSettings) },
                onOpenLiveVoice = onOpenLiveVoice,
                onBack = { onSetRoute(NexRoute.Chat) }
            )
        }

        NexRoute.Library -> {
            LibraryScreen(
                conversations = conversations,
                onBack = { onSetRoute(NexRoute.Chat) },
                onCreateNewImage = {
                    viewModel.openTool(AiToolType.IMAGE_GEN)
                    onNavigateTo(NexRoute.ToolWorkspace(AiToolType.IMAGE_GEN))
                }
            )
        }

        NexRoute.Bookmarks -> {
            BookmarksScreen(
                savedResponses = savedResponses,
                onBack = { onSetRoute(NexRoute.Chat) },
                onDeleteBookmark = viewModel::deleteBookmark,
                onSpeakBookmark = viewModel::toggleSpeakMessage
            )
        }

        is NexRoute.ToolWorkspace -> {
            ToolWorkspaceScreen(
                state = toolState,
                activeProvider = activeProvider,
                activeModelId = activeModelId,
                pendingAttachments = pendingAttachments,
                voiceInputText = voiceDictationForTool,
                isListening = isListening,
                onBack = { onSetRoute(NexRoute.Tools) },
                onOpenModelSelector = onOpenModelSelector,
                onAttachImageClick = onAttachImageClick,
                onAttachFileClick = onAttachFileClick,
                onRemoveAttachment = viewModel::removePendingAttachment,
                onVoiceClick = onVoiceClick,
                onRunPrompt = { promptText, genVisual ->
                    onClearVoiceDictationForTool()
                    viewModel.runToolPrompt(route.tool, promptText, pendingAttachments, genVisual)
                },
                onSpeakResult = { text -> viewModel.toggleSpeakMessage("tool_${route.tool.id}", text) },
                onBookmarkResult = { title, content ->
                    viewModel.bookmarkResponse(title, content, activeProvider.id, activeModelId, route.tool.id)
                }
            )
        }

        NexRoute.ModelArena -> {
            ModelArenaScreen(
                arenaSlots = arenaSlots,
                configuredKeysMap = configuredKeysMap,
                onBack = { onSetRoute(NexRoute.Tools) },
                onRunArena = viewModel::runModelArenaComparison,
                onSaveSession = viewModel::saveCurrentArenaSession
            )
        }

        NexRoute.ProvidersSettings -> {
            ProvidersSettingsScreen(
                providerConfigs = providerConfigs,
                testingProvider = testingProvider,
                defaultProviderId = preferences.defaultProviderId,
                defaultModelId = preferences.defaultModelId,
                getApiKey = viewModel::getApiKeyMaskedOrRaw,
                parseModels = viewModel::parseModels,
                onSaveKey = viewModel::saveProviderKey,
                onRemoveKey = viewModel::removeProviderKey,
                onTestConnection = viewModel::testProviderConnection,
                onSetEnabled = viewModel::setProviderEnabled,
                onSelectModel = viewModel::selectActiveModel,
                onBack = {
                    onSetRoute(
                        if (previousRoute == NexRoute.ProvidersSettings || previousRoute == NexRoute.Splash) {
                            NexRoute.Settings
                        } else {
                            previousRoute
                        }
                    )
                },
                vaultRecoveryProviders = vaultRecoveryProviders,
                onDismissVaultWarning = viewModel::dismissVaultRecoveryWarning
            )
        }

        NexRoute.Settings -> {
            SettingsHomeScreen(
                preferences = preferences,
                onClose = { onSetRoute(NexRoute.Chat) },
                onOpenGeneral = { onNavigateTo(NexRoute.GeneralSettings) },
                onOpenAppearance = { onNavigateTo(NexRoute.AppearanceSettings) },
                onOpenLanguage = { onNavigateTo(NexRoute.LanguageSettings) },
                onToggleNotifications = viewModel::setNotificationsEnabled,
                onOpenDataControls = { onNavigateTo(NexRoute.DataControls) },
                onOpenHelpSupport = { onNavigateTo(NexRoute.HelpSupport) },
                onOpenAbout = { onNavigateTo(NexRoute.About) },
                onOpenProvidersSettings = { onNavigateTo(NexRoute.ProvidersSettings) }
            )
        }

        NexRoute.GeneralSettings -> {
            GeneralSettingsScreen(
                preferences = preferences,
                onBack = { onSetRoute(NexRoute.Settings) },
                onSetAiResponseMode = viewModel::setAiResponseMode,
                onOpenModelSelector = onOpenDefaultModelSelector,
                onSetCustomInstructions = viewModel::setCustomInstructions,
                onToggleMemoryEnabled = { enabled ->
                    viewModel.setPrivacySettings(
                        saveHistory = preferences.saveConversationHistory,
                        memoryEnabled = enabled,
                        notifications = preferences.notificationsEnabled
                    )
                },
                onAddMemoryFact = viewModel::addManualMemory,
                onRemoveMemoryFact = viewModel::removeMemoryItem,
                onClearMemories = viewModel::clearAllMemories,
                onToggleWebSearch = { enabled ->
                    if (enabled != preferences.webSearchEnabled) {
                        viewModel.toggleWebSearch()
                    }
                },
                onToggleCodeFileTools = viewModel::setCodeFileToolsEnabled,
                onToggleStreamResponses = { stream ->
                    viewModel.setChatParams(
                        temperature = preferences.temperature,
                        maxTokens = preferences.maxTokens,
                        stream = stream
                    )
                },
                onSetVoiceStyle = viewModel::setVoiceStyle,
                onToggleHapticFeedback = viewModel::setHapticFeedbackEnabled,
                onToggleAutoScroll = viewModel::setAutoScrollChat,
                onOpenProvidersSettings = { onNavigateTo(NexRoute.ProvidersSettings) }
            )
        }

        NexRoute.AppearanceSettings -> {
            AppearanceSettingsScreen(
                preferences = preferences,
                onBack = { onSetRoute(NexRoute.Settings) },
                onSetThemeMode = viewModel::setThemeMode,
                onSetAccentColor = viewModel::setAccentColorId,
                onSetFontSize = viewModel::setFontSizeScale,
                onSetChatDensity = viewModel::setChatDensity,
                onSetFontStyle = viewModel::setFontStyle,
                onSetBubbleStyle = viewModel::setBubbleStyle,
                onSetShowChatAvatars = viewModel::setShowChatAvatars,
                onSetBackgroundWaves = viewModel::setBackgroundWaves,
                onSetHighContrast = viewModel::setHighContrast,
                onSetReduceMotion = viewModel::setReduceMotion
            )
        }

        NexRoute.LanguageSettings -> {
            LanguageSettingsScreen(
                preferences = preferences,
                onBack = { onSetRoute(NexRoute.Settings) },
                onToggleAutoDetect = viewModel::setAutoDetectLanguage,
                onSetResponseLanguageMode = viewModel::setResponseLanguageMode,
                onSelectAppLanguage = viewModel::setLanguage
            )
        }

        NexRoute.DataControls -> {
            DataControlsScreen(
                preferences = preferences,
                conversations = conversations,
                initialCacheSizeLabel = viewModel.computeCacheSizeLabel(),
                onBack = { onSetRoute(NexRoute.Settings) },
                onToggleSaveHistory = { saveHistory ->
                    viewModel.setPrivacySettings(
                        saveHistory = saveHistory,
                        memoryEnabled = preferences.memoryEnabled,
                        notifications = preferences.notificationsEnabled
                    )
                },
                onToggleImproveModel = viewModel::setImproveModelEnabled,
                onSetAutoDeleteDays = viewModel::setAutoDeleteDays,
                onBuildSharedTranscript = viewModel::buildSharedTranscriptText,
                onExportJson = viewModel::exportJsonBackup,
                onClearCache = viewModel::clearAppCache,
                onClearAllChats = viewModel::clearAllConversations,
                onDeleteAccount = onDeleteAccount
            )
        }

        NexRoute.HelpSupport -> {
            val activeCount = configuredKeysMap.count { it.value }
            HelpSupportScreen(
                configuredProvidersCount = activeCount,
                onBack = { onSetRoute(NexRoute.Settings) }
            )
        }

        NexRoute.About -> {
            AboutScreen(onBack = { onSetRoute(NexRoute.Settings) })
        }

        NexRoute.Account -> {
            ProfileSettingsScreen(
                preferences = preferences,
                currentUser = currentUser,
                isAuthLoading = isAuthLoading,
                authError = authError,
                onClose = { onSetRoute(NexRoute.Chat) },
                onUpdateProfile = { name, email -> viewModel.updateProfile(name, email) },
                onGoogleSignInClick = { onGoogleSignIn(false) },
                onSignOutClick = onSignOut,
                onOpenAuthScreen = { onNavigateTo(NexRoute.Onboarding) },
                onOpenProvidersSettings = { onNavigateTo(NexRoute.ProvidersSettings) },
                onOpenDataControls = { onNavigateTo(NexRoute.DataControls) }
            )
        }
    }
}
