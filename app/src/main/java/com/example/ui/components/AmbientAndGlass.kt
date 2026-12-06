package com.example.ui.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalNexColors
import com.example.ui.theme.NexAmberGlow
import com.example.ui.theme.NexDeepSpace
import com.example.ui.theme.NexEmberOrange
import com.example.ui.theme.NexEmberRed
import com.example.ui.theme.NexIndigoGlow
import com.example.ui.theme.NexObsidian
import com.example.ui.theme.NexPurpleGlow
import com.example.ui.theme.NexWarmGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun OnboardingAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "onboarding_bg")
    val driftPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drift_phase"
    )
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_glow"
    )

    Box(modifier = modifier.fillMaxSize().background(NexDeepSpace)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val dx = cos(driftPhase) * w * 0.04f
            val dy = sin(driftPhase) * h * 0.03f

            // Multi-stop vertical deep space backdrop
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF141736),
                        0.32f to Color(0xFF0E1028),
                        0.68f to Color(0xFF090A16),
                        1.0f to Color(0xFF140908)
                    )
                )
            )

            // Architectural frosted glass vertical ribs with crisp hair-thin seams
            val ribCount = 13
            val ribWidth = w / ribCount
            for (i in 0 until ribCount) {
                val ribAlpha = if (i % 2 == 0) 0.036f else 0.014f
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = ribAlpha * 1.15f),
                            Color.White.copy(alpha = ribAlpha * 0.45f),
                            Color.White.copy(alpha = ribAlpha * 0.9f)
                        )
                    ),
                    topLeft = Offset(i * ribWidth, 0f),
                    size = Size(ribWidth, h)
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.045f),
                    start = Offset(i * ribWidth, 0f),
                    end = Offset(i * ribWidth, h),
                    strokeWidth = 1f
                )
            }

            // Top-left luminous purple/indigo radial bloom (smooth multi-stop to eliminate banding)
            val topLeftCenter = Offset(w * 0.16f + dx, h * 0.14f + dy)
            val topLeftRadius = w * 1.02f * pulseGlow
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to NexPurpleGlow.copy(alpha = 0.84f),
                        0.28f to Color(0xFF5A45DF).copy(alpha = 0.62f),
                        0.58f to NexIndigoGlow.copy(alpha = 0.34f),
                        0.84f to Color(0xFF1C2058).copy(alpha = 0.10f),
                        1.0f to Color.Transparent
                    ),
                    center = topLeftCenter,
                    radius = topLeftRadius
                ),
                center = topLeftCenter,
                radius = topLeftRadius
            )

            // Top-right cool sapphire/cobalt aura
            val topRightCenter = Offset(w * 0.86f - dx * 0.8f, h * 0.09f - dy * 0.6f)
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF4C6FFF).copy(alpha = 0.50f),
                        0.45f to Color(0xFF3344B5).copy(alpha = 0.24f),
                        1.0f to Color.Transparent
                    ),
                    center = topRightCenter,
                    radius = w * 0.78f
                ),
                center = topRightCenter,
                radius = w * 0.78f
            )

            // Mid-left soft orchid/magenta atmospheric haze behind Smart Companion pill
            val midLeftCenter = Offset(w * 0.14f - dy * 0.5f, h * 0.54f + dx * 0.5f)
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF9354F5).copy(alpha = 0.44f),
                        0.48f to Color(0xFF5B31B8).copy(alpha = 0.20f),
                        1.0f to Color.Transparent
                    ),
                    center = midLeftCenter,
                    radius = w * 0.72f
                ),
                center = midLeftCenter,
                radius = w * 0.72f
            )

            // Bottom fiery sunset orange + ember red + molten gold horizon glow
            val emberCenter = Offset(w * 0.34f + dx * 0.7f, h * 0.92f)
            val emberRadius = w * 0.76f * pulseGlow
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to NexWarmGold.copy(alpha = 0.78f),
                        0.26f to NexEmberOrange.copy(alpha = 0.88f),
                        0.55f to NexEmberRed.copy(alpha = 0.54f),
                        0.82f to Color(0xFF5C150C).copy(alpha = 0.20f),
                        1.0f to Color.Transparent
                    ),
                    center = emberCenter,
                    radius = emberRadius
                ),
                center = emberCenter,
                radius = emberRadius
            )

            val goldRightCenter = Offset(w * 0.80f - dx * 0.6f, h * 0.94f)
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFFFF4D2E).copy(alpha = 0.58f),
                        0.45f to NexWarmGold.copy(alpha = 0.30f),
                        1.0f to Color.Transparent
                    ),
                    center = goldRightCenter,
                    radius = w * 0.60f
                ),
                center = goldRightCenter,
                radius = w * 0.60f
            )
        }
        content()
    }
}

@Composable
fun DashboardAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val nexColors = LocalNexColors.current
    val base = if (nexColors.isDark) NexObsidian else Color(0xFFF6F2EE)
    val infiniteTransition = rememberInfiniteTransition(label = "dashboard_bg")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dash_drift"
    )

    Box(modifier = modifier.fillMaxSize().background(base)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val glowAlphaScale = if (nexColors.isDark) 1f else 0.24f
            val dx = cos(drift) * w * 0.035f
            val dy = sin(drift) * h * 0.025f

            if (nexColors.isDark) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFF100C09),
                            0.45f to Color(0xFF0A0807),
                            1.0f to Color(0xFF050404)
                        )
                    )
                )
            }

            // Subtle vertical silk glass ribs
            val ribCount = 10
            val ribW = w / ribCount
            for (i in 0 until ribCount) {
                drawRect(
                    color = Color.White.copy(alpha = (if (i % 2 == 0) 0.016f else 0.006f) * glowAlphaScale),
                    topLeft = Offset(i * ribW, 0f),
                    size = Size(ribW, h)
                )
            }

            // Upper-center warm bronze glow behind Popular AI Features stacked cards
            val upperCenter = Offset(w * 0.48f + dx, h * 0.30f + dy)
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFFB56C28).copy(alpha = 0.56f * glowAlphaScale),
                        0.34f to Color(0xFF7D4516).copy(alpha = 0.36f * glowAlphaScale),
                        0.68f to Color(0xFF3E1F09).copy(alpha = 0.16f * glowAlphaScale),
                        1.0f to Color.Transparent
                    ),
                    center = upperCenter,
                    radius = w * 0.92f
                ),
                center = upperCenter,
                radius = w * 0.92f
            )

            // Bottom-right amber glow behind Ask Smarter & Floating Nav
            val lowerCenter = Offset(w * 0.74f - dx * 0.8f, h * 0.86f - dy * 0.7f)
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to NexAmberGlow.copy(alpha = 0.72f * glowAlphaScale),
                        0.36f to Color(0xFFA04B12).copy(alpha = 0.44f * glowAlphaScale),
                        0.70f to Color(0xFF4F2107).copy(alpha = 0.18f * glowAlphaScale),
                        1.0f to Color.Transparent
                    ),
                    center = lowerCenter,
                    radius = w * 0.82f
                ),
                center = lowerCenter,
                radius = w * 0.82f
            )
        }
        content()
    }
}

@Composable
fun ChatAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val nexColors = LocalNexColors.current
    val base = if (nexColors.isDark) Color(0xFF070504) else Color(0xFFF7F2ED)
    val infiniteTransition = rememberInfiniteTransition(label = "chat_bg")
    val shimmerPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 15000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "chat_shimmer"
    )

    Box(modifier = modifier.fillMaxSize().background(base)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val glowScale = if (nexColors.isDark) 1f else 0.22f
            val dx = cos(shimmerPhase) * w * 0.03f
            val dy = sin(shimmerPhase) * h * 0.025f

            if (nexColors.isDark) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFF140905),
                            0.48f to Color(0xFF0D0705),
                            1.0f to Color(0xFF050404)
                        )
                    )
                )
            }

            // Deep burnt-orange/amber vertical center-right glow (matching reference screen 3)
            val mainCenter = Offset(w * 0.70f + dx, h * 0.54f + dy)
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFFE06919).copy(alpha = 0.76f * glowScale),
                        0.32f to Color(0xFFB54A10).copy(alpha = 0.50f * glowScale),
                        0.64f to Color(0xFF6B2807).copy(alpha = 0.24f * glowScale),
                        1.0f to Color.Transparent
                    ),
                    center = mainCenter,
                    radius = w * 0.98f
                ),
                center = mainCenter,
                radius = w * 0.98f
            )

            val secondaryCenter = Offset(w * 0.16f - dx * 0.7f, h * 0.36f - dy * 0.7f)
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFFB85214).copy(alpha = 0.54f * glowScale),
                        0.45f to Color(0xFF6B2A08).copy(alpha = 0.26f * glowScale),
                        1.0f to Color.Transparent
                    ),
                    center = secondaryCenter,
                    radius = w * 0.78f
                ),
                center = secondaryCenter,
                radius = w * 0.78f
            )
        }
        content()
    }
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
    val resolvedBorder = borderColor ?: nexColors.glassBorder
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.982f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_card_scale"
    )

    // Precision specular glass edge border (crisp top-left catchlight fading softly)
    val borderBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to Color.White.copy(alpha = if (nexColors.isDark) 0.42f else 0.75f),
            0.25f to resolvedBorder,
            0.65f to nexColors.glassBorderSubtle,
            1.0f to resolvedBorder.copy(alpha = (resolvedBorder.alpha * 0.72f).coerceIn(0f, 1f))
        )
    )

    val sheenBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = if (nexColors.isDark) 0.085f else 0.35f),
            Color.Transparent,
            Color.Black.copy(alpha = if (nexColors.isDark) 0.14f else 0.03f)
        )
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
                        indication = androidx.compose.material3.ripple(color = NexWarmGold),
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            ),
        shape = shape,
        color = resolvedFill,
        border = BorderStroke(1.dp, borderBrush)
    ) {
        Box(modifier = Modifier.background(sheenBrush)) {
            content()
        }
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
    val resolvedFill = fillColor ?: nexColors.glassFill
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.91f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_circle_scale"
    )

    val rimBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to Color.White.copy(alpha = if (nexColors.isDark) 0.48f else 0.85f),
            0.45f to nexColors.glassBorder,
            1.0f to NexWarmGold.copy(alpha = 0.28f)
        )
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
        border = BorderStroke(1.dp, rimBrush)
    ) {
        Box(
            modifier = Modifier.background(
                Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (nexColors.isDark) 0.09f else 0.35f),
                        Color.Transparent
                    )
                )
            ),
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
    val infiniteTransition = rememberInfiniteTransition(label = "bot_avatar")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isThinking) 700 else 2200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bot_pulse"
    )

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF2B180E),
                        Color(0xFF140B07)
                    )
                )
            )
            .border(
                width = if (isThinking) 2.dp else 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        NexWarmGold.copy(alpha = 0.92f * pulse),
                        NexEmberOrange.copy(alpha = 0.70f),
                        Color.White.copy(alpha = 0.45f)
                    )
                ),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.60f)) {
            val w = this.size.width
            val h = this.size.height
            if (isThinking) {
                drawCircle(
                    color = NexWarmGold.copy(alpha = 0.25f * pulse),
                    radius = w * 0.56f,
                    style = Stroke(width = 1.5f)
                )
            }
            // Rounded AI robot face matching reference screen 3 with smooth shading
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFE5CA), Color(0xFFFFC896))
                ),
                topLeft = Offset(w * 0.08f, h * 0.17f),
                size = Size(w * 0.84f, h * 0.67f),
                cornerRadius = CornerRadius(w * 0.30f, w * 0.30f)
            )
            // Visor screen
            drawRoundRect(
                color = Color(0xFF1B0F0A),
                topLeft = Offset(w * 0.20f, h * 0.32f),
                size = Size(w * 0.60f, h * 0.34f),
                cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
            )
            // Glowing eyes
            val eyeColor = if (isThinking) Color(0xFFFFCC70) else Color(0xFFFFAE52)
            drawCircle(
                color = eyeColor.copy(alpha = pulse),
                radius = w * 0.070f,
                center = Offset(w * 0.37f, h * 0.49f)
            )
            drawCircle(
                color = eyeColor.copy(alpha = pulse),
                radius = w * 0.070f,
                center = Offset(w * 0.63f, h * 0.49f)
            )
            // Antenna dot
            drawCircle(
                color = Color(0xFFFFBE66).copy(alpha = pulse),
                radius = w * 0.075f,
                center = Offset(w * 0.50f, h * 0.06f)
            )
        }
    }
}
