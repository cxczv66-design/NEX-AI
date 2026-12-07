package com.example.ui.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiAttachment
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNexColors
import com.example.ui.theme.NexEmberOrange
import com.example.ui.theme.NexUpgradeOrange
import com.example.ui.theme.NexWarmGold

@Composable
fun AskSmarterComposer(
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onPlusClick: () -> Unit,
    onAttachFileClick: () -> Unit,
    onAttachImageClick: () -> Unit,
    onToolsClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier,
    attachments: List<AiAttachment> = emptyList(),
    onRemoveAttachment: (String) -> Unit = {},
    isListening: Boolean = false,
    isSending: Boolean = false,
    onStop: () -> Unit = {},
    isDeepThinking: Boolean = false,
    onToggleDeepThinking: (() -> Unit)? = null,
    isWebSearch: Boolean = false,
    onToggleWebSearch: (() -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current

    val sendReady = !isSending && (text.isNotBlank() || attachments.isNotEmpty())
    val sendInteraction = remember { MutableInteractionSource() }
    val sendPressed by sendInteraction.collectIsPressedAsState()
    val sendScale by animateFloatAsState(
        targetValue = if (sendPressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "send_scale"
    )

    val micPulse = if (isListening) {
        val transition = rememberInfiniteTransition(label = "mic_pulse")
        val p by transition.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(550, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "mic_scale"
        )
        p
    } else 1f

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        fillColor = if (nexColors.isDark) Color(0xA619120E) else Color(0xEBFFFFFF),
        borderColor = nexColors.glassBorder
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top bar: "Ask Smarter" + glowing "Upgrade" pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(NexWarmGold)
                    )
                    Text(
                        text = strings.askSmarter,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = nexColors.textPrimary
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(start = 8.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onToggleWebSearch != null) {
                        val webAccent = Color(0xFF38BDF8)
                        Surface(
                            onClick = onToggleWebSearch,
                            shape = RoundedCornerShape(12.dp),
                            color = if (isWebSearch) webAccent.copy(alpha = 0.20f) else Color(0x22FFFFFF),
                            border = BorderStroke(
                                1.dp,
                                if (isWebSearch) webAccent.copy(alpha = 0.78f) else nexColors.glassBorderSubtle
                            ),
                            modifier = Modifier.testTag("composer_web_search_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = strings.webSearchLabel,
                                    tint = if (isWebSearch) webAccent else nexColors.textSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = strings.webSearchLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isWebSearch) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (isWebSearch) webAccent else nexColors.textSecondary
                                )
                            }
                        }
                    }

                    if (onToggleDeepThinking != null) {
                        Surface(
                            onClick = onToggleDeepThinking,
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDeepThinking) NexWarmGold.copy(alpha = 0.22f) else Color(0x22FFFFFF),
                            border = BorderStroke(
                                1.dp,
                                if (isDeepThinking) NexWarmGold.copy(alpha = 0.72f) else nexColors.glassBorderSubtle
                            ),
                            modifier = Modifier.testTag("composer_deep_think_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Psychology,
                                    contentDescription = strings.deepThinkLabel,
                                    tint = if (isDeepThinking) NexWarmGold else nexColors.textSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = strings.deepThinkLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isDeepThinking) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (isDeepThinking) NexWarmGold else nexColors.textSecondary
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onUpgradeClick,
                        shape = RoundedCornerShape(12.dp),
                        color = NexUpgradeOrange.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, NexUpgradeOrange.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("composer_upgrade_btn")
                    ) {
                        Text(
                            text = strings.upgrade,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = NexUpgradeOrange,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Attachment chips row when images/PDFs attached
            if (attachments.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    attachments.forEach { att ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0x38FFFFFF),
                            border = BorderStroke(1.dp, NexWarmGold.copy(alpha = 0.40f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (att.isImage) Icons.Rounded.Image else Icons.Rounded.AttachFile,
                                    contentDescription = null,
                                    tint = NexWarmGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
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

            // Input Field
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 38.dp, max = 110.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (text.isEmpty()) {
                    Text(
                        text = strings.typeYourMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = nexColors.textMuted
                    )
                }
                BasicTextField(
                    value = text,
                    onValueChange = onTextChange,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = nexColors.textPrimary),
                    cursorBrush = SolidColor(NexWarmGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ask_smarter_input")
                )
            }

            // Bottom Action Row: [+  📎  🖼  ✨]   ...   [🎙  ➤]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onPlusClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .testTag("composer_plus_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "New prompt or image",
                            tint = nexColors.textSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(
                        onClick = onAttachFileClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .testTag("composer_attach_file_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AttachFile,
                            contentDescription = "Attach PDF or file",
                            tint = nexColors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onAttachImageClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .testTag("composer_attach_image_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = "Attach image",
                            tint = nexColors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onToolsClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .testTag("composer_tools_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Select AI provider or tool",
                            tint = NexWarmGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mic button with animated listening halo
                    Surface(
                        onClick = onVoiceClick,
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = micPulse
                                scaleY = micPulse
                            }
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .testTag("composer_voice_btn"),
                        shape = CircleShape,
                        color = if (isListening) NexEmberOrange.copy(alpha = 0.40f) else Color(0x2EFFFFFF),
                        border = BorderStroke(
                            1.dp,
                            Brush.linearGradient(
                                colors = listOf(
                                    if (isListening) NexWarmGold else Color.White.copy(alpha = 0.42f),
                                    if (isListening) NexEmberOrange else nexColors.glassBorderSubtle
                                )
                            )
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                                contentDescription = "Voice input",
                                tint = if (isListening) NexWarmGold else nexColors.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // High-gloss 3D Spherical Molten Orange Send / Stop Button
                    val actionBrush = when {
                        isSending -> Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFF8A73),
                                Color(0xFFD93F2B),
                                Color(0xFF8C1D13)
                            )
                        )
                        sendReady -> Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFBE73),
                                Color(0xFFF2822E),
                                Color(0xFFB34410)
                            )
                        )
                        else -> Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF9C5E32),
                                Color(0xFF5A3118)
                            )
                        )
                    }

                    val actionEnabled = isSending || sendReady
                    Surface(
                        onClick = if (isSending) onStop else onSend,
                        enabled = actionEnabled,
                        interactionSource = sendInteraction,
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = sendScale
                                scaleY = sendScale
                            }
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .testTag(if (isSending) "composer_stop_btn" else "composer_send_btn"),
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xBBFFE4BF),
                                    Color(0x55FF8E42)
                                )
                            )
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .background(actionBrush, CircleShape)
                                .border(0.5.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSending) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.Send,
                                contentDescription = if (isSending) strings.stopGenerating else strings.send,
                                tint = Color.White.copy(alpha = if (actionEnabled) 1f else 0.72f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
