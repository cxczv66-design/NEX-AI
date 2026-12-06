package com.example.ui.components

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AiProviderId

@DrawableRes
fun AiProviderId.logoDrawableRes(): Int = when (this) {
    AiProviderId.GEMINI -> R.drawable.ic_provider_gemini
    AiProviderId.OPENAI -> R.drawable.ic_provider_openai
    AiProviderId.ANTHROPIC -> R.drawable.ic_provider_anthropic
    AiProviderId.DEEPSEEK -> R.drawable.ic_provider_deepseek
    AiProviderId.XAI -> R.drawable.ic_provider_xai
    AiProviderId.MISTRAL -> R.drawable.ic_provider_mistral
    AiProviderId.COHERE -> R.drawable.ic_provider_cohere
    AiProviderId.PERPLEXITY -> R.drawable.ic_provider_perplexity
    AiProviderId.GROQ -> R.drawable.ic_provider_groq
    AiProviderId.OPENROUTER -> R.drawable.ic_provider_openrouter
    AiProviderId.TOGETHER -> R.drawable.ic_provider_together
    AiProviderId.HUGGINGFACE -> R.drawable.ic_provider_huggingface
}

private fun AiProviderId.badgeBackgroundBrush(): Brush = when (this) {
    AiProviderId.GEMINI -> Brush.linearGradient(listOf(Color(0xFF141B36), Color(0xFF282E5C)))
    AiProviderId.OPENAI -> Brush.linearGradient(listOf(Color(0xFF0A6D54), Color(0xFF13B68D)))
    AiProviderId.ANTHROPIC -> Brush.linearGradient(listOf(Color(0xFFA84D30), Color(0xFFE38362)))
    AiProviderId.DEEPSEEK -> Brush.linearGradient(listOf(Color(0xFF2340BA), Color(0xFF5676FF)))
    AiProviderId.XAI -> Brush.linearGradient(listOf(Color(0xFF111217), Color(0xFF2D2E38)))
    AiProviderId.MISTRAL -> Brush.linearGradient(listOf(Color(0xFF261711), Color(0xFF3E2418)))
    AiProviderId.COHERE -> Brush.linearGradient(listOf(Color(0xFF1D3830), Color(0xFF3E6A5A)))
    AiProviderId.PERPLEXITY -> Brush.linearGradient(listOf(Color(0xFF0F6B66), Color(0xFF24C9C0)))
    AiProviderId.GROQ -> Brush.linearGradient(listOf(Color(0xFFB8321A), Color(0xFFFF5E42)))
    AiProviderId.OPENROUTER -> Brush.linearGradient(listOf(Color(0xFF3D3FC4), Color(0xFF7073FF)))
    AiProviderId.TOGETHER -> Brush.linearGradient(listOf(Color(0xFF066394), Color(0xFF18B8FF)))
    AiProviderId.HUGGINGFACE -> Brush.linearGradient(listOf(Color(0xFF2D2310), Color(0xFF4C3917)))
}

@Composable
fun ProviderLogoBadge(
    provider: AiProviderId,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    isActive: Boolean = false,
    animated: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "provider_logo_${provider.id}")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 5200 else 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_rotation"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_pulse"
    )
    val activeScale by animateFloatAsState(
        targetValue = if (isActive) 1.06f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "active_scale"
    )

    val ringColors = listOf(
        Color.White.copy(alpha = if (isActive) 0.85f else 0.35f),
        provider.accentColor.copy(alpha = if (isActive) 0.95f else 0.42f),
        Color.Transparent,
        provider.accentColor.copy(alpha = if (isActive) 0.72f else 0.25f)
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                val scaleVal = activeScale * (if (animated && isActive) pulse else 1f)
                scaleX = scaleVal
                scaleY = scaleVal
            },
        contentAlignment = Alignment.Center
    ) {
        // Rotating crisp specular edge ring
        if (animated && size >= 22.dp) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = if (isActive) 1.6.dp.toPx() else 1.1.dp.toPx()
                rotate(degrees = rotation) {
                    drawCircle(
                        brush = Brush.sweepGradient(ringColors),
                        radius = (this.size.minDimension - strokePx) / 2f,
                        style = Stroke(width = strokePx)
                    )
                }
            }
        }

        // Core glossy badge
        Box(
            modifier = Modifier
                .size(if (animated && size >= 22.dp) size - 3.dp else size)
                .clip(CircleShape)
                .background(provider.badgeBackgroundBrush())
                .border(
                    width = 0.8.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.45f),
                            Color.White.copy(alpha = 0.08f)
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            // Crisp specular top lens reflection
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.24f),
                            Color.Transparent
                        ),
                        center = Offset(this.size.width * 0.30f, this.size.height * 0.24f),
                        radius = this.size.minDimension * 0.58f
                    )
                )
            }

            Image(
                painter = painterResource(id = provider.logoDrawableRes()),
                contentDescription = "${provider.displayName} logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(size * 0.58f)
                    .padding(0.5.dp)
            )
        }
    }
}
