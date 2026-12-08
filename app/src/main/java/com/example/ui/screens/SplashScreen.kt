package com.example.ui.screens

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ClonAiLogoMark
import com.example.ui.components.ClonAiWordmark
import com.example.ui.components.ClonWaveBackground
import com.example.ui.theme.LocalNexColors
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nexColors = LocalNexColors.current

    LaunchedEffect(Unit) {
        delay(1250L)
        onFinished()
    }

    val transition = rememberInfiniteTransition(label = "splash_dots")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = EaseInOutSine),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_phase"
    )

    ClonWaveBackground(modifier = modifier.testTag("clon_splash_screen")) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = 52.dp)
        ) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ClonAiLogoMark(
                    size = 96.dp,
                    glowEnabled = true
                )
                ClonAiWordmark(fontSize = 38.sp)
            }

            Row(
                modifier = Modifier.align(Alignment.BottomCenter),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { idx ->
                    val dist = kotlin.math.abs(phase - idx)
                    val alpha = if (nexColors.reduceMotion) {
                        if (idx == 0) 1f else 0.42f
                    } else {
                        (1f - (dist / 1.4f)).coerceIn(0.32f, 1f)
                    }
                    val scale = if (nexColors.reduceMotion) 1f else (0.88f + alpha * 0.18f)
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(CircleShape)
                            .background(nexColors.accentPreset.primary.copy(alpha = alpha))
                    )
                }
            }
            Spacer(Modifier.height(1.dp))
        }
    }
}
