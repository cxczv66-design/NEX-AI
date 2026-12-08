package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalNexColors
import com.example.ui.theme.PlayfairDisplayFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ClonWaveBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val nexColors = LocalNexColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "clon_waves")
    val phase by if (!nexColors.reduceMotion && nexColors.backgroundWaves) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    }

    val topColor = nexColors.bgTop
    val midColor = if (nexColors.isDark) nexColors.bgTop else MaterialTheme.colorScheme.background
    val bottomColor = nexColors.bgBottom
    val waveTint = nexColors.accentPreset.primary
    val waveHighlight = nexColors.accentPreset.highlight

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(topColor, midColor, bottomColor)
                )
            )
    ) {
        if (nexColors.backgroundWaves) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val dx = cos(phase) * w * 0.025f
                val dy = sin(phase) * h * 0.015f

                val cornerGlow = if (nexColors.isDark) 0.16f else 0.18f

                // Top-left soft warm swirl glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            waveHighlight.copy(alpha = cornerGlow * 0.72f),
                            waveTint.copy(alpha = cornerGlow * 0.25f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.06f + dx, h * 0.14f + dy),
                        radius = w * 0.62f
                    ),
                    center = Offset(w * 0.06f + dx, h * 0.14f + dy),
                    radius = w * 0.62f
                )

                // Bottom-left / bottom-right warm wave glow matching reference screens
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            waveHighlight.copy(alpha = cornerGlow),
                            waveTint.copy(alpha = cornerGlow * 0.35f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.18f - dx, h * 0.90f - dy),
                        radius = w * 0.68f
                    ),
                    center = Offset(w * 0.18f - dx, h * 0.90f - dy),
                    radius = w * 0.68f
                )

                // Delicate architectural wave stroke top-left
                val topWave = Path().apply {
                    moveTo(-w * 0.08f, h * 0.24f + dy)
                    cubicTo(
                        w * 0.18f + dx, h * 0.14f,
                        w * 0.26f, h * 0.04f,
                        w * 0.44f, -h * 0.04f
                    )
                }
                drawPath(
                    path = topWave,
                    color = waveTint.copy(alpha = if (nexColors.isDark) 0.24f else 0.22f),
                    style = Stroke(width = 1.6f)
                )

                val topWave2 = Path().apply {
                    moveTo(-w * 0.04f, h * 0.15f - dy * 0.5f)
                    cubicTo(
                        w * 0.24f, h * 0.08f,
                        w * 0.62f + dx, h * 0.06f,
                        w * 1.06f, -h * 0.02f
                    )
                }
                drawPath(
                    path = topWave2,
                    color = waveTint.copy(alpha = if (nexColors.isDark) 0.14f else 0.13f),
                    style = Stroke(width = 1.2f)
                )

                // Sweeping bottom satin waves
                val bottomWave = Path().apply {
                    moveTo(-w * 0.05f, h * 0.78f)
                    cubicTo(
                        w * 0.26f + dx, h * 0.80f + dy,
                        w * 0.42f, h * 0.94f,
                        w * 0.56f, h * 1.05f
                    )
                }
                drawPath(
                    path = bottomWave,
                    color = waveTint.copy(alpha = if (nexColors.isDark) 0.25f else 0.22f),
                    style = Stroke(width = 1.8f)
                )

                val bottomRightWave = Path().apply {
                    moveTo(w * 0.06f, h * 1.03f)
                    cubicTo(
                        w * 0.48f - dx, h * 0.90f,
                        w * 0.72f, h * 0.82f + dy,
                        w * 1.08f, h * 0.74f
                    )
                }
                drawPath(
                    path = bottomRightWave,
                    color = waveTint.copy(alpha = if (nexColors.isDark) 0.16f else 0.14f),
                    style = Stroke(width = 1.3f)
                )
            }
        }
        content()
    }
}

@Composable
fun ClonAiLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    glowEnabled: Boolean = false
) {
    val nexColors = LocalNexColors.current
    val primary = nexColors.accentPreset.primary
    val highlight = nexColors.accentPreset.highlight
    val deep = Color(0xFFB53B10)

    val pulse = if (glowEnabled && !nexColors.reduceMotion) {
        val transition = rememberInfiniteTransition(label = "clon_logo_glow")
        val p by transition.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(1800, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow"
        )
        p
    } else 1f

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height

            if (glowEnabled) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            highlight.copy(alpha = 0.34f * pulse),
                            primary.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.50f, h * 0.50f),
                        radius = w * 0.78f * pulse
                    ),
                    center = Offset(w * 0.50f, h * 0.50f),
                    radius = w * 0.78f * pulse
                )
            }

            // Outer volumetric 3D folded ribbon "C"
            val outerRibbon = Path().apply {
                moveTo(w * 0.82f, h * 0.28f)
                lineTo(w * 0.50f, h * 0.12f)
                cubicTo(w * 0.25f, h * 0.18f, w * 0.14f, h * 0.35f, w * 0.16f, h * 0.54f)
                cubicTo(w * 0.18f, h * 0.76f, w * 0.36f, h * 0.90f, w * 0.54f, h * 0.88f)
                lineTo(w * 0.84f, h * 0.74f)
                lineTo(w * 0.68f, h * 0.64f)
                cubicTo(w * 0.55f, h * 0.72f, w * 0.36f, h * 0.68f, w * 0.34f, h * 0.52f)
                cubicTo(w * 0.32f, h * 0.36f, w * 0.48f, h * 0.27f, w * 0.64f, h * 0.34f)
                close()
            }
            drawPath(
                path = outerRibbon,
                brush = Brush.linearGradient(
                    colors = listOf(highlight, primary, deep),
                    start = Offset(w * 0.2f, h * 0.15f),
                    end = Offset(w * 0.85f, h * 0.88f)
                )
            )

            // Inner layered bevel arc creating the signature dual-fold C geometry
            val innerArc = Path().apply {
                moveTo(w * 0.74f, h * 0.36f)
                cubicTo(w * 0.58f, h * 0.24f, w * 0.36f, h * 0.30f, w * 0.32f, h * 0.50f)
                cubicTo(w * 0.30f, h * 0.69f, w * 0.48f, h * 0.79f, w * 0.72f, h * 0.68f)
            }
            drawPath(
                path = innerArc,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFFB070), highlight, primary),
                    start = Offset(w * 0.30f, h * 0.32f),
                    end = Offset(w * 0.74f, h * 0.72f)
                ),
                style = Stroke(
                    width = w * 0.13f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Specular catchlight bevel along top fold
            val catchLight = Path().apply {
                moveTo(w * 0.34f, h * 0.23f)
                lineTo(w * 0.51f, h * 0.145f)
                lineTo(w * 0.76f, h * 0.27f)
            }
            drawPath(
                path = catchLight,
                color = Color.White.copy(alpha = 0.35f),
                style = Stroke(width = w * 0.025f, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun ClonAiWordmark(
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 34.sp,
    inkColor: Color? = null
) {
    val nexColors = LocalNexColors.current
    val resolvedInk = inkColor ?: nexColors.textPrimary
    val accent = nexColors.accentPreset.primary

    Text(
        text = buildAnnotatedString {
            withStyle(
                SpanStyle(
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = resolvedInk
                )
            ) {
                append("Clon ")
            }
            withStyle(
                SpanStyle(
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            ) {
                append("ai")
            }
        },
        fontSize = fontSize,
        modifier = modifier
    )
}

@Composable
fun PeachCircleIcon(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    tint: Color? = null
) {
    val nexColors = LocalNexColors.current
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(nexColors.peachCircle),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint ?: nexColors.textPrimary,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun PeachCircleIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 20.dp,
    tint: Color? = null,
    testTag: String = ""
) {
    val nexColors = LocalNexColors.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = nexColors.peachCircle,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint ?: nexColors.textPrimary,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
fun ClonToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    val nexColors = LocalNexColors.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) nexColors.accentPreset.primary else nexColors.accentSoft,
        animationSpec = tween(if (nexColors.reduceMotion) 0 else 180),
        label = "clon_switch_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 3.dp,
        animationSpec = if (nexColors.reduceMotion) tween(0) else spring(dampingRatio = Spring.DampingRatioNoBouncy),
        label = "clon_switch_thumb"
    )
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 50.dp, height = 29.dp)
                .clip(CircleShape)
                .background(trackColor),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(23.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(0.5.dp, Color.Black.copy(alpha = 0.06f), CircleShape)
            )
        }
    }
}

@Composable
fun <T> ClonSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "seg"
) {
    val nexColors = LocalNexColors.current
    Surface(
        shape = RoundedCornerShape(50),
        color = nexColors.peachCircle,
        border = BorderStroke(0.5.dp, nexColors.glassBorderSubtle),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { idx, (value, label) ->
                val isSelected = value == selected
                Surface(
                    onClick = { onSelect(value) },
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) nexColors.accentPreset.primary else Color.Transparent,
                    modifier = Modifier
                        .height(30.dp)
                        .testTag("${testTagPrefix}_$idx")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isSelected) Color.White else nexColors.textSecondary
                        )
                    }
                }
            }
        }
    }
}
