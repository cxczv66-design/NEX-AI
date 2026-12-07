package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.AiToolType
import com.example.ai.configureAppCheck
import com.example.auth.GoogleAuthManager
import com.example.ui.NexAiViewModel
import com.example.ui.components.FloatingBottomNav
import com.example.ui.components.MainTab
import com.example.ui.components.ProviderModelSelectorSheet
import com.example.ui.localization.ArabicStrings
import com.example.ui.localization.EnglishStrings
import com.example.ui.localization.LocalAppStrings
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ModelArenaScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.ProvidersSettingsScreen
import com.example.ui.screens.ToolWorkspaceScreen
import com.example.ui.screens.ToolsHubScreen
import com.example.ui.theme.NexAiTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private sealed interface NexRoute {
    data object Onboarding : NexRoute
    data object Dashboard : NexRoute
    data object Chat : NexRoute
    data object Tools : NexRoute
    data object Profile : NexRoute
    data class ToolWorkspace(val tool: AiToolType) : NexRoute
    data object ModelArena : NexRoute
    data object ProvidersSettings : NexRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory Step 1: Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val viewModel: NexAiViewModel = viewModel()
            NexAiRoot(viewModel = viewModel)
        }
    }
}

@Composable
private fun NexAiRoot(viewModel: NexAiViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember {
        mutableStateOf(runCatching { Firebase.auth.currentUser }.getOrNull())
    }
    var isAuthLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val auth = runCatching { Firebase.auth }.getOrNull()
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
            if (firebaseAuth.currentUser != null) {
                viewModel.syncAuthenticatedUser(firebaseAuth.currentUser)
            } else {
                viewModel.stopCloudSync()
            }
        }
        auth?.addAuthStateListener(listener)
        onDispose { auth?.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        GoogleAuthManager.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = { user ->
                currentUser = user
                viewModel.syncAuthenticatedUser(user)
            },
            onUnauthenticated = {}
        )
    }

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val activeConvId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val messages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val streamingText by viewModel.streamingMessage.collectAsStateWithLifecycle()
    val isSending by viewModel.isSending.collectAsStateWithLifecycle()
    val activeProvider by viewModel.activeProvider.collectAsStateWithLifecycle()
    val activeModelId by viewModel.activeModelId.collectAsStateWithLifecycle()
    val pendingAttachments by viewModel.pendingAttachments.collectAsStateWithLifecycle()
    val providerConfigs by viewModel.providerConfigs.collectAsStateWithLifecycle()
    val configuredKeysMap by viewModel.configuredKeysMap.collectAsStateWithLifecycle()
    val testingProvider by viewModel.testingProvider.collectAsStateWithLifecycle()
    val speakingMessageId by viewModel.speakingMessageId.collectAsStateWithLifecycle()
    val arenaSlots by viewModel.arenaSlots.collectAsStateWithLifecycle()
    val toolState by viewModel.toolState.collectAsStateWithLifecycle()
    val savedResponses by viewModel.savedResponses.collectAsStateWithLifecycle()

    val isArabic = preferences.languageCode == "ar"
    val appStrings = if (isArabic) ArabicStrings else EnglishStrings
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    var currentRoute by remember(preferences.hasCompletedOnboarding) {
        mutableStateOf<NexRoute>(
            if (preferences.hasCompletedOnboarding) NexRoute.Dashboard else NexRoute.Onboarding
        )
    }
    var previousRoute by remember { mutableStateOf<NexRoute>(NexRoute.Dashboard) }
    var composerText by remember { mutableStateOf("") }
    var showModelSheet by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }
    var voiceDictationForTool by remember { mutableStateOf("") }

    fun triggerGoogleSignIn(advanceToDashboard: Boolean) {
        isAuthLoading = true
        authError = null
        GoogleAuthManager.onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = { user ->
                isAuthLoading = false
                currentUser = user
                viewModel.syncAuthenticatedUser(user)
                if (advanceToDashboard) {
                    viewModel.completeOnboarding()
                    currentRoute = NexRoute.Dashboard
                }
            },
            onAuthError = { msg ->
                isAuthLoading = false
                authError = msg
            },
            onAuthCancelled = {
                isAuthLoading = false
            }
        )
    }

    fun triggerSignOut() {
        GoogleAuthManager.signOut(
            credentialManager = credentialManager,
            scope = scope,
            onBeforeAuthSignOut = {
                viewModel.stopCloudSync()
            },
            onSignOutComplete = {
                currentUser = null
                currentRoute = NexRoute.Onboarding
            }
        )
    }

    // Android Zero-Permission Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.attachImageUri(uri)
        }
    }

    // SAF Document / PDF Picker
    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.attachDocumentUri(uri)
        }
    }

    // On-device SpeechRecognizer for real Voice Input
    val speechRecognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
    }
    DisposableEffect(speechRecognizer) {
        onDispose { speechRecognizer?.destroy() }
    }

    fun startSpeechDictation() {
        val recognizer = speechRecognizer ?: return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isArabic) "ar-SA" else "en-US")
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) { isListening = false }
            override fun onResults(results: Bundle?) {
                isListening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!spoken.isNullOrBlank()) {
                    if (currentRoute is NexRoute.ToolWorkspace) {
                        voiceDictationForTool = spoken
                    } else {
                        composerText = if (composerText.isBlank()) spoken else "$composerText $spoken"
                    }
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        recognizer.startListening(intent)
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startSpeechDictation()
    }

    fun handleVoiceClick() {
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            if (isListening) {
                speechRecognizer?.stopListening()
                isListening = false
            } else {
                startSpeechDictation()
            }
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun navigateTo(route: NexRoute) {
        if (currentRoute != route) {
            previousRoute = currentRoute
            currentRoute = route
        }
    }

    // Back handling for secondary screens
    BackHandler(enabled = currentRoute != NexRoute.Onboarding && currentRoute != NexRoute.Dashboard) {
        currentRoute = when (currentRoute) {
            is NexRoute.ToolWorkspace -> NexRoute.Tools
            NexRoute.ModelArena, NexRoute.ProvidersSettings -> previousRoute
            NexRoute.Chat, NexRoute.Tools, NexRoute.Profile -> NexRoute.Dashboard
            else -> NexRoute.Dashboard
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppStrings provides appStrings
    ) {
        NexAiTheme(darkTheme = preferences.isDarkTheme) {
            key(currentUser?.uid ?: "guest") {
                Box(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = currentRoute,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
                        },
                        label = "route_transition"
                    ) { route ->
                        when (route) {
                            NexRoute.Onboarding -> {
                                OnboardingScreen(
                                    currentUser = currentUser,
                                    isAuthLoading = isAuthLoading,
                                    authError = authError,
                                    onGoogleSignInClick = { triggerGoogleSignIn(advanceToDashboard = true) },
                                    onContinue = {
                                        viewModel.completeOnboarding()
                                        currentRoute = NexRoute.Dashboard
                                    }
                                )
                            }

                            NexRoute.Dashboard -> {
                                DashboardScreen(
                                    preferences = preferences,
                                    currentUser = currentUser,
                                    activeProvider = activeProvider,
                                    activeModelId = activeModelId,
                                    composerText = composerText,
                                    pendingAttachments = pendingAttachments,
                                    isListening = isListening,
                                    onComposerTextChange = { composerText = it },
                                    onSendComposer = {
                                        val textToSend = composerText
                                        composerText = ""
                                        viewModel.startNewConversation()
                                        navigateTo(NexRoute.Chat)
                                        viewModel.sendChatMessage(textToSend)
                                    },
                                    onAttachFileClick = { docPickerLauncher.launch(arrayOf("application/pdf", "text/plain", "*/*")) },
                                    onAttachImageClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onRemoveAttachment = viewModel::removePendingAttachment,
                                    onVoiceClick = ::handleVoiceClick,
                                    onOpenModelSelector = { showModelSheet = true },
                                    onOpenSpaceDesigner = {
                                        viewModel.openTool(AiToolType.SPACE_DESIGNER)
                                        navigateTo(NexRoute.ToolWorkspace(AiToolType.SPACE_DESIGNER))
                                    },
                                    onOpenTool = { tool ->
                                        viewModel.openTool(tool)
                                        navigateTo(NexRoute.ToolWorkspace(tool))
                                    },
                                    onOpenAllTools = { navigateTo(NexRoute.Tools) },
                                    onOpenProvidersSettings = { navigateTo(NexRoute.ProvidersSettings) },
                                    onOpenModelArena = { navigateTo(NexRoute.ModelArena) },
                                    onOpenProfile = { navigateTo(NexRoute.Profile) }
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
                                    onBack = { navigateTo(NexRoute.Dashboard) },
                                    onComposerTextChange = { composerText = it },
                                    onSend = {
                                        val textToSend = composerText
                                        composerText = ""
                                        viewModel.sendChatMessage(textToSend)
                                    },
                                    onNewChat = { viewModel.startNewConversation() },
                                    onSelectConversation = viewModel::openConversation,
                                    onRenameConversation = viewModel::renameConversation,
                                    onDeleteConversation = viewModel::deleteConversation,
                                    onAttachFileClick = { docPickerLauncher.launch(arrayOf("application/pdf", "text/plain", "*/*")) },
                                    onAttachImageClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onRemoveAttachment = viewModel::removePendingAttachment,
                                    onVoiceClick = ::handleVoiceClick,
                                    onOpenModelSelector = { showModelSheet = true },
                                    onOpenProvidersSettings = { navigateTo(NexRoute.ProvidersSettings) },
                                    onOpenModelArena = { navigateTo(NexRoute.ModelArena) },
                                    onFeedback = viewModel::setMessageFeedback,
                                    onRegenerate = viewModel::regenerateResponse,
                                    onQuickReply = { text -> viewModel.sendChatMessage(text) },
                                    onSpeakToggle = viewModel::toggleSpeakMessage,
                                    onBookmark = { msg ->
                                        viewModel.bookmarkResponse(
                                            title = msg.content.take(40),
                                            content = msg.content,
                                            providerId = msg.providerId,
                                            modelId = msg.modelId,
                                            category = "Chat"
                                        )
                                    }
                                )
                            }

                            NexRoute.Tools -> {
                                ToolsHubScreen(
                                    favoriteToolIds = preferences.favoriteAssistants,
                                    onToggleFavorite = viewModel::toggleFavoriteAssistant,
                                    onOpenTool = { tool ->
                                        viewModel.openTool(tool)
                                        navigateTo(NexRoute.ToolWorkspace(tool))
                                    },
                                    onOpenModelArena = { navigateTo(NexRoute.ModelArena) },
                                    onOpenProviders = { navigateTo(NexRoute.ProvidersSettings) }
                                )
                            }

                            NexRoute.Profile -> {
                                ProfileSettingsScreen(
                                    preferences = preferences,
                                    currentUser = currentUser,
                                    isAuthLoading = isAuthLoading,
                                    authError = authError,
                                    savedResponses = savedResponses,
                                    onUpdateProfile = { name, email -> viewModel.updateProfile(name, email) },
                                    onGoogleSignInClick = { triggerGoogleSignIn(advanceToDashboard = false) },
                                    onSignOutClick = ::triggerSignOut,
                                    onSetLanguage = viewModel::setLanguage,
                                    onSetDarkTheme = viewModel::setDarkTheme,
                                    onSetChatParams = viewModel::setChatParams,
                                    onSetPrivacy = viewModel::setPrivacySettings,
                                    onOpenProvidersSettings = { navigateTo(NexRoute.ProvidersSettings) },
                                    onDeleteBookmark = viewModel::deleteBookmark,
                                    onExportJson = viewModel::exportJsonBackup,
                                    onClearHistory = viewModel::clearAllConversations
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
                                    onBack = { navigateTo(NexRoute.Tools) },
                                    onOpenModelSelector = { showModelSheet = true },
                                    onAttachImageClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onAttachFileClick = { docPickerLauncher.launch(arrayOf("application/pdf", "text/plain", "*/*")) },
                                    onRemoveAttachment = viewModel::removePendingAttachment,
                                    onVoiceClick = ::handleVoiceClick,
                                    onRunPrompt = { promptText, genVisual ->
                                        voiceDictationForTool = ""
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
                                    onBack = { navigateTo(NexRoute.Tools) },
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
                                        currentRoute = if (previousRoute == NexRoute.ProvidersSettings) NexRoute.Profile else previousRoute
                                    }
                                )
                            }
                        }
                    }

                    // Floating Bottom Navigation visible on top-level tabs (Explore, Tools, Profile)
                    val showBottomNav = currentRoute == NexRoute.Dashboard ||
                        currentRoute == NexRoute.Tools ||
                        currentRoute == NexRoute.Profile

                    if (showBottomNav) {
                        val activeTab = when (currentRoute) {
                            NexRoute.Dashboard -> MainTab.EXPLORE
                            NexRoute.Tools -> MainTab.TOOLS
                            NexRoute.Profile -> MainTab.PROFILE
                            else -> MainTab.EXPLORE
                        }
                        FloatingBottomNav(
                            selectedTab = activeTab,
                            onSelectTab = { tab ->
                                when (tab) {
                                    MainTab.EXPLORE -> navigateTo(NexRoute.Dashboard)
                                    MainTab.CHAT -> navigateTo(NexRoute.Chat)
                                    MainTab.TOOLS -> navigateTo(NexRoute.Tools)
                                    MainTab.PROFILE -> navigateTo(NexRoute.Profile)
                                }
                            },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }

                    if (showModelSheet) {
                        ProviderModelSelectorSheet(
                            activeProvider = activeProvider,
                            activeModelId = activeModelId,
                            providerConfigs = providerConfigs.associateBy { it.providerId },
                            configuredKeysMap = configuredKeysMap,
                            parseModels = viewModel::parseModels,
                            onSelectModel = { provider, modelId ->
                                viewModel.selectActiveModel(provider, modelId, saveAsDefault = false)
                            },
                            onOpenProvidersSettings = { navigateTo(NexRoute.ProvidersSettings) },
                            onDismiss = { showModelSheet = false }
                        )
                    }
                }
            }
        }
    }
}
