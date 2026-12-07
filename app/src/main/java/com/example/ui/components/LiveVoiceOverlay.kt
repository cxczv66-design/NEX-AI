package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionOff
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiProviderId
import com.example.ai.AiProviderRegistry
import com.example.ai.LiveVoicePhase
import com.example.ai.LiveVoiceSettings
import com.example.ai.LiveVoiceUiState
import com.example.ai.VoicePersona
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.NexEmberOrange
import com.example.ui.theme.NexError
import com.example.ui.theme.NexPurpleGlow
import com.example.ui.theme.NexWarmGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveVoiceOverlay(
    state: LiveVoiceUiState,
    activeProvider: AiProviderId,
    activeModelId: String,
    languageCode: String,
    isWebSearch: Boolean,
    onOrbClick: () -> Unit,
    onToggleMute: () -> Unit,
    onTogglePauseOrSpeak: () -> Unit,
    onOpenModelSelector: () -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleWebSearch: () -> Unit,
    onUpdateSettings: (LiveVoiceSettings) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var showVoiceSettings by remember { mutableStateOf(false) }

    val primaryAccent by animateColorAsState(
        targetValue = when (state.phase) {
            LiveVoicePhase.LISTENING -> NexWarmGold
            LiveVoicePhase.THINKING -> NexPurpleGlow
            LiveVoicePhase.SPEAKING -> Color(0xFF38BDF8)
            LiveVoicePhase.ERROR -> NexError
            else -> Color(0xFF9E948C)
        },
        animationSpec = tween(420),
        label = "live_accent"
    )

    val secondaryAccent by animateColorAsState(
        targetValue = when (state.phase) {
            LiveVoicePhase.LISTENING -> NexEmberOrange
            LiveVoicePhase.THINKING -> NexWarmGold
            LiveVoicePhase.SPEAKING -> NexWarmGold
            LiveVoicePhase.ERROR -> Color(0xFFEF4444)
            else -> Color(0xFF4F4843)
        },
        animationSpec = tween(420),
        label = "live_secondary"
    )

    val phaseLabel = when (state.phase) {
        LiveVoicePhase.CONNECTING -> strings.thinkingLabel
        LiveVoicePhase.LISTENING -> strings.liveListeningStatus
        LiveVoicePhase.THINKING -> if (state.isSearchingWeb) strings.searchingWebLabel else strings.liveThinkingStatus
        LiveVoicePhase.SPEAKING -> strings.liveSpeakingStatus
        LiveVoicePhase.PAUSED -> strings.livePausedStatus
        LiveVoicePhase.ERROR -> state.statusNotice ?: strings.livePausedStatus
    }

    val hintLabel = when {
        !state.statusNotice.isNullOrBlank() && state.phase != LiveVoicePhase.ERROR -> state.statusNotice
        state.phase == LiveVoicePhase.SPEAKING || state.phase == LiveVoicePhase.THINKING -> strings.liveTapToInterrupt
        state.phase == LiveVoicePhase.PAUSED || state.phase == LiveVoicePhase.ERROR -> strings.liveTapToSpeak
        state.isSearchingWeb -> strings.searchingWebLabel
        else -> ""
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        primaryAccent.copy(alpha = 0.22f),
                        Color(0xFF140E0B),
                        Color(0xFF070607)
                    ),
                    radius = 1250f
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("live_voice_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Studio Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Model switcher chip
                Surface(
                    onClick = onOpenModelSelector,
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0x30FFFFFF),
                    border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.testTag("live_voice_model_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ProviderLogoBadge(
                            provider = activeProvider,
                            size = 20.dp,
                            isActive = true,
                            animated = state.phase == LiveVoicePhase.THINKING || state.phase == LiveVoicePhase.SPEAKING
                        )
                        Text(
                            text = AiProviderRegistry.displayNameForModel(activeProvider, activeModelId),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 135.dp)
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Switch model",
                            tint = Color(0xFFB8B4B0),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Studio Quick Toggles: Web Search, Language, Captions, Voice Settings
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onToggleWebSearch,
                        shape = CircleShape,
                        color = if (isWebSearch) Color(0x3338BDF8) else Color(0x24FFFFFF),
                        border = BorderStroke(1.dp, if (isWebSearch) Color(0xFF38BDF8) else Color(0x33FFFFFF)),
                        modifier = Modifier.size(40.dp).testTag("live_voice_web_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = strings.webSearchLabel,
                                tint = if (isWebSearch) Color(0xFF38BDF8) else Color(0xFFC8C2BC),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onToggleLanguage,
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0x24FFFFFF),
                        border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                        modifier = Modifier.height(40.dp).testTag("live_voice_lang_btn")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (languageCode == "ar") "AR" else "EN",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = NexWarmGold
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            onUpdateSettings(state.settings.copy(showCaptions = !state.settings.showCaptions))
                        },
                        shape = CircleShape,
                        color = if (state.settings.showCaptions) NexWarmGold.copy(alpha = 0.20f) else Color(0x24FFFFFF),
                        border = BorderStroke(1.dp, if (state.settings.showCaptions) NexWarmGold.copy(alpha = 0.6f) else Color(0x33FFFFFF)),
                        modifier = Modifier.size(40.dp).testTag("live_voice_captions_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (state.settings.showCaptions) Icons.Rounded.ClosedCaption else Icons.Rounded.ClosedCaptionOff,
                                contentDescription = strings.liveCaptionsLabel,
                                tint = if (state.settings.showCaptions) NexWarmGold else Color(0xFFC8C2BC),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = { showVoiceSettings = true },
                        shape = CircleShape,
                        color = Color(0x24FFFFFF),
                        border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                        modifier = Modifier.size(40.dp).testTag("live_voice_settings_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = strings.liveVoiceSettingsTitle,
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            // Centerpiece: Reactive 3D-inspired Voice Orb + Phase Status + Live Captions
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                LiveVoiceOrb(
                    phase = state.phase,
                    micAmplitude = state.micAmplitude,
                    primaryColor = primaryAccent,
                    secondaryColor = secondaryAccent,
                    onClick = onOrbClick,
                    modifier = Modifier.testTag("live_voice_orb")
                )

                Spacer(Modifier.height(18.dp))

                Text(
                    text = phaseLabel,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = primaryAccent,
                    textAlign = TextAlign.Center
                )

                if (hintLabel.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = hintLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFA8A099),
                        textAlign = TextAlign.Center
                    )
                }

                AnimatedVisibility(
                    visible = state.settings.showCaptions && (state.liveTranscript.isNotBlank() || state.aiCaptionText.isNotBlank()),
                    enter = fadeIn(tween(200)),
                    exit = fadeOut(tween(200))
                ) {
                    val captionScroll = rememberScrollState()
                    LaunchedEffect(state.aiCaptionText, state.liveTranscript) {
                        captionScroll.animateScrollTo(captionScroll.maxValue)
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0x55120D0A),
                        border = BorderStroke(1.dp, Color(0x2EFFFFFF)),
                        modifier = Modifier
                            .padding(top = 18.dp)
                            .widthIn(max = 520.dp)
                            .fillMaxWidth()
                            .heightIn(min = 64.dp, max = 180.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(captionScroll)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (state.liveTranscript.isNotBlank()) {
                                Text(
                                    text = state.liveTranscript,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = NexWarmGold.copy(alpha = 0.92f)
                                )
                            }
                            if (state.aiCaptionText.isNotBlank()) {
                                Text(
                                    text = state.aiCaptionText,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                    color = Color(0xFFF5F1ED)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Call Dock
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = Color(0x661C1511),
                border = BorderStroke(1.dp, Color(0x2EFFFFFF)),
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mute / Unmute Mic
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            onClick = onToggleMute,
                            shape = CircleShape,
                            color = if (state.isMuted) NexError.copy(alpha = 0.25f) else Color(0x2EFFFFFF),
                            border = BorderStroke(
                                1.dp,
                                if (state.isMuted) NexError.copy(alpha = 0.75f) else Color(0x40FFFFFF)
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(56.dp)
                                .testTag("live_voice_mute_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (state.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                    contentDescription = if (state.isMuted) strings.liveUnmuteLabel else strings.liveMuteLabel,
                                    tint = if (state.isMuted) Color(0xFFFF8A80) else Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Text(
                            text = if (state.isMuted) strings.liveUnmuteLabel else strings.liveMuteLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFBDB6AF)
                        )
                    }

                    // Primary Center Action (Pause / Interrupt / Speak)
                    val isBusyOrListening = state.phase == LiveVoicePhase.LISTENING ||
                        state.phase == LiveVoicePhase.SPEAKING ||
                        state.phase == LiveVoicePhase.THINKING
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            onClick = onTogglePauseOrSpeak,
                            shape = CircleShape,
                            color = primaryAccent.copy(alpha = 0.26f),
                            border = BorderStroke(1.5.dp, primaryAccent.copy(alpha = 0.85f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(64.dp)
                                .testTag("live_voice_primary_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = when {
                                        state.phase == LiveVoicePhase.SPEAKING -> Icons.Rounded.GraphicEq
                                        isBusyOrListening -> Icons.Rounded.Pause
                                        else -> Icons.Rounded.PlayArrow
                                    },
                                    contentDescription = phaseLabel,
                                    tint = primaryAccent,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Text(
                            text = when (state.phase) {
                                LiveVoicePhase.SPEAKING -> strings.stopGenerating
                                LiveVoicePhase.LISTENING -> strings.livePausedStatus
                                else -> strings.liveVoiceTitle
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE5DFDA)
                        )
                    }

                    // End Call Button
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            onClick = onClose,
                            shape = CircleShape,
                            color = Color(0xFFD93F2B),
                            border = BorderStroke(1.dp, Color(0x66FFFFFF)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(56.dp)
                                .testTag("live_voice_end_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CallEnd,
                                    contentDescription = strings.liveEndCallLabel,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Text(
                            text = strings.liveEndCallLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFB4AA)
                        )
                    }
                }
            }
        }
    }

    if (showVoiceSettings) {
        ModalBottomSheet(
            onDismissRequest = { showVoiceSettings = false },
            containerColor = Color(0xFF17120F),
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = strings.liveVoiceSettingsTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.liveVoicePersonaLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = NexWarmGold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VoicePersona.entries.forEach { persona ->
                            val selected = state.settings.personaId == persona.id
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onUpdateSettings(state.settings.copy(personaId = persona.id))
                                },
                                label = {
                                    Text(if (strings.isArabic) persona.titleAr else persona.titleEn)
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NexWarmGold.copy(alpha = 0.24f),
                                    selectedLabelColor = NexWarmGold,
                                    labelColor = Color(0xFFD5CFC9)
                                )
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.liveSpeechSpeedLabel, style = MaterialTheme.typography.labelLarge, color = NexWarmGold)
                        Text(
                            text = "${"%.2f".format(state.settings.speechRate)}x",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                    Slider(
                        value = state.settings.speechRate,
                        onValueChange = { rate ->
                            onUpdateSettings(state.settings.copy(speechRate = rate))
                        },
                        valueRange = 0.80f..1.40f,
                        colors = SliderDefaults.colors(
                            thumbColor = NexWarmGold,
                            activeTrackColor = NexWarmGold
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.liveAutoListenLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        modifier = Modifier.weight(1f).padding(end = 12.dp)
                    )
                    Switch(
                        checked = state.settings.autoListenLoop,
                        onCheckedChange = { enabled ->
                            onUpdateSettings(state.settings.copy(autoListenLoop = enabled))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveVoiceOrb(
    phase: LiveVoicePhase,
    micAmplitude: Float,
    primaryColor: Color,
    secondaryColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "orb_transition")
    val breath by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_breath"
    )
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_spin"
    )

    val smoothAmp by animateFloatAsState(
        targetValue = when (phase) {
            LiveVoicePhase.LISTENING -> micAmplitude.coerceIn(0f, 1f)
            LiveVoicePhase.SPEAKING -> 0.35f + breath * 0.55f
            LiveVoicePhase.THINKING -> 0.25f + breath * 0.25f
            else -> 0.05f
        },
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "smooth_amp"
    )

    val scale = 0.94f + (smoothAmp * 0.14f)

    Box(
        modifier = modifier
            .size(216.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.31f

            // Outer ambient halos
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.38f + smoothAmp * 0.22f),
                        secondaryColor.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.50f
                ),
                radius = size.minDimension * 0.50f,
                center = center
            )

            // Reactive pulsing rings
            val ringCount = 3
            for (i in 0 until ringCount) {
                val offsetFactor = ((breath + i * 0.33f) % 1f)
                val ringRadius = baseRadius + (size.minDimension * 0.15f) * offsetFactor + (smoothAmp * 16f)
                val alpha = (1f - offsetFactor) * (0.28f + smoothAmp * 0.30f)
                drawCircle(
                    color = primaryColor.copy(alpha = alpha.coerceIn(0f, 0.75f)),
                    radius = ringRadius,
                    center = center,
                    style = Stroke(width = 2.2f)
                )
            }

            // Orbital particles during THINKING / SPEAKING
            if (phase == LiveVoicePhase.THINKING || phase == LiveVoicePhase.SPEAKING) {
                val orbitRadius = baseRadius * 1.24f
                for (k in 0 until 6) {
                    val angleRad = ((rotation + k * 60f) * PI / 180.0)
                    val px = center.x + (cos(angleRad) * orbitRadius).toFloat()
                    val py = center.y + (sin(angleRad) * orbitRadius).toFloat()
                    drawCircle(
                        color = if (k % 2 == 0) primaryColor.copy(alpha = 0.85f) else secondaryColor.copy(alpha = 0.85f),
                        radius = 4.5f + smoothAmp * 3f,
                        center = Offset(px, py)
                    )
                }
            }

            // Core glowing sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.92f),
                        primaryColor.copy(alpha = 0.95f),
                        secondaryColor.copy(alpha = 0.88f),
                        Color(0xFF140D09)
                    ),
                    center = Offset(center.x - baseRadius * 0.25f, center.y - baseRadius * 0.25f),
                    radius = baseRadius * 1.35f
                ),
                radius = baseRadius,
                center = center
            )
        }
    }
}
