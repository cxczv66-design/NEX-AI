package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.AiProviderId
import com.example.ui.components.GlassCard
import com.example.ui.components.OnboardingAmbientBackground
import com.example.ui.components.ProviderLogoBadge
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.NexEmberOrange
import com.example.ui.theme.NexError
import com.example.ui.theme.NexPurpleGlow
import com.example.ui.theme.NexSuccess
import com.example.ui.theme.NexWarmGold
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun OnboardingScreen(
    currentUser: FirebaseUser?,
    isAuthLoading: Boolean,
    authError: String?,
    onGoogleSignInClick: () -> Unit,
    onContinue: () -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val dragOffset = remember { Animatable(0f) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { visible = true }

    val infiniteTransition = rememberInfiniteTransition(label = "onboarding_ui")
    val orbGlow by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_glow"
    )
    val chevronAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "chevron_alpha"
    )

    val showcaseProviders = remember {
        listOf(
            AiProviderId.GEMINI,
            AiProviderId.OPENAI,
            AiProviderId.ANTHROPIC,
            AiProviderId.DEEPSEEK,
            AiProviderId.XAI,
            AiProviderId.GROQ
        )
    }

    OnboardingAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Brand Bar: "Nex AI" left, "Skip" right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(Color.White.copy(alpha = 0.65f), NexWarmGold.copy(alpha = 0.55f))
                                ),
                                shape = RoundedCornerShape(10.dp)
                            )
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.nex_ai_launcher_fg),
                            contentDescription = strings.brandName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Text(
                        text = strings.brandName,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp
                        ),
                        color = Color.White
                    )
                }

                Surface(
                    onClick = onContinue,
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0x28FFFFFF),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("onboarding_skip_btn")
                ) {
                    Text(
                        text = strings.skip,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp
                        ),
                        color = Color.White.copy(alpha = 0.90f),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Animated Hero Content Block
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(550)) + slideInVertically(tween(550)) { it / 8 }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // "Smart Companion" glass pill with sharp specular edge
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0x52282154),
                        border = BorderStroke(
                            1.dp,
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.55f),
                                    NexPurpleGlow.copy(alpha = 0.45f),
                                    Color.White.copy(alpha = 0.16f)
                                )
                            )
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = NexWarmGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.smartCompanion,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = Color.White
                            )
                        }
                    }

                    // Headline: "AI Assistant in Your Pocket"
                    Text(
                        text = strings.onboardingTitle,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 36.sp,
                            lineHeight = 42.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White
                    )

                    // Description
                    Text(
                        text = strings.onboardingSubtitle,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.sp,
                            lineHeight = 22.sp
                        ),
                        color = Color.White.copy(alpha = 0.78f)
                    )

                    // Animated Company Logo Showcase Strip
                    GlassCard(
                        shape = RoundedCornerShape(20.dp),
                        fillColor = Color(0x4518142C),
                        borderColor = Color.White.copy(alpha = 0.24f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                showcaseProviders.forEachIndexed { idx, provider ->
                                    ProviderLogoBadge(
                                        provider = provider,
                                        size = 30.dp,
                                        isActive = idx == 0,
                                        animated = true
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0x33FFFFFF),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
                            ) {
                                Text(
                                    text = "+6",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = NexWarmGold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // Full Google Sign-In Authentication Card / Button on Start Screen
                    if (currentUser != null) {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_signed_in_card"),
                            shape = RoundedCornerShape(22.dp),
                            fillColor = Color(0x5217281F),
                            borderColor = NexSuccess.copy(alpha = 0.65f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AsyncImage(
                                    model = currentUser.photoUrl ?: R.drawable.img_avatar_user_1796575701205,
                                    placeholder = painterResource(id = R.drawable.img_avatar_user_1796575701205),
                                    error = painterResource(id = R.drawable.img_avatar_user_1796575701205),
                                    contentDescription = currentUser.displayName ?: "Google user",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, NexSuccess, CircleShape)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentUser.displayName?.takeIf { it.isNotBlank() } ?: "Google Account",
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = currentUser.email ?: strings.signedInVerified,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NexSuccess,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = strings.signedInVerified,
                                    tint = NexSuccess,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    } else {
                        Surface(
                            onClick = onGoogleSignInClick,
                            enabled = !isAuthLoading,
                            shape = RoundedCornerShape(28.dp),
                            color = Color(0xF5FFFFFF),
                            border = BorderStroke(
                                1.dp,
                                Brush.horizontalGradient(
                                    colors = listOf(Color.White, Color(0xFFD8E4FF), Color.White)
                                )
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("onboarding_google_signin_btn")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (isAuthLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.2.dp,
                                        color = Color(0xFF1F2937)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = strings.signingIn,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = Color(0xFF111827)
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_google_g),
                                        contentDescription = "Google",
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = strings.signInWithGoogle,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = Color(0xFF111827)
                                    )
                                }
                            }
                        }
                    }

                    if (!authError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0x66441515),
                            border = BorderStroke(1.dp, NexError.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = authError,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFFD4D4),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    // Bottom Continue Glass Capsule with Glowing Animated Orb & >> Chevrons
                    Surface(
                        shape = RoundedCornerShape(34.dp),
                        color = Color(0x82140D11),
                        border = BorderStroke(
                            1.2.dp,
                            Brush.horizontalGradient(
                                colors = listOf(
                                    NexWarmGold.copy(alpha = 0.78f),
                                    Color.White.copy(alpha = 0.34f),
                                    NexEmberOrange.copy(alpha = 0.65f)
                                )
                            )
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .clip(RoundedCornerShape(34.dp))
                            .clickable(onClick = onContinue)
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        if (dragOffset.value > 110f) {
                                            onContinue()
                                        } else {
                                            scope.launch { dragOffset.animateTo(0f, tween(220)) }
                                        }
                                    },
                                    onHorizontalDrag = { _, dragAmount ->
                                        val next = (dragOffset.value + dragAmount).coerceIn(0f, 180f)
                                        scope.launch { dragOffset.snapTo(next) }
                                    }
                                )
                            }
                            .testTag("onboarding_continue_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.08f),
                                            Color.Transparent
                                        )
                                    )
                                )
                                .padding(horizontal = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            // Left Glowing Animated Amber/Ember Orb Arrow
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .offset { IntOffset(dragOffset.value.roundToInt(), 0) }
                                    .size(50.dp)
                                    .graphicsLayer {
                                        scaleX = orbGlow
                                        scaleY = orbGlow
                                    }
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                Color(0xFFFFCA80),
                                                NexWarmGold,
                                                Color(0xFFC75218),
                                                Color(0xFF281008)
                                            )
                                        )
                                    )
                                    .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = strings.continueLabel,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            // Centered Continue Label
                            Text(
                                text = if (currentUser != null) strings.continueAsUser else strings.continueLabel,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                ),
                                color = Color.White
                            )

                            // Right Animated Double Chevron >>
                            Icon(
                                imageVector = Icons.Rounded.KeyboardDoubleArrowRight,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = chevronAlpha),
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 14.dp)
                                    .size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}
