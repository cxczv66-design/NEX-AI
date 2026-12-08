package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiAttachment
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNexColors

@Composable
fun AskSmarterComposer(
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onPlusClick: () -> Unit = {},
    onCameraClick: () -> Unit = {},
    onAttachFileClick: () -> Unit,
    onAttachImageClick: () -> Unit,
    onToolsClick: () -> Unit = {},
    onVoiceClick: () -> Unit,
    onUpgradeClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    attachments: List<AiAttachment> = emptyList(),
    onRemoveAttachment: (String) -> Unit = {},
    isListening: Boolean = false,
    isVoicePaused: Boolean = false,
    voiceElapsedSeconds: Int = 0,
    voiceAmplitudeHistory: List<Float> = emptyList(),
    onCancelVoice: () -> Unit = {},
    onTogglePauseVoice: () -> Unit = {},
    onSendVoice: () -> Unit = {},
    isSending: Boolean = false,
    onStop: () -> Unit = {},
    isDeepThinking: Boolean = false,
    onToggleDeepThinking: (() -> Unit)? = null,
    isWebSearch: Boolean = false,
    onToggleWebSearch: (() -> Unit)? = null,
    isCreateImageMode: Boolean = false,
    onToggleCreateImageMode: (() -> Unit)? = null,
    isAnalyzeCodeMode: Boolean = false,
    onToggleAnalyzeCodeMode: (() -> Unit)? = null,
    onOpenLiveVoice: (() -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current
    var showPlusMenu by remember { mutableStateOf(false) }

    val sendReady = !isSending && (text.isNotBlank() || attachments.isNotEmpty())
    val accent = nexColors.accentPreset.primary

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Floating 2x3 + Action Popover matching Reference Image 4
        AnimatedVisibility(
            visible = showPlusMenu && !isListening,
            enter = fadeIn() + scaleIn(transformOrigin = TransformOrigin(0.15f, 1f)) + slideInVertically { it / 4 },
            exit = fadeOut() + scaleOut(transformOrigin = TransformOrigin(0.15f, 1f)) + slideOutVertically { it / 4 }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(0.90f)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = nexColors.glassFill,
                    border = BorderStroke(1.dp, nexColors.glassBorderSubtle),
                    shadowElevation = 10.dp,
                    modifier = Modifier.testTag("composer_plus_popover")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ComposerMenuOption(
                                icon = Icons.Outlined.CameraAlt,
                                label = strings.cameraMenuLabel,
                                active = false,
                                onClick = {
                                    showPlusMenu = false
                                    onCameraClick()
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "menu_camera_btn"
                            )
                            ComposerMenuOption(
                                icon = Icons.Outlined.Public,
                                label = strings.webSearchMenuLabel,
                                active = isWebSearch,
                                onClick = {
                                    showPlusMenu = false
                                    onToggleWebSearch?.invoke()
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "composer_web_search_btn"
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ComposerMenuOption(
                                icon = Icons.Outlined.Image,
                                label = strings.galleryMenuLabel,
                                active = false,
                                onClick = {
                                    showPlusMenu = false
                                    onAttachImageClick()
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "composer_attach_image_btn"
                            )
                            ComposerMenuOption(
                                icon = Icons.Outlined.AutoAwesome,
                                label = strings.createImageMenuLabel,
                                active = isCreateImageMode,
                                onClick = {
                                    showPlusMenu = false
                                    onToggleCreateImageMode?.invoke()
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "menu_create_image_btn"
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ComposerMenuOption(
                                icon = Icons.Outlined.Description,
                                label = strings.filesMenuLabel,
                                active = false,
                                onClick = {
                                    showPlusMenu = false
                                    onAttachFileClick()
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "composer_attach_file_btn"
                            )
                            ComposerMenuOption(
                                icon = Icons.Outlined.Code,
                                label = strings.analyzeCodeMenuLabel,
                                active = isAnalyzeCodeMode,
                                onClick = {
                                    showPlusMenu = false
                                    onToggleAnalyzeCodeMode?.invoke()
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "menu_analyze_code_btn"
                            )
                        }

                        if (onToggleDeepThinking != null || onOpenLiveVoice != null) {
                            HorizontalDivider(color = nexColors.glassBorderSubtle, thickness = 0.7.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (onToggleDeepThinking != null) {
                                    Surface(
                                        onClick = {
                                            showPlusMenu = false
                                            onToggleDeepThinking()
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isDeepThinking) accent.copy(alpha = 0.16f) else nexColors.peachCircle,
                                        border = if (isDeepThinking) BorderStroke(1.dp, accent) else null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("composer_deep_think_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Psychology,
                                                contentDescription = null,
                                                tint = if (isDeepThinking) accent else nexColors.textPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = strings.deepThinkLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isDeepThinking) accent else nexColors.textPrimary
                                            )
                                        }
                                    }
                                }
                                if (onOpenLiveVoice != null) {
                                    Surface(
                                        onClick = {
                                            showPlusMenu = false
                                            onOpenLiveVoice()
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = nexColors.peachCircle,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("menu_live_voice_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.GraphicEq,
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = strings.liveVoiceTitle,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = nexColors.textPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Active modes or attachment chips above the composer pill
        val hasModeChips = isWebSearch || isCreateImageMode || isAnalyzeCodeMode || isDeepThinking
        if (attachments.isNotEmpty() || hasModeChips) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isWebSearch && onToggleWebSearch != null) {
                    ActiveModeChip(
                        icon = Icons.Outlined.Public,
                        label = strings.webSearchMenuLabel,
                        onClear = onToggleWebSearch
                    )
                }
                if (isCreateImageMode && onToggleCreateImageMode != null) {
                    ActiveModeChip(
                        icon = Icons.Outlined.AutoAwesome,
                        label = strings.createImageMenuLabel,
                        onClear = onToggleCreateImageMode
                    )
                }
                if (isAnalyzeCodeMode && onToggleAnalyzeCodeMode != null) {
                    ActiveModeChip(
                        icon = Icons.Outlined.Code,
                        label = strings.analyzeCodeMenuLabel,
                        onClear = onToggleAnalyzeCodeMode
                    )
                }
                if (isDeepThinking && onToggleDeepThinking != null) {
                    ActiveModeChip(
                        icon = Icons.Outlined.Psychology,
                        label = strings.deepThinkLabel,
                        onClear = onToggleDeepThinking
                    )
                }
                attachments.forEach { att ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = nexColors.glassFill,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (att.isImage) Icons.Rounded.Image else Icons.Rounded.AttachFile,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = att.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = nexColors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(88.dp)
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove attachment",
                                tint = nexColors.textSecondary,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { onRemoveAttachment(att.id) }
                            )
                        }
                    }
                }
            }
        }

        // Main Pill Container: switches cleanly between Inline Voice Recording Bar (Image 3) & Text Pill (Image 1)
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = nexColors.glassFill,
            border = BorderStroke(1.dp, nexColors.glassBorderSubtle),
            shadowElevation = if (nexColors.isDark) 0.dp else 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isListening) {
                InlineVoiceRecordingBar(
                    isPaused = isVoicePaused,
                    elapsedSeconds = voiceElapsedSeconds,
                    amplitudes = voiceAmplitudeHistory,
                    onCancel = onCancelVoice,
                    onTogglePause = onTogglePauseVoice,
                    onSendVoice = onSendVoice
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PeachCircleIconButton(
                        onClick = {
                            showPlusMenu = !showPlusMenu
                            onPlusClick()
                        },
                        icon = if (showPlusMenu) Icons.Rounded.Close else Icons.Rounded.Add,
                        contentDescription = "Tools and attachments",
                        size = 40.dp,
                        iconSize = 21.dp,
                        tint = if (showPlusMenu) accent else nexColors.textPrimary,
                        testTag = "composer_plus_btn"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 36.dp, max = 112.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (text.isEmpty()) {
                            Text(
                                text = when {
                                    isCreateImageMode -> "${strings.createImageMenuLabel}..."
                                    isAnalyzeCodeMode -> "${strings.analyzeCodeMenuLabel}..."
                                    else -> strings.messagePlaceholder
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = nexColors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = text,
                            onValueChange = onTextChange,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = nexColors.textPrimary),
                            cursorBrush = SolidColor(accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ask_smarter_input")
                        )
                    }

                    IconButton(
                        onClick = {
                            showPlusMenu = false
                            onVoiceClick()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(38.dp)
                            .testTag("composer_voice_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Mic,
                            contentDescription = "Voice input",
                            tint = nexColors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    val actionEnabled = isSending || sendReady
                    Surface(
                        onClick = if (isSending) onStop else onSend,
                        enabled = actionEnabled,
                        shape = CircleShape,
                        color = if (isSending) {
                            Color(0xFFD93F2B)
                        } else if (sendReady) {
                            accent
                        } else {
                            nexColors.accentPreset.highlight.copy(alpha = 0.72f)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .testTag(if (isSending) "composer_stop_btn" else "composer_send_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isSending) Icons.Rounded.Stop else Icons.Rounded.ArrowUpward,
                                contentDescription = if (isSending) strings.stopGenerating else strings.send,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineVoiceRecordingBar(
    isPaused: Boolean,
    elapsedSeconds: Int,
    amplitudes: List<Float>,
    onCancel: () -> Unit,
    onTogglePause: () -> Unit,
    onSendVoice: () -> Unit
) {
    val nexColors = LocalNexColors.current
    val accent = nexColors.accentPreset.primary
    val minutes = elapsedSeconds / 60
    val seconds = elapsedSeconds % 60
    val timerText = "$minutes:${seconds.toString().padStart(2, '0')}"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 7.dp)
            .testTag("inline_voice_recording_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PeachCircleIconButton(
            onClick = onCancel,
            icon = Icons.Rounded.Close,
            contentDescription = "Cancel voice recording",
            size = 40.dp,
            iconSize = 20.dp,
            testTag = "voice_cancel_btn"
        )

        // Orange vertical waveform bars matching Reference Image 3
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(34.dp)
                .padding(horizontal = 4.dp)
        ) {
            val barCount = 26
            val barWidth = 3.dp.toPx()
            val spacing = (size.width - barCount * barWidth) / (barCount - 1).coerceAtLeast(1)
            val centerY = size.height / 2f
            val minH = 4.dp.toPx()
            val maxH = size.height * 0.90f

            for (i in 0 until barCount) {
                val sample = if (amplitudes.isNotEmpty()) {
                    val idx = (i * amplitudes.size / barCount).coerceIn(0, amplitudes.lastIndex)
                    amplitudes[idx].coerceIn(0.08f, 1f)
                } else {
                    if (i % 3 == 0) 0.35f else 0.14f
                }
                val h = minH + (maxH - minH) * sample
                val x = i * (barWidth + spacing)
                drawRoundRect(
                    color = if (isPaused) accent.copy(alpha = 0.45f) else accent,
                    topLeft = Offset(x, centerY - h / 2f),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }
        }

        Text(
            text = timerText,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp
            ),
            color = nexColors.textPrimary
        )

        PeachCircleIconButton(
            onClick = onTogglePause,
            icon = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
            contentDescription = if (isPaused) "Resume recording" else "Pause recording",
            size = 40.dp,
            iconSize = 20.dp,
            testTag = "voice_pause_btn"
        )

        Surface(
            onClick = onSendVoice,
            shape = CircleShape,
            color = accent,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .testTag("voice_send_btn")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.ArrowUpward,
                    contentDescription = "Send voice message",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ComposerMenuOption(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    val nexColors = LocalNexColors.current
    val accent = nexColors.accentPreset.primary

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) accent.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PeachCircleIcon(
            icon = icon,
            contentDescription = label,
            size = 38.dp,
            iconSize = 19.dp,
            tint = if (active) accent else nexColors.textPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 14.sp
            ),
            color = if (active) accent else nexColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ActiveModeChip(
    icon: ImageVector,
    label: String,
    onClear: () -> Unit
) {
    val nexColors = LocalNexColors.current
    val accent = nexColors.accentPreset.primary
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = accent
            )
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Disable $label",
                tint = accent,
                modifier = Modifier
                    .size(15.dp)
                    .clickable(onClick = onClear)
            )
        }
    }
}
