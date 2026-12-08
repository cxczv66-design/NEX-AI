package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.prefs.UserPreferences
import com.example.ui.components.ClonWaveBackground
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNexColors
import com.google.firebase.auth.FirebaseUser

@Composable
fun ProfileSettingsScreen(
    preferences: UserPreferences,
    currentUser: FirebaseUser?,
    isAuthLoading: Boolean,
    authError: String?,
    onClose: () -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onGoogleSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onOpenAuthScreen: () -> Unit,
    onOpenProvidersSettings: () -> Unit,
    onOpenDataControls: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current
    val accent = nexColors.accentPreset.primary

    var showManageAccountDialog by remember { mutableStateOf(false) }
    var showLinkedAccountsDialog by remember { mutableStateOf(false) }
    var editName by remember(preferences.userName) { mutableStateOf(preferences.userName) }
    var editEmail by remember(preferences.userEmail) { mutableStateOf(preferences.userEmail) }

    val displayName = currentUser?.displayName?.takeIf { it.isNotBlank() } ?: preferences.userName
    val displayEmail = currentUser?.email?.takeIf { it.isNotBlank() } ?: preferences.userEmail
    val photoUrl = currentUser?.photoUrl?.toString()?.takeIf { it.isNotBlank() }
        ?: preferences.userPhotoUrl.takeIf { it.isNotBlank() }

    ClonWaveBackground(modifier = modifier.testTag("account_screen")) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ClonSettingsCloseHeader(
                title = strings.accountTitle,
                onClose = onClose,
                closeTestTag = "account_close_btn"
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(CircleShape)
                                .background(nexColors.peachCircle),
                            contentAlignment = Alignment.Center
                        ) {
                            if (photoUrl != null) {
                                AsyncImage(
                                    model = photoUrl,
                                    contentDescription = displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.PersonOutline,
                                    contentDescription = displayName,
                                    tint = nexColors.textPrimary,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = nexColors.textPrimary
                        )
                        Text(
                            text = displayEmail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = nexColors.textSecondary
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }

                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.ManageAccounts,
                        label = "Manage Account",
                        onClick = {
                            editName = displayName
                            editEmail = displayEmail
                            showManageAccountDialog = true
                        },
                        testTag = "account_manage_row"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.SwapHoriz,
                        label = "Switch Account",
                        onClick = onOpenAuthScreen,
                        testTag = "account_switch_row"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.Link,
                        label = "Linked Accounts",
                        trailingText = if (currentUser != null) "Google" else "Guest",
                        onClick = { showLinkedAccountsDialog = true },
                        testTag = "account_linked_row"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.Shield,
                        label = "Privacy & Security",
                        onClick = onOpenDataControls,
                        testTag = "account_privacy_row"
                    )
                }
            }

            // Bottom rounded Log out / Sign in card matching Reference Image 14
            Surface(
                onClick = {
                    if (currentUser != null) onSignOutClick() else onOpenAuthScreen()
                },
                shape = RoundedCornerShape(18.dp),
                color = nexColors.peachCircle.copy(alpha = if (nexColors.isDark) 0.55f else 0.72f),
                border = BorderStroke(0.6.dp, nexColors.glassBorderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 18.dp)
                    .height(54.dp)
                    .testTag("profile_signout_btn")
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = strings.logOutLabel,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = if (currentUser != null) strings.logOutLabel else strings.signInLabel,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = accent
                    )
                }
            }
        }
    }

    if (showManageAccountDialog) {
        AlertDialog(
            onDismissRequest = { showManageAccountDialog = false },
            containerColor = nexColors.glassFill,
            titleContentColor = nexColors.textPrimary,
            title = { Text("Manage Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text(strings.displayNameHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editEmail,
                        onValueChange = { editEmail = it },
                        label = { Text(strings.emailHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(editName, editEmail)
                        showManageAccountDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White)
                ) { Text(strings.saveKey) }
            },
            dismissButton = {
                TextButton(onClick = { showManageAccountDialog = false }) {
                    Text(strings.cancelAction, color = nexColors.textSecondary)
                }
            }
        )
    }

    if (showLinkedAccountsDialog) {
        AlertDialog(
            onDismissRequest = { showLinkedAccountsDialog = false },
            containerColor = nexColors.glassFill,
            titleContentColor = nexColors.textPrimary,
            title = { Text("Linked Accounts") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (currentUser != null) {
                            "Signed in as ${currentUser.email ?: displayName}"
                        } else {
                            "Not linked to a Google or Firebase account yet."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = nexColors.textSecondary
                    )
                    if (!authError.isNullOrBlank()) {
                        Text(
                            text = authError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (currentUser == null) {
                        Button(
                            onClick = {
                                showLinkedAccountsDialog = false
                                onGoogleSignInClick()
                            },
                            enabled = !isAuthLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.continueWithGoogle)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            showLinkedAccountsDialog = false
                            onOpenProvidersSettings()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${strings.aiProviders} (12)")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showLinkedAccountsDialog = false }) {
                    Text(strings.cancelAction, color = nexColors.textSecondary)
                }
            }
        )
    }
}
