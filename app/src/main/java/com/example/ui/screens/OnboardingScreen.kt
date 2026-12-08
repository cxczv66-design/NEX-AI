package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.ClonAiLogoMark
import com.example.ui.components.ClonAiWordmark
import com.example.ui.components.ClonWaveBackground
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNexColors
import com.example.ui.theme.NexError
import com.example.ui.theme.NexSuccess
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.google.firebase.auth.FirebaseUser

@Composable
fun OnboardingScreen(
    currentUser: FirebaseUser?,
    isAuthLoading: Boolean,
    authError: String?,
    onGoogleSignInClick: () -> Unit,
    onEmailSignInClick: (String, String) -> Unit = { _, _ -> },
    onEmailSignUpClick: (String, String, String) -> Unit = { _, _, _ -> },
    onForgotPasswordClick: (String) -> Unit = {},
    onContinue: () -> Unit
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current

    var isSignUpMode by remember { mutableStateOf(false) }
    var showSwitchForm by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    ClonWaveBackground(modifier = Modifier.testTag("clon_auth_screen")) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 26.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(14.dp))

                ClonAiLogoMark(size = 80.dp, glowEnabled = true)
                Spacer(Modifier.height(10.dp))
                ClonAiWordmark(fontSize = 34.sp)

                Spacer(Modifier.height(22.dp))

                Text(
                    text = if (isSignUpMode) strings.createYourAccount else strings.welcomeBack,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = PlayfairDisplayFontFamily,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = nexColors.textPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isSignUpMode) strings.signUpToContinue else strings.signInToContinue,
                    style = MaterialTheme.typography.bodyMedium,
                    color = nexColors.textSecondary
                )

                Spacer(Modifier.height(26.dp))

                AnimatedVisibility(visible = isSignUpMode, enter = fadeIn()) {
                    Column {
                        ClonAuthPillField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            placeholder = strings.displayNameHint,
                            icon = Icons.Outlined.Person,
                            keyboardType = KeyboardType.Text,
                            testTag = "auth_name_input"
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }

                ClonAuthPillField(
                    value = email,
                    onValueChange = { email = it },
                    placeholder = strings.emailHint,
                    icon = Icons.Outlined.Email,
                    keyboardType = KeyboardType.Email,
                    testTag = "auth_email_input"
                )

                Spacer(Modifier.height(12.dp))

                ClonAuthPillField(
                    value = password,
                    onValueChange = { password = it },
                    placeholder = strings.passwordHint,
                    icon = Icons.Outlined.Lock,
                    keyboardType = KeyboardType.Password,
                    isPassword = true,
                    passwordVisible = passwordVisible,
                    onTogglePasswordVisible = { passwordVisible = !passwordVisible },
                    testTag = "auth_password_input"
                )

                if (!isSignUpMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, end = 4.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            text = strings.forgotPassword,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = nexColors.accentPreset.primary,
                            modifier = Modifier
                                .clickable { onForgotPasswordClick(email) }
                                .padding(vertical = 4.dp, horizontal = 4.dp)
                                .testTag("auth_forgot_password_btn")
                        )
                    }
                }

                if (!authError.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NexError.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, NexError.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = authError,
                            style = MaterialTheme.typography.bodySmall,
                            color = NexError,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                if (currentUser != null && !showSwitchForm) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = NexSuccess.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, NexSuccess.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${strings.signedInVerified}: ${currentUser.email ?: currentUser.displayName.orEmpty()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = NexSuccess,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onContinue,
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = nexColors.accentPreset.primary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("onboarding_continue_btn")
                    ) {
                        Text(
                            text = strings.continueAsUser,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = { showSwitchForm = true },
                        modifier = Modifier.testTag("auth_switch_account_btn")
                    ) {
                        Text(
                            text = "Switch or use another account",
                            style = MaterialTheme.typography.bodyMedium,
                            color = nexColors.accentPreset.primary
                        )
                    }
                } else {
                    Button(
                        onClick = {
                            if (isSignUpMode) {
                                onEmailSignUpClick(fullName, email, password)
                            } else {
                                onEmailSignInClick(email, password)
                            }
                        },
                        enabled = !isAuthLoading,
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = nexColors.accentPreset.primary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("auth_primary_submit_btn")
                    ) {
                        if (isAuthLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.2.dp,
                                color = Color.White
                            )
                        } else {
                            Text(
                                text = if (isSignUpMode) strings.signUpLabel else strings.signInLabel,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = nexColors.glassBorderSubtle
                        )
                        Text(
                            text = strings.orLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = nexColors.textMuted
                        )
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = nexColors.glassBorderSubtle
                        )
                    }

                    Spacer(Modifier.height(20.dp))

                    Surface(
                        onClick = onGoogleSignInClick,
                        enabled = !isAuthLoading,
                        shape = RoundedCornerShape(28.dp),
                        color = nexColors.glassFill,
                        border = BorderStroke(1.dp, nexColors.glassBorderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("onboarding_google_signin_btn")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_google_g),
                                contentDescription = "Google",
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = strings.continueWithGoogle,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = nexColors.textPrimary
                            )
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (isSignUpMode) strings.alreadyHaveAccount else strings.dontHaveAccount,
                            style = MaterialTheme.typography.bodyMedium,
                            color = nexColors.textSecondary
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (isSignUpMode) strings.signInLabel else strings.signUpLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = nexColors.accentPreset.primary,
                            modifier = Modifier
                                .clickable { isSignUpMode = !isSignUpMode }
                                .padding(vertical = 4.dp, horizontal = 4.dp)
                                .testTag("auth_mode_toggle_btn")
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    TextButton(
                        onClick = onContinue,
                        modifier = Modifier.testTag("onboarding_skip_btn")
                    ) {
                        Text(
                            text = strings.continueAsGuest,
                            style = MaterialTheme.typography.bodySmall,
                            color = nexColors.textMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClonAuthPillField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: ImageVector,
    keyboardType: KeyboardType,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePasswordVisible: (() -> Unit)? = null,
    testTag: String = ""
) {
    val nexColors = LocalNexColors.current
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = nexColors.glassFill,
        border = BorderStroke(1.dp, nexColors.glassBorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = nexColors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = nexColors.textMuted
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = nexColors.textPrimary),
                    cursorBrush = SolidColor(nexColors.accentPreset.primary),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    visualTransformation = if (isPassword && !passwordVisible) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
                )
            }
            if (isPassword && onTogglePasswordVisible != null) {
                IconButton(
                    onClick = onTogglePasswordVisible,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = "Toggle password visibility",
                        tint = nexColors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
