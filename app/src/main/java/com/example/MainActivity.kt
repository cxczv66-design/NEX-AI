package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.AiToolType
import com.example.ai.LiveVoicePhase
import com.example.ai.configureAppCheck
import com.example.auth.GoogleAuthManager
import com.example.ui.NexAiViewModel
import com.example.ui.components.FloatingBottomNav
import com.example.ui.components.LiveVoiceOverlay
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
import com.example.ui.theme.NexWarmGold
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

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
    val truncatedMessageIds by viewModel.truncatedMessageIds.collectAsStateWithLifecycle()
    val suggestedFollowUps by viewModel.suggestedFollowUps.collectAsStateWithLifecycle()
    val streamingReasoning by viewModel.streamingReasoning.collectAsStateWithLifecycle()
    val isSearchingWeb by viewModel.isSearchingWeb.collectAsStateWithLifecycle()
    val streamingCitations by viewModel.streamingCitations.collectAsStateWithLifecycle()
    val isTemporaryChat by viewModel.isTemporaryChat.collectAsStateWithLifecycle()
    val memorySavedNotice by viewModel.memorySavedNotice.collectAsStateWithLifecycle()
    val voiceStatusNotice by viewModel.voiceStatusNotice.collectAsStateWithLifecycle()
    val vaultRecoveryProviders by viewModel.vaultRecoveryProviders.collectAsStateWithLifecycle()
    val liveVoiceState by viewModel.liveVoiceState.collectAsStateWithLifecycle()
    val liveListenSignal by viewModel.liveListenSignal.collectAsStateWithLifecycle()

    val isArabic = preferences.languageCode == "ar"
    val appStrings = if (isArabic) ArabicStrings else EnglishStrings
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    LaunchedEffect(voiceStatusNotice) {
        if (!voiceStatusNotice.isNullOrBlank()) {
            delay(4000)
            viewModel.dismissStatusNotice()
        }
    }

    var currentRoute by remember(preferences.hasCompletedOnboarding) {
        mutableStateOf<NexRoute>(
            if (preferences.hasCompletedOnboarding) NexRoute.Dashboard else NexRoute.Onboarding
        )
    }
    var previousRoute by remember { mutableStateOf<NexRoute>(NexRoute.Dashboard) }
    var composerText by remember { mutableStateOf("") }
    var showModelSheet by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }
    var pendingLiveVoiceStart by remember { mutableStateOf(false) }
    var voiceDictationForTool by remember { mutableStateOf("") }
    var dictationBaseText by remember { mutableStateOf("") }

    val latestStrings by rememberUpdatedState(appStrings)
    val latestIsArabic by rememberUpdatedState(isArabic)
    val latestLiveState by rememberUpdatedState(liveVoiceState)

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

    // On-device SpeechRecognizer for real Voice Input with partial live transcripts & error feedback
    val speechRecognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
    }
    DisposableEffect(speechRecognizer) {
        onDispose {
            runCatching { speechRecognizer?.cancel() }
            runCatching { speechRecognizer?.destroy() }
        }
    }

    fun applySpokenText(spoken: String) {
        if (spoken.isBlank()) return
        val combined = if (dictationBaseText.isBlank()) spoken else "${dictationBaseText.trimEnd()} $spoken"
        if (currentRoute is NexRoute.ToolWorkspace) {
            voiceDictationForTool = combined
        } else {
            composerText = combined
        }
    }

    fun startSpeechDictation() {
        val recognizer = speechRecognizer
        if (recognizer == null || !SpeechRecognizer.isRecognitionAvailable(context)) {
            viewModel.notifyStatus(appStrings.voiceUnavailableNotice)
            return
        }
        dictationBaseText = if (currentRoute is NexRoute.ToolWorkspace) voiceDictationForTool else composerText
        val langTag = if (isArabic) "ar-SA" else "en-US"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) {
                isListening = false
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> appStrings.voiceNoSpeechNotice
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> appStrings.voicePermissionRequired
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> appStrings.voiceNetworkErrorNotice
                    SpeechRecognizer.ERROR_AUDIO,
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> appStrings.voiceAudioErrorNotice
                    SpeechRecognizer.ERROR_CLIENT -> null
                    else -> appStrings.voiceNoSpeechNotice
                }
                if (msg != null) {
                    viewModel.notifyStatus(msg)
                }
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (spoken.isNotBlank()) {
                    applySpokenText(spoken)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (partial.isNotBlank()) {
                    applySpokenText(partial)
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        try {
            recognizer.startListening(intent)
        } catch (_: Exception) {
            isListening = false
            viewModel.notifyStatus(appStrings.voiceUnavailableNotice)
        }
    }

    fun startLiveVoiceRecognition() {
        val recognizer = speechRecognizer
        if (recognizer == null || !SpeechRecognizer.isRecognitionAvailable(context)) {
            viewModel.onLiveRecognizerError(latestStrings.voiceUnavailableNotice, keepListening = false)
            return
        }
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!hasPerm) {
            viewModel.onLiveRecognizerError(latestStrings.voicePermissionRequired, keepListening = false)
            return
        }
        val langTag = if (latestIsArabic) "ar-SA" else "en-US"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                viewModel.updateLiveMicRms(0.5f)
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {
                val cur = latestLiveState
                if (cur.isActive && cur.phase == LiveVoicePhase.LISTENING && !cur.isMuted) {
                    viewModel.updateLiveMicRms(rmsdB)
                }
            }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                viewModel.updateLiveMicRms(-2f)
            }
            override fun onError(error: Int) {
                val cur = latestLiveState
                if (!cur.isActive || cur.phase != LiveVoicePhase.LISTENING || cur.isMuted) return
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> latestStrings.voiceNoSpeechNotice
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> latestStrings.voicePermissionRequired
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> latestStrings.voiceNetworkErrorNotice
                    SpeechRecognizer.ERROR_AUDIO,
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> latestStrings.voiceAudioErrorNotice
                    SpeechRecognizer.ERROR_CLIENT -> return
                    else -> latestStrings.voiceNoSpeechNotice
                }
                viewModel.onLiveRecognizerError(msg, keepListening = false)
            }
            override fun onResults(results: Bundle?) {
                val cur = latestLiveState
                if (!cur.isActive) return
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (spoken.isNotBlank()) {
                    viewModel.submitLiveVoiceTurn(spoken)
                } else {
                    viewModel.onLiveRecognizerError(latestStrings.voiceNoSpeechNotice, keepListening = false)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val cur = latestLiveState
                if (!cur.isActive || cur.phase != LiveVoicePhase.LISTENING || cur.isMuted) return
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (partial.isNotBlank()) {
                    viewModel.updateLivePartialTranscript(partial)
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        try {
            recognizer.startListening(intent)
        } catch (_: Exception) {
            viewModel.onLiveRecognizerError(latestStrings.voiceUnavailableNotice, keepListening = false)
        }
    }

    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    DisposableEffect(liveVoiceState.isActive, audioManager) {
        if (!liveVoiceState.isActive) {
            onDispose { }
        } else {
            val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                    viewModel.pauseLiveSession()
                }
            }
            val focusRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(focusListener)
                    .build()
            } else null

            @Suppress("DEPRECATION")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focusRequest != null) {
                audioManager?.requestAudioFocus(focusRequest)
            } else {
                audioManager?.requestAudioFocus(
                    focusListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }

            onDispose {
                runCatching { speechRecognizer?.cancel() }
                @Suppress("DEPRECATION")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focusRequest != null) {
                    audioManager?.abandonAudioFocusRequest(focusRequest)
                } else {
                    audioManager?.abandonAudioFocus(focusListener)
                }
            }
        }
    }

    LaunchedEffect(liveVoiceState.isActive, liveListenSignal) {
        if (liveVoiceState.isActive &&
            liveVoiceState.phase == LiveVoicePhase.LISTENING &&
            !liveVoiceState.isMuted
        ) {
            isListening = false
            startLiveVoiceRecognition()
        }
    }

    LaunchedEffect(liveVoiceState.isActive, liveVoiceState.phase, liveVoiceState.isMuted) {
        if (liveVoiceState.isActive &&
            (liveVoiceState.isMuted || liveVoiceState.phase != LiveVoicePhase.LISTENING)
        ) {
            runCatching { speechRecognizer?.cancel() }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val wasLiveStart = pendingLiveVoiceStart
        pendingLiveVoiceStart = false
        if (granted) {
            if (wasLiveStart) {
                viewModel.openLiveVoiceSession(startListeningImmediately = true)
            } else {
                startSpeechDictation()
            }
        } else {
            viewModel.notifyStatus(latestStrings.voicePermissionRequired)
        }
    }

    fun launchLiveVoiceWithPermission() {
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            viewModel.openLiveVoiceSession(startListeningImmediately = true)
        } else {
            pendingLiveVoiceStart = true
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun handleVoiceClick() {
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            if (isListening) {
                runCatching { speechRecognizer?.stopListening() }
                isListening = false
            } else {
                startSpeechDictation()
            }
        } else {
            pendingLiveVoiceStart = false
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun navigateTo(route: NexRoute) {
        if (currentRoute != route) {
            previousRoute = currentRoute
            currentRoute = route
        }
    }

    // Back handling for secondary screens & live voice
    BackHandler(enabled = liveVoiceState.isActive) {
        viewModel.closeLiveVoiceSession()
    }

    BackHandler(enabled = !liveVoiceState.isActive && currentRoute != NexRoute.Onboarding && currentRoute != NexRoute.Dashboard) {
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
                                    onOpenProfile = { navigateTo(NexRoute.Profile) },
                                    onToggleDeepThinking = viewModel::toggleDeepThinking,
                                    onToggleWebSearch = viewModel::toggleWebSearch,
                                    onOpenLiveVoice = ::launchLiveVoiceWithPermission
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
                                    onOpenLiveVoice = ::launchLiveVoiceWithPermission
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
                                    onOpenProviders = { navigateTo(NexRoute.ProvidersSettings) },
                                    onOpenLiveVoice = ::launchLiveVoiceWithPermission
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
                                    onClearHistory = viewModel::clearAllConversations,
                                    onSetCustomInstructions = viewModel::setCustomInstructions,
                                    onAddMemoryFact = viewModel::addManualMemory,
                                    onRemoveMemoryFact = viewModel::removeMemoryItem,
                                    onClearMemories = viewModel::clearAllMemories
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
                                    },
                                    vaultRecoveryProviders = vaultRecoveryProviders,
                                    onDismissVaultWarning = viewModel::dismissVaultRecoveryWarning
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

                    AnimatedVisibility(
                        visible = !voiceStatusNotice.isNullOrBlank(),
                        enter = fadeIn(tween(180)) + slideInVertically { -it / 2 },
                        exit = fadeOut(tween(180)) + slideOutVertically { -it / 2 },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 64.dp, start = 20.dp, end = 20.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xEC1B130E),
                            border = BorderStroke(1.dp, NexWarmGold.copy(alpha = 0.55f)),
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .widthIn(max = 520.dp)
                                .fillMaxWidth()
                                .testTag("global_status_notice_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = NexWarmGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = voiceStatusNotice.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = viewModel::dismissStatusNotice,
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = appStrings.cancelAction,
                                        tint = Color(0xFFB8B4B0),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = liveVoiceState.isActive,
                        enter = fadeIn(tween(240)),
                        exit = fadeOut(tween(220))
                    ) {
                        LiveVoiceOverlay(
                            state = liveVoiceState,
                            activeProvider = activeProvider,
                            activeModelId = activeModelId,
                            languageCode = preferences.languageCode,
                            isWebSearch = preferences.webSearchEnabled,
                            onOrbClick = {
                                when (liveVoiceState.phase) {
                                    LiveVoicePhase.LISTENING -> {
                                        if (liveVoiceState.liveTranscript.isNotBlank()) {
                                            runCatching { speechRecognizer?.stopListening() }
                                        } else {
                                            viewModel.pauseLiveSession()
                                        }
                                    }
                                    LiveVoicePhase.SPEAKING, LiveVoicePhase.THINKING -> {
                                        viewModel.interruptLiveTurn()
                                    }
                                    LiveVoicePhase.PAUSED, LiveVoicePhase.ERROR, LiveVoicePhase.CONNECTING -> {
                                        viewModel.resumeLiveListening()
                                    }
                                }
                            },
                            onToggleMute = viewModel::toggleLiveMute,
                            onTogglePauseOrSpeak = {
                                when (liveVoiceState.phase) {
                                    LiveVoicePhase.SPEAKING, LiveVoicePhase.THINKING -> viewModel.interruptLiveTurn()
                                    LiveVoicePhase.LISTENING -> viewModel.pauseLiveSession()
                                    else -> viewModel.resumeLiveListening()
                                }
                            },
                            onOpenModelSelector = { showModelSheet = true },
                            onToggleLanguage = {
                                val nextLang = if (preferences.languageCode == "ar") "en" else "ar"
                                viewModel.setLanguage(nextLang)
                            },
                            onToggleWebSearch = viewModel::toggleWebSearch,
                            onUpdateSettings = viewModel::updateLiveVoiceSettings,
                            onClose = viewModel::closeLiveVoiceSession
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
