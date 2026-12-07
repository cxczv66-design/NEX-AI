package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.VerifiedUser
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.UserMemoryCodec
import com.example.data.local.SavedResponseEntity
import com.example.data.prefs.UserPreferences
import com.example.ui.components.DashboardAmbientBackground
import com.example.ui.components.GlassCard
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNexColors
import com.example.ui.theme.NexEmberOrange
import com.example.ui.theme.NexError
import com.example.ui.theme.NexSuccess
import com.example.ui.theme.NexWarmGold
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun ProfileSettingsScreen(
    preferences: UserPreferences,
    currentUser: FirebaseUser?,
    isAuthLoading: Boolean,
    authError: String?,
    savedResponses: List<SavedResponseEntity>,
    onUpdateProfile: (String, String) -> Unit,
    onGoogleSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetChatParams: (Float, Int, Boolean) -> Unit,
    onSetPrivacy: (Boolean, Boolean, Boolean) -> Unit,
    onOpenProvidersSettings: () -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onExportJson: suspend () -> String,
    onClearHistory: () -> Unit,
    onSetCustomInstructions: (String) -> Unit = {},
    onAddMemoryFact: (String) -> Unit = {},
    onRemoveMemoryFact: (String) -> Unit = {},
    onClearMemories: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showEditProfile by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showInstructionsDialog by remember { mutableStateOf(false) }
    var showAddMemoryDialog by remember { mutableStateOf(false) }
    var editName by remember(preferences.userName) { mutableStateOf(preferences.userName) }
    var editEmail by remember(preferences.userEmail) { mutableStateOf(preferences.userEmail) }
    var instructionsDraft by remember(preferences.customInstructions) { mutableStateOf(preferences.customInstructions) }
    var newMemoryDraft by remember { mutableStateOf("") }
    var temperature by remember(preferences.temperature) { mutableStateOf(preferences.temperature) }
    val memoryItems = remember(preferences.memoryItemsJson) {
        UserMemoryCodec.decode(preferences.memoryItemsJson).reversed()
    }

    DashboardAmbientBackground(modifier = modifier) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = 88.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = strings.profileTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = nexColors.textPrimary
                )
            }

            // Account Profile Card (Google Sign-In Integrated)
            item {
                val displayName = currentUser?.displayName?.takeIf { it.isNotBlank() } ?: preferences.userName
                val displayEmail = currentUser?.email?.takeIf { it.isNotBlank() } ?: preferences.userEmail
                val photoModel: Any = currentUser?.photoUrl
                    ?: preferences.userPhotoUrl.takeIf { it.isNotBlank() }
                    ?: R.drawable.img_avatar_user_1796575701205

                GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            AsyncImage(
                                model = photoModel,
                                placeholder = painterResource(id = R.drawable.img_avatar_user_1796575701205),
                                error = painterResource(id = R.drawable.img_avatar_user_1796575701205),
                                contentDescription = displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, if (currentUser != null) NexSuccess else NexWarmGold, CircleShape)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(displayName, style = MaterialTheme.typography.titleLarge, color = nexColors.textPrimary)
                                    if (currentUser != null) {
                                        Icon(
                                            imageVector = Icons.Rounded.VerifiedUser,
                                            contentDescription = strings.signedInVerified,
                                            tint = NexSuccess,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(displayEmail, style = MaterialTheme.typography.bodySmall, color = nexColors.textSecondary)
                                Text(
                                    text = "Default: ${preferences.defaultProviderId.uppercase()} • ${preferences.defaultModelId}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexWarmGold
                                )
                            }
                            IconButton(onClick = { showEditProfile = true }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit profile", tint = nexColors.textPrimary)
                            }
                        }

                        if (currentUser != null) {
                            OutlinedButton(
                                onClick = onSignOutClick,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, NexError.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_signout_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = NexError, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.signOut, color = NexError, fontSize = 13.sp)
                            }
                        } else {
                            Surface(
                                onClick = onGoogleSignInClick,
                                enabled = !isAuthLoading,
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_google_signin_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_google_g),
                                        contentDescription = "Google",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = if (isAuthLoading) strings.signingIn else strings.signInWithGoogle,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFF111827)
                                    )
                                }
                            }
                            if (!authError.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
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
                        }
                    }
                }
            }

            // AI Providers Button
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_ai_providers_card"),
                    shape = RoundedCornerShape(20.dp),
                    borderColor = NexWarmGold.copy(alpha = 0.65f),
                    onClick = onOpenProvidersSettings
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Key, contentDescription = null, tint = NexWarmGold)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.aiProviders, style = MaterialTheme.typography.titleMedium, color = nexColors.textPrimary)
                            Text(strings.apiProvidersSubtitle, style = MaterialTheme.typography.bodySmall, color = nexColors.textSecondary)
                        }
                        Text("12", style = MaterialTheme.typography.titleMedium, color = NexWarmGold)
                    }
                }
            }

            // Language (English LTR / Arabic RTL) & Theme Card
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.Language, contentDescription = null, tint = NexWarmGold)
                                Text(strings.language, style = MaterialTheme.typography.titleMedium, color = nexColors.textPrimary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    onClick = { onSetLanguage("en") },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (preferences.languageCode == "en") NexEmberOrange else nexColors.glassElevated,
                                    border = BorderStroke(1.dp, nexColors.glassBorderSubtle),
                                    modifier = Modifier.testTag("lang_en_btn")
                                ) {
                                    Text(
                                        "English",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                                Surface(
                                    onClick = { onSetLanguage("ar") },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (preferences.languageCode == "ar") NexEmberOrange else nexColors.glassElevated,
                                    border = BorderStroke(1.dp, nexColors.glassBorderSubtle),
                                    modifier = Modifier.testTag("lang_ar_btn")
                                ) {
                                    Text(
                                        "العربية",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = NexWarmGold)
                                Text(strings.darkTheme, style = MaterialTheme.typography.titleMedium, color = nexColors.textPrimary)
                            }
                            Switch(
                                checked = preferences.isDarkTheme,
                                onCheckedChange = onSetDarkTheme,
                                modifier = Modifier.testTag("theme_toggle")
                            )
                        }
                    }
                }
            }

            // Chat & Privacy Preferences
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Chat & Privacy Controls", style = MaterialTheme.typography.titleMedium, color = nexColors.textPrimary)

                        Column {
                            Text(
                                "Creativity (Temperature): ${((temperature * 10).roundToInt() / 10f)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = nexColors.textSecondary
                            )
                            Slider(
                                value = temperature,
                                onValueChange = { temperature = it },
                                onValueChangeFinished = {
                                    onSetChatParams(temperature, preferences.maxTokens, preferences.streamResponses)
                                },
                                valueRange = 0f..1.5f
                            )
                        }

                        ToggleRow(
                            label = "Stream Responses Live",
                            icon = Icons.Rounded.Memory,
                            checked = preferences.streamResponses,
                            onCheckedChange = {
                                onSetChatParams(preferences.temperature, preferences.maxTokens, it)
                            }
                        )
                        ToggleRow(
                            label = "Conversation Context Memory",
                            icon = Icons.Rounded.Memory,
                            checked = preferences.memoryEnabled,
                            onCheckedChange = {
                                onSetPrivacy(preferences.saveConversationHistory, it, preferences.notificationsEnabled)
                            }
                        )
                        ToggleRow(
                            label = "Notifications",
                            icon = Icons.Rounded.Notifications,
                            checked = preferences.notificationsEnabled,
                            onCheckedChange = {
                                onSetPrivacy(preferences.saveConversationHistory, preferences.memoryEnabled, it)
                            }
                        )
                    }
                }
            }

            // Custom Instructions & Cross-Chat Memory Card
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, tint = NexWarmGold, modifier = Modifier.size(18.dp))
                                Text(strings.customInstructionsTitle, style = MaterialTheme.typography.titleMedium, color = nexColors.textPrimary)
                            }
                            TextButton(
                                onClick = {
                                    instructionsDraft = preferences.customInstructions
                                    showInstructionsDialog = true
                                },
                                modifier = Modifier.testTag("edit_custom_instructions_btn")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, tint = NexWarmGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.editMessage, color = NexWarmGold, fontSize = 12.sp)
                            }
                        }
                        Text(
                            text = preferences.customInstructions.ifBlank { strings.customInstructionsHint },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (preferences.customInstructions.isBlank()) nexColors.textMuted else nexColors.textSecondary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(Modifier.height(2.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Psychology, contentDescription = null, tint = NexWarmGold, modifier = Modifier.size(18.dp))
                                Column {
                                    Text(
                                        text = "${strings.savedMemoriesTitle} (${memoryItems.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = nexColors.textPrimary
                                    )
                                    Text(
                                        text = strings.savedMemoriesSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = nexColors.textSecondary,
                                        maxLines = 2
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = {
                                        newMemoryDraft = ""
                                        showAddMemoryDialog = true
                                    },
                                    modifier = Modifier.testTag("add_memory_btn")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = NexWarmGold, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text(strings.addMemoryLabel, color = NexWarmGold, fontSize = 12.sp)
                                }
                                if (memoryItems.isNotEmpty()) {
                                    TextButton(
                                        onClick = onClearMemories,
                                        modifier = Modifier.testTag("clear_memories_btn")
                                    ) {
                                        Text(strings.clearMemoriesLabel, color = NexError, fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        if (memoryItems.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                memoryItems.take(8).forEach { mem ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (nexColors.isDark) Color(0x28FFFFFF) else Color(0x12000000),
                                        border = BorderStroke(0.8.dp, nexColors.glassBorderSubtle)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 12.dp, top = 7.dp, bottom = 7.dp, end = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = mem.fact,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = nexColors.textPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = { onRemoveMemoryFact(mem.id) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = strings.delete,
                                                    tint = nexColors.textMuted,
                                                    modifier = Modifier.size(15.dp)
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

            // Data Export & Clear History
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val json = onExportJson()
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, "Nex AI Backup")
                                    putExtra(Intent.EXTRA_TEXT, json)
                                }
                                context.startActivity(Intent.createChooser(intent, "Export Nex AI Data"))
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.exportData, fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = { showClearConfirm = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = NexError, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.clearHistory, fontSize = 12.sp, color = NexError)
                    }
                }
            }

            // Saved Responses Bookmarks
            if (savedResponses.isNotEmpty()) {
                item {
                    Text(strings.savedResponses, style = MaterialTheme.typography.titleMedium, color = nexColors.textPrimary)
                }
                items(savedResponses, key = { it.id }) { item ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = NexWarmGold)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.labelLarge, color = nexColors.textPrimary)
                                Text(
                                    item.content,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = nexColors.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onDeleteBookmark(item.id) }) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = "Delete bookmark", tint = NexError)
                            }
                        }
                    }
                }
            }

            // App Version Footer
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.nex_ai_launcher_fg),
                        contentDescription = "Nex AI Logo",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Text("Nex AI • v1.0.0", style = MaterialTheme.typography.labelMedium, color = nexColors.textMuted)
                    Text("12 AI Providers • Hardware Keystore AES-256-GCM", style = MaterialTheme.typography.bodySmall, color = nexColors.textMuted)
                }
            }
        }
    }

    if (showEditProfile) {
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            containerColor = Color(0xFF181412),
            titleContentColor = Color.White,
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Display Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editEmail,
                        onValueChange = { editEmail = it },
                        label = { Text("Email") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(editName, editEmail)
                        showEditProfile = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NexEmberOrange)
                ) {
                    Text(strings.saveKey)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfile = false }) { Text(strings.back, color = Color.White) }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = Color(0xFF181412),
            titleContentColor = Color.White,
            title = { Text(strings.clearHistory) },
            text = { Text("Delete all local conversations and message history?", color = Color(0xFFD5CFC9)) },
            confirmButton = {
                TextButton(onClick = {
                    onClearHistory()
                    showClearConfirm = false
                }) { Text(strings.delete, color = NexError) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text(strings.back, color = Color.White) }
            }
        )
    }

    if (showInstructionsDialog) {
        AlertDialog(
            onDismissRequest = { showInstructionsDialog = false },
            containerColor = Color(0xFF181412),
            titleContentColor = Color.White,
            title = { Text(strings.customInstructionsTitle) },
            text = {
                OutlinedTextField(
                    value = instructionsDraft,
                    onValueChange = { instructionsDraft = it },
                    placeholder = { Text(strings.customInstructionsHint) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_instructions_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetCustomInstructions(instructionsDraft)
                        showInstructionsDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NexEmberOrange)
                ) {
                    Text(strings.saveKey)
                }
            },
            dismissButton = {
                TextButton(onClick = { showInstructionsDialog = false }) { Text(strings.cancelAction, color = Color.White) }
            }
        )
    }

    if (showAddMemoryDialog) {
        AlertDialog(
            onDismissRequest = { showAddMemoryDialog = false },
            containerColor = Color(0xFF181412),
            titleContentColor = Color.White,
            title = { Text(strings.addMemoryLabel) },
            text = {
                OutlinedTextField(
                    value = newMemoryDraft,
                    onValueChange = { newMemoryDraft = it },
                    placeholder = { Text(strings.savedMemoriesSubtitle) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_memory_input")
                )
            },
            confirmButton = {
                Button(
                    enabled = newMemoryDraft.isNotBlank(),
                    onClick = {
                        onAddMemoryFact(newMemoryDraft)
                        showAddMemoryDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NexEmberOrange)
                ) {
                    Text(strings.saveKey)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddMemoryDialog = false }) { Text(strings.cancelAction, color = Color.White) }
            }
        )
    }
}

@Composable
private fun ToggleRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val nexColors = LocalNexColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, tint = NexWarmGold, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = nexColors.textPrimary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
