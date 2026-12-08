package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.Uri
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
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.core.content.FileProvider
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.LiveVoicePhase
import com.example.ai.configureAppCheck
import com.example.auth.GoogleAuthManager
import com.example.ui.ClonRouteContent
import com.example.ui.NexAiViewModel
import com.example.ui.NexRoute
import com.example.ui.components.ClonNavigationDrawer
import com.example.ui.components.LiveVoiceOverlay
import com.example.ui.components.ProviderModelSelectorSheet
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.stringsForLanguage
import com.example.ui.theme.LocalNexColors
import com.example.ui.theme.NexAiTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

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

    val isArabic = preferences.languageCode.equals("ar", ignoreCase = true)
    val appStrings = stringsForLanguage(preferences.languageCode)
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    LaunchedEffect(voiceStatusNotice) {
        if (!voiceStatusNotice.isNullOrBlank()) {
            delay(4000)
            viewModel.dismissStatusNotice()
        }
    }

    var currentRoute by remember { mutableStateOf<NexRoute>(NexRoute.Splash) }
    var previousRoute by remember { mutableStateOf<NexRoute>(NexRoute.Chat) }
    var isDrawerOpen by remember { mutableStateOf(false) }

    var composerText by remember { mutableStateOf("") }
    var showModelSheet by remember { mutableStateOf(false) }
    var modelSheetSaveAsDefault by remember { mutableStateOf(false) }
    var isCreateImageMode by remember { mutableStateOf(false) }
    var isAnalyzeCodeMode by remember { mutableStateOf(false) }

    // Inline Voice Recording Bar & Dictation State
    var isListening by remember { mutableStateOf(false) }
    var isVoicePaused by remember { mutableStateOf(false) }
    var voiceElapsedSeconds by remember { mutableIntStateOf(0) }
    var voiceAmplitudeHistory by remember { mutableStateOf<List<Float>>(emptyList()) }
    var pendingVoiceSubmit by remember { mutableStateOf(false) }
    var pendingLiveVoiceStart by remember { mutableStateOf(false) }
    var voiceDictationForTool by remember { mutableStateOf("") }
    var dictationBaseText by remember { mutableStateOf("") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val latestStrings by rememberUpdatedState(appStrings)
    val latestIsArabic by rememberUpdatedState(isArabic)
    val latestLiveState by rememberUpdatedState(liveVoiceState)
    val latestComposerText by rememberUpdatedState(composerText)
    val latestPendingAttachments by rememberUpdatedState(pendingAttachments)

    LaunchedEffect(isListening, isVoicePaused) {
        if (!isListening) {
            voiceElapsedSeconds = 0
            voiceAmplitudeHistory = emptyList()
            isVoicePaused = false
        } else {
            while (isListening && !isVoicePaused) {
                delay(1000L)
                voiceElapsedSeconds += 1
            }
        }
    }

    fun sendChatPromptFromComposer() {
        val textToSend = latestComposerText
        if (textToSend.isBlank() && latestPendingAttachments.isEmpty()) return
        val useImageGen = isCreateImageMode
        val useAnalyzeCode = isAnalyzeCodeMode
        composerText = ""
        isCreateImageMode = false
        isAnalyzeCodeMode = false
        val sysOverride = if (useAnalyzeCode) {
            "You are Clon ai's expert software engineer. Analyze code, bugs, edge cases, performance, and fixes clearly."
        } else null
        viewModel.sendChatMessage(
            rawPrompt = textToSend,
            systemPromptOverride = sysOverride,
            forceImageGeneration = useImageGen
        )
    }

    fun navigateTo(route: NexRoute) {
        isDrawerOpen = false
        if (route == NexRoute.Onboarding) {
            authError = null
        }
        if (currentRoute != route) {
            if (currentRoute != NexRoute.Splash) {
                previousRoute = currentRoute
            }
            currentRoute = route
        }
    }

    fun triggerGoogleSignIn(advanceToChat: Boolean) {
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
                if (advanceToChat) {
                    viewModel.completeOnboarding()
                    currentRoute = NexRoute.Chat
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

    fun triggerEmailSignIn(email: String, password: String) {
        isAuthLoading = true
        authError = null
        GoogleAuthManager.signInWithEmail(
            email = email,
            password = password,
            scope = scope,
            onAuthSuccess = { user ->
                isAuthLoading = false
                currentUser = user
                viewModel.syncAuthenticatedUser(user)
                viewModel.completeOnboarding()
                currentRoute = NexRoute.Chat
            },
            onAuthError = { msg ->
                isAuthLoading = false
                authError = msg
            }
        )
    }

    fun triggerEmailSignUp(name: String, email: String, password: String) {
        isAuthLoading = true
        authError = null
        GoogleAuthManager.signUpWithEmail(
            displayName = name,
            email = email,
            password = password,
            scope = scope,
            onAuthSuccess = { user ->
                isAuthLoading = false
                currentUser = user
                viewModel.syncAuthenticatedUser(user)
                viewModel.completeOnboarding()
                currentRoute = NexRoute.Chat
            },
            onAuthError = { msg ->
                isAuthLoading = false
                authError = msg
            }
        )
    }

    fun triggerForgotPassword(email: String) {
        authError = null
        GoogleAuthManager.sendPasswordReset(
            email = email,
            scope = scope,
            onSuccess = {
                viewModel.notifyStatus(
                    if (latestIsArabic) "تم إرسال رابط إعادة تعيين كلمة المرور إلى بريدك الإلكتروني."
                    else "Password reset email sent."
                )
            },
            onError = { msg -> authError = msg }
        )
    }

    fun triggerSignOut() {
        isDrawerOpen = false
        GoogleAuthManager.signOut(
            credentialManager = credentialManager,
            scope = scope,
            onBeforeAuthSignOut = {
                viewModel.stopCloudSync()
            },
            onSignOutComplete = {
                currentUser = null
                authError = null
                currentRoute = NexRoute.Onboarding
            }
        )
    }

    fun triggerDeleteAccount() {
        isDrawerOpen = false
        GoogleAuthManager.deleteAccount(
            credentialManager = credentialManager,
            scope = scope,
            onBeforeDelete = {
                viewModel.stopCloudSync()
                viewModel.deleteAllLocalDataAndResetProfile()
            },
            onComplete = {
                currentUser = null
                authError = null
                currentRoute = NexRoute.Onboarding
            },
            onError = { msg -> viewModel.notifyStatus(msg) }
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

    // Camera capture via FileProvider
    val cameraCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            viewModel.attachImageUri(uri)
        }
    }

    fun launchCameraCapture() {
        runCatching {
            val dir = File(context.cacheDir, "camera_photos").apply { mkdirs() }
            val photoFile = File(dir, "clon_cam_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
            pendingCameraUri = uri
            cameraCaptureLauncher.launch(uri)
        }.onFailure {
            pendingCameraUri = null
            viewModel.notifyStatus(
                if (latestIsArabic) "تعذر فتح الكاميرا على هذا الجهاز."
                else "Unable to open camera on this device."
            )
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            viewModel.notifyStatus(
                if (latestIsArabic) "يرجى السماح بإذن الكاميرا لالتقاط صورة."
                else "Camera permission is required to take a photo."
            )
        }
    }

    fun handleCameraClick() {
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            launchCameraCapture()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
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

    // On-device SpeechRecognizer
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

    fun startSpeechDictation(resetTimer: Boolean = true) {
        val recognizer = speechRecognizer
        if (recognizer == null || !SpeechRecognizer.isRecognitionAvailable(context)) {
            viewModel.notifyStatus(latestStrings.voiceUnavailableNotice)
            return
        }
        dictationBaseText = if (currentRoute is NexRoute.ToolWorkspace) voiceDictationForTool else composerText
        if (resetTimer) {
            voiceElapsedSeconds = 0
            voiceAmplitudeHistory = emptyList()
        }
        isVoicePaused = false
        pendingVoiceSubmit = false
        isListening = true
        val langTag = if (latestIsArabic) "ar-SA" else "en-US"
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
            override fun onRmsChanged(rmsdB: Float) {
                if (isListening && !isVoicePaused) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.14f, 1f)
                    voiceAmplitudeHistory = (voiceAmplitudeHistory + normalized).takeLast(26)
                }
            }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                if (!isVoicePaused && !pendingVoiceSubmit) {
                    // Wait for onResults/onError cleanly
                }
            }
            override fun onError(error: Int) {
                if (isVoicePaused) return
                val submitAfter = pendingVoiceSubmit
                pendingVoiceSubmit = false
                isListening = false
                if (submitAfter && latestComposerText.isNotBlank()) {
                    sendChatPromptFromComposer()
                    return
                }
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> latestStrings.voiceNoSpeechNotice
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> latestStrings.voicePermissionRequired
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> latestStrings.voiceNetworkErrorNotice
                    SpeechRecognizer.ERROR_AUDIO,
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> latestStrings.voiceAudioErrorNotice
                    SpeechRecognizer.ERROR_CLIENT -> null
                    else -> latestStrings.voiceNoSpeechNotice
                }
                if (msg != null && !submitAfter) {
                    viewModel.notifyStatus(msg)
                }
            }
            override fun onResults(results: Bundle?) {
                if (isVoicePaused) return
                val submitAfter = pendingVoiceSubmit
                pendingVoiceSubmit = false
                isListening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (spoken.isNotBlank()) {
                    applySpokenText(spoken)
                }
                if (submitAfter && currentRoute !is NexRoute.ToolWorkspace) {
                    sendChatPromptFromComposer()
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
            viewModel.notifyStatus(latestStrings.voiceUnavailableNotice)
        }
    }

    fun cancelInlineVoice() {
        pendingVoiceSubmit = false
        isVoicePaused = false
        isListening = false
        runCatching { speechRecognizer?.cancel() }
        if (currentRoute is NexRoute.ToolWorkspace) {
            voiceDictationForTool = dictationBaseText
        } else {
            composerText = dictationBaseText
        }
    }

    fun togglePauseInlineVoice() {
        if (!isListening) return
        if (isVoicePaused) {
            startSpeechDictation(resetTimer = false)
        } else {
            isVoicePaused = true
            runCatching { speechRecognizer?.stopListening() }
        }
    }

    fun sendInlineVoice() {
        if (!isListening) return
        if (isVoicePaused) {
            isVoicePaused = false
            isListening = false
            sendChatPromptFromComposer()
        } else {
            pendingVoiceSubmit = true
            runCatching { speechRecognizer?.stopListening() }
            scope.launch {
                delay(900L)
                if (pendingVoiceSubmit) {
                    pendingVoiceSubmit = false
                    isListening = false
                    sendChatPromptFromComposer()
                }
            }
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
            override fun onReadyForSpeech(params: Bundle?) { viewModel.updateLiveMicRms(0.5f) }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {
                val cur = latestLiveState
                if (cur.isActive && cur.phase == LiveVoicePhase.LISTENING && !cur.isMuted) {
                    viewModel.updateLiveMicRms(rmsdB)
                }
            }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { viewModel.updateLiveMicRms(-2f) }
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
                startSpeechDictation(resetTimer = true)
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
                sendInlineVoice()
            } else {
                startSpeechDictation(resetTimer = true)
            }
        } else {
            pendingLiveVoiceStart = false
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Back handlers for Live Voice, Drawer, and secondary routes
    BackHandler(enabled = liveVoiceState.isActive) {
        viewModel.closeLiveVoiceSession()
    }

    BackHandler(enabled = !liveVoiceState.isActive && isDrawerOpen) {
        isDrawerOpen = false
    }

    BackHandler(
        enabled = !liveVoiceState.isActive &&
            !isDrawerOpen &&
            currentRoute != NexRoute.Splash &&
            currentRoute != NexRoute.Onboarding &&
            currentRoute != NexRoute.Chat
    ) {
        currentRoute = when (currentRoute) {
            is NexRoute.ToolWorkspace -> NexRoute.Tools
            NexRoute.ModelArena -> NexRoute.Tools
            NexRoute.ProvidersSettings -> {
                if (previousRoute == NexRoute.ProvidersSettings) NexRoute.Settings else previousRoute
            }
            NexRoute.GeneralSettings,
            NexRoute.AppearanceSettings,
            NexRoute.LanguageSettings,
            NexRoute.DataControls,
            NexRoute.HelpSupport,
            NexRoute.About -> NexRoute.Settings
            else -> NexRoute.Chat
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppStrings provides appStrings
    ) {
        NexAiTheme(
            darkTheme = preferences.isDarkTheme,
            themeMode = preferences.themeMode,
            accentColorId = preferences.accentColorId,
            fontSizeScale = preferences.fontSizeScale,
            chatDensity = preferences.chatDensity,
            fontStyle = preferences.fontStyle,
            bubbleStyle = preferences.bubbleStyle,
            showChatAvatars = preferences.showChatAvatars,
            backgroundWaves = preferences.backgroundWaves,
            highContrast = preferences.highContrast,
            reduceMotion = preferences.reduceMotion,
            hapticFeedbackEnabled = preferences.hapticFeedbackEnabled
        ) {
            val nexColors = LocalNexColors.current
            key(currentUser?.uid ?: "guest") {
                Box(modifier = Modifier.fillMaxSize()) {
                    val animDuration = if (preferences.reduceMotion) 0 else 210
                    AnimatedContent(
                        targetState = currentRoute,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(animDuration)) togetherWith fadeOut(animationSpec = tween(animDuration))
                        },
                        label = "clon_route_transition"
                    ) { route ->
                        ClonRouteContent(
                            route = route,
                            previousRoute = previousRoute,
                            viewModel = viewModel,
                            preferences = preferences,
                            currentUser = currentUser,
                            isAuthLoading = isAuthLoading,
                            authError = authError,
                            conversations = conversations,
                            activeConvId = activeConvId,
                            messages = messages,
                            streamingText = streamingText,
                            isSending = isSending,
                            activeProvider = activeProvider,
                            activeModelId = activeModelId,
                            pendingAttachments = pendingAttachments,
                            providerConfigs = providerConfigs,
                            configuredKeysMap = configuredKeysMap,
                            testingProvider = testingProvider,
                            speakingMessageId = speakingMessageId,
                            arenaSlots = arenaSlots,
                            toolState = toolState,
                            savedResponses = savedResponses,
                            truncatedMessageIds = truncatedMessageIds,
                            suggestedFollowUps = suggestedFollowUps,
                            streamingReasoning = streamingReasoning,
                            isSearchingWeb = isSearchingWeb,
                            streamingCitations = streamingCitations,
                            isTemporaryChat = isTemporaryChat,
                            memorySavedNotice = memorySavedNotice,
                            vaultRecoveryProviders = vaultRecoveryProviders,
                            composerText = composerText,
                            voiceDictationForTool = voiceDictationForTool,
                            isListening = isListening,
                            isVoicePaused = isVoicePaused,
                            voiceElapsedSeconds = voiceElapsedSeconds,
                            voiceAmplitudeHistory = voiceAmplitudeHistory,
                            isCreateImageMode = isCreateImageMode,
                            isAnalyzeCodeMode = isAnalyzeCodeMode,
                            onComposerTextChange = { composerText = it },
                            onClearVoiceDictationForTool = { voiceDictationForTool = "" },
                            onToggleCreateImageMode = { isCreateImageMode = !isCreateImageMode },
                            onToggleAnalyzeCodeMode = { isAnalyzeCodeMode = !isAnalyzeCodeMode },
                            onSendChat = ::sendChatPromptFromComposer,
                            onOpenDrawer = { isDrawerOpen = true },
                            onOpenModelSelector = {
                                modelSheetSaveAsDefault = false
                                showModelSheet = true
                            },
                            onOpenDefaultModelSelector = {
                                modelSheetSaveAsDefault = true
                                showModelSheet = true
                            },
                            onAttachImageClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onAttachFileClick = { docPickerLauncher.launch(arrayOf("application/pdf", "text/plain", "*/*")) },
                            onCameraClick = ::handleCameraClick,
                            onVoiceClick = ::handleVoiceClick,
                            onCancelVoice = ::cancelInlineVoice,
                            onTogglePauseVoice = ::togglePauseInlineVoice,
                            onSendVoice = ::sendInlineVoice,
                            onOpenLiveVoice = ::launchLiveVoiceWithPermission,
                            onNavigateTo = ::navigateTo,
                            onSetRoute = { target ->
                                isDrawerOpen = false
                                currentRoute = target
                            },
                            onSplashFinished = {
                                currentRoute = if (preferences.hasCompletedOnboarding || currentUser != null) {
                                    NexRoute.Chat
                                } else {
                                    NexRoute.Onboarding
                                }
                            },
                            onGoogleSignIn = ::triggerGoogleSignIn,
                            onEmailSignIn = ::triggerEmailSignIn,
                            onEmailSignUp = ::triggerEmailSignUp,
                            onForgotPassword = ::triggerForgotPassword,
                            onSignOut = ::triggerSignOut,
                            onDeleteAccount = ::triggerDeleteAccount
                        )
                    }

                    // Slide-over Left Navigation Drawer matching Reference Image 10
                    AnimatedVisibility(
                        visible = isDrawerOpen,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(180))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.34f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { isDrawerOpen = false }
                                )
                        )
                    }

                    AnimatedVisibility(
                        visible = isDrawerOpen,
                        enter = slideInHorizontally(tween(240)) { -it },
                        exit = slideOutHorizontally(tween(210)) { -it }
                    ) {
                        ClonNavigationDrawer(
                            conversations = conversations,
                            activeConversationId = activeConvId,
                            isTemporaryChat = isTemporaryChat,
                            currentUser = currentUser,
                            userPhotoUrl = preferences.userPhotoUrl,
                            onClose = { isDrawerOpen = false },
                            onOpenProjects = { navigateTo(NexRoute.Tools) },
                            onOpenLibrary = { navigateTo(NexRoute.Library) },
                            onOpenBookmarks = { navigateTo(NexRoute.Bookmarks) },
                            onToggleTemporaryChat = {
                                viewModel.toggleTemporaryChat()
                                isDrawerOpen = false
                                currentRoute = NexRoute.Chat
                            },
                            onSelectConversation = { id ->
                                viewModel.openConversation(id)
                                isDrawerOpen = false
                                currentRoute = NexRoute.Chat
                            },
                            onRenameConversation = viewModel::renameConversation,
                            onDeleteConversation = viewModel::deleteConversation,
                            onOpenAccount = { navigateTo(NexRoute.Account) },
                            onOpenSettings = { navigateTo(NexRoute.Settings) }
                        )
                    }

                    // Theme-aware Global Floating Status Notice Banner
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
                            color = nexColors.glassFill,
                            border = BorderStroke(1.dp, nexColors.accentPreset.primary.copy(alpha = 0.5f)),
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
                                    tint = nexColors.accentPreset.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = voiceStatusNotice.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = nexColors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = viewModel::dismissStatusNotice,
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = appStrings.cancelAction,
                                        tint = nexColors.textSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Hands-Free Live Voice Overlay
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
                                viewModel.selectActiveModel(provider, modelId, saveAsDefault = modelSheetSaveAsDefault)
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
