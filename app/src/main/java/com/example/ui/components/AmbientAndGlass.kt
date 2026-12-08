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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalNexColors

@Composable
fun OnboardingAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    ClonWaveBackground(modifier = modifier, content = content)
}

@Composable
fun DashboardAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    ClonWaveBackground(modifier = modifier, content = content)
}

@Composable
fun ChatAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    ClonWaveBackground(modifier = modifier, content = content)
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    fillColor: Color? = null,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val nexColors = LocalNexColors.current
    val resolvedFill = fillColor ?: nexColors.glassFill
    val resolvedBorder = borderColor ?: nexColors.glassBorderSubtle
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed && !nexColors.reduceMotion) 0.985f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_card_scale"
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(color = nexColors.warmAccent),
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            ),
        shape = shape,
        color = resolvedFill,
        border = BorderStroke(if (nexColors.highContrast) 1.3.dp else 1.dp, resolvedBorder),
        shadowElevation = if (nexColors.isDark) 0.dp else 1.dp
    ) {
        Box(content = content)
    }
}

@Composable
fun GlassCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    fillColor: Color? = null,
    testTag: String = "",
    content: @Composable BoxScope.() -> Unit
) {
    val nexColors = LocalNexColors.current
    val resolvedFill = fillColor ?: nexColors.peachCircle
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !nexColors.reduceMotion) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_circle_scale"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .minimumInteractiveComponentSize()
            .size(size)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        shape = CircleShape,
        color = resolvedFill,
        border = if (nexColors.highContrast) BorderStroke(1.dp, nexColors.glassBorder) else null
    ) {
        Box(
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

@Composable
fun NexAiBotAvatar(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    isThinking: Boolean = false
) {
    val nexColors = LocalNexColors.current
    val pulse = if (isThinking && !nexColors.reduceMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "bot_avatar")
        val p by infiniteTransition.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 700, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bot_pulse"
        )
        p
    } else 1f

    Surface(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pulse
                scaleY = pulse
            },
        shape = CircleShape,
        color = nexColors.peachCircle,
        border = BorderStroke(
            width = if (isThinking) 1.5.dp else 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    nexColors.accentPreset.primary.copy(alpha = 0.65f),
                    nexColors.accentPreset.highlight.copy(alpha = 0.35f)
                )
            )
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            ClonAiLogoMark(size = size * 0.62f, glowEnabled = isThinking)
        }
    }
}
