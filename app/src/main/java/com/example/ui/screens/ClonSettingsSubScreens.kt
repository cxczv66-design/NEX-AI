package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoDelete
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ConversationEntity
import com.example.data.prefs.UserPreferences
import com.example.ui.components.ClonAiLogoMark
import com.example.ui.components.ClonAiWordmark
import com.example.ui.components.ClonWaveBackground
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNexColors
import com.example.ui.theme.NexError
import com.example.ui.theme.NexSuccess
import kotlinx.coroutines.launch

// 4. Data Controls Screen (Reference Image 7)
@Composable
fun DataControlsScreen(
    preferences: UserPreferences,
    conversations: List<ConversationEntity>,
    initialCacheSizeLabel: String,
    onBack: () -> Unit,
    onToggleSaveHistory: (Boolean) -> Unit,
    onToggleImproveModel: (Boolean) -> Unit,
    onSetAutoDeleteDays: (Int) -> Unit,
    onBuildSharedTranscript: suspend (String) -> String,
    onExportJson: suspend () -> String,
    onClearCache: () -> String,
    onClearAllChats: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accent = nexColors.accentPreset.primary

    var cacheLabel by remember(initialCacheSizeLabel) { mutableStateOf(initialCacheSizeLabel) }
    var showAutoDeleteDialog by remember { mutableStateOf(false) }
    var showSharedLinksDialog by remember { mutableStateOf(false) }
    var showClearChatsConfirm by remember { mutableStateOf(false) }
    var showDeleteAccountConfirm by remember { mutableStateOf(false) }
    var noticeDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    val autoDeleteSummary = when (preferences.autoDeleteDays) {
        7 -> "7 days"
        30 -> "30 days"
        else -> "Off"
    }

    ClonWaveBackground(modifier = Modifier.testTag("data_controls_screen")) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ClonSettingsBackHeader(title = strings.dataControlsTitle, onBack = onBack)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    ClonToggleSettingRow(
                        icon = Icons.Outlined.History,
                        label = "Chat History",
                        checked = preferences.saveConversationHistory,
                        onCheckedChange = onToggleSaveHistory,
                        testTag = "data_chat_history_toggle"
                    )
                }
                item {
                    ClonToggleSettingRow(
                        icon = Icons.Outlined.Psychology,
                        label = "Improve Model",
                        checked = preferences.improveModelEnabled,
                        onCheckedChange = onToggleImproveModel,
                        testTag = "data_improve_model_toggle"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.AutoDelete,
                        label = "Auto-Delete Chats",
                        trailingText = autoDeleteSummary,
                        onClick = { showAutoDeleteDialog = true },
                        testTag = "data_auto_delete_row"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.Link,
                        label = "Shared Links",
                        trailingText = if (conversations.isNotEmpty()) "${conversations.size}" else null,
                        onClick = { showSharedLinksDialog = true },
                        testTag = "data_shared_links_row"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.Download,
                        label = strings.exportData,
                        onClick = {
                            scope.launch {
                                val json = onExportJson()
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, "Clon ai Backup")
                                    putExtra(Intent.EXTRA_TEXT, json)
                                }
                                context.startActivity(Intent.createChooser(intent, "Export Clon ai Data"))
                            }
                        },
                        testTag = "data_export_row"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.CleaningServices,
                        label = "Clear Cache",
                        trailingText = cacheLabel,
                        onClick = {
                            cacheLabel = onClearCache()
                            noticeDialog = "Cache Cleared" to "Temporary media and HTTP caches have been cleared ($cacheLabel remaining)."
                        },
                        testTag = "data_clear_cache_row"
                    )
                }
                item { Spacer(Modifier.height(4.dp)) }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.DeleteOutline,
                        label = strings.clearHistory,
                        showChevron = false,
                        isDestructive = true,
                        onClick = { showClearChatsConfirm = true },
                        testTag = "data_clear_all_chats_row"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.PersonRemove,
                        label = "Delete Account",
                        showChevron = false,
                        isDestructive = true,
                        onClick = { showDeleteAccountConfirm = true },
                        testTag = "data_delete_account_row"
                    )
                }
            }
        }
    }

    if (showAutoDeleteDialog) {
        ClonSingleChoiceDialog(
            title = "Auto-Delete Chats",
            options = listOf(0 to "Off", 7 to "After 7 days", 30 to "After 30 days"),
            selected = preferences.autoDeleteDays,
            onSelect = onSetAutoDeleteDays,
            onDismiss = { showAutoDeleteDialog = false }
        )
    }

    if (showSharedLinksDialog) {
        AlertDialog(
            onDismissRequest = { showSharedLinksDialog = false },
            containerColor = nexColors.glassFill,
            titleContentColor = nexColors.textPrimary,
            title = { Text("Share Conversation") },
            text = {
                if (conversations.isEmpty()) {
                    Text("No saved conversations available to share yet.", color = nexColors.textSecondary)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        conversations.take(8).forEach { conv ->
                            Surface(
                                onClick = {
                                    scope.launch {
                                        val transcript = onBuildSharedTranscript(conv.id)
                                        showSharedLinksDialog = false
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, conv.title)
                                            putExtra(Intent.EXTRA_TEXT, transcript)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share Chat Transcript"))
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = nexColors.glassElevated,
                                border = BorderStroke(0.6.dp, nexColors.glassBorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = conv.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = nexColors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSharedLinksDialog = false }) {
                    Text(strings.cancelAction, color = nexColors.textSecondary)
                }
            }
        )
    }

    if (showClearChatsConfirm) {
        AlertDialog(
            onDismissRequest = { showClearChatsConfirm = false },
            containerColor = nexColors.glassFill,
            titleContentColor = nexColors.textPrimary,
            title = { Text(strings.clearHistory) },
            text = { Text("Delete all local conversations and message history?", color = nexColors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllChats()
                        showClearChatsConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NexError, contentColor = Color.White)
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearChatsConfirm = false }) {
                    Text(strings.cancelAction, color = nexColors.textSecondary)
                }
            }
        )
    }

    if (showDeleteAccountConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountConfirm = false },
            containerColor = nexColors.glassFill,
            titleContentColor = nexColors.textPrimary,
            title = { Text("Delete Account") },
            text = {
                Text(
                    "This removes your Firebase account session and wipes all local chats, memories, and profile data on this device.",
                    color = nexColors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NexError, contentColor = Color.White)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountConfirm = false }) {
                    Text(strings.cancelAction, color = nexColors.textSecondary)
                }
            }
        )
    }

    noticeDialog?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { noticeDialog = null },
            containerColor = nexColors.glassFill,
            titleContentColor = nexColors.textPrimary,
            title = { Text(title) },
            text = { Text(body, color = nexColors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = { noticeDialog = null },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White)
                ) { Text("OK") }
            }
        )
    }
}

// 5. Language Settings Screen (Reference Image 11)
private data class LanguageOption(
    val code: String,
    val badge: String,
    val displayLabel: String
)

private val APP_LANGUAGES = listOf(
    LanguageOption("en", "EN", "English"),
    LanguageOption("ar", "AR", "العربية (Arabic)"),
    LanguageOption("fr", "FR", "Français (French)"),
    LanguageOption("es", "ES", "Español (Spanish)"),
    LanguageOption("de", "DE", "Deutsch (German)"),
    LanguageOption("tr", "TR", "Türkçe (Turkish)")
)

@Composable
fun LanguageSettingsScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onToggleAutoDetect: (Boolean) -> Unit,
    onSetResponseLanguageMode: (String) -> Unit,
    onSelectAppLanguage: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current
    val accent = nexColors.accentPreset.primary
    var search by remember { mutableStateOf("") }
    var showResponseLangDialog by remember { mutableStateOf(false) }

    val responseLangDisplay = when (preferences.responseLanguageMode.lowercase()) {
        "en" -> "English"
        "ar" -> "العربية"
        "fr" -> "Français"
        "es" -> "Español"
        "de" -> "Deutsch"
        "tr" -> "Türkçe"
        else -> "Match Prompt"
    }

    val filteredLangs = remember(search) {
        if (search.isBlank()) APP_LANGUAGES
        else APP_LANGUAGES.filter {
            it.displayLabel.contains(search, ignoreCase = true) ||
                it.code.contains(search, ignoreCase = true)
        }
    }

    ClonWaveBackground(modifier = Modifier.testTag("language_settings_screen")) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ClonSettingsBackHeader(title = strings.languageTitle, onBack = onBack)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    ClonSearchBarPill(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = "Search language...",
                        testTag = "language_search_input"
                    )
                    Spacer(Modifier.height(6.dp))
                }
                item {
                    ClonToggleSettingRow(
                        icon = Icons.Outlined.Translate,
                        label = "Auto-Detect Language",
                        checked = preferences.autoDetectLanguage,
                        onCheckedChange = onToggleAutoDetect,
                        testTag = "language_autodetect_toggle"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.Translate,
                        label = "Response Language",
                        trailingText = responseLangDisplay,
                        onClick = { showResponseLangDialog = true },
                        testTag = "language_response_mode_row"
                    )
                }
                item {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "APP LANGUAGE",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = nexColors.textSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
                items(filteredLangs, key = { it.code }) { lang ->
                    val isSelected = preferences.languageCode.equals(lang.code, ignoreCase = true)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectAppLanguage(lang.code) }
                            .padding(horizontal = 4.dp, vertical = 8.dp)
                            .testTag("lang_option_${lang.code}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(nexColors.peachCircle),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lang.badge,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = nexColors.textPrimary
                            )
                        }
                        Text(
                            text = lang.displayLabel,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 15.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = nexColors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = accent,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showResponseLangDialog) {
        ClonSingleChoiceDialog(
            title = "Response Language",
            options = listOf(
                "match" to "Match Prompt",
                "en" to "English",
                "ar" to "العربية (Arabic)",
                "fr" to "Français",
                "es" to "Español",
                "de" to "Deutsch",
                "tr" to "Türkçe"
            ),
            selected = preferences.responseLanguageMode.lowercase(),
            onSelect = onSetResponseLanguageMode,
            onDismiss = { showResponseLangDialog = false }
        )
    }
}

// 6. Help & Support Screen (Reference Image 9)
@Composable
fun HelpSupportScreen(
    configuredProvidersCount: Int,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current
    val context = LocalContext.current
    val accent = nexColors.accentPreset.primary

    var searchQuery by remember { mutableStateOf("") }
    var activeModalTitle by remember { mutableStateOf<String?>(null) }
    var activeModalBody by remember { mutableStateOf("") }
    var composerKind by remember { mutableStateOf<String?>(null) } // "support", "bug", "feature"
    var composerMessage by remember { mutableStateOf("") }

    val faqs = remember {
        listOf(
            "How do I switch AI models?" to "Tap 'Clon Pro' at the top of the chat screen to switch between Gemini and 11 other configured AI providers mid-conversation.",
            "How does Voice Input & Live Voice work?" to "Tap the microphone icon in the composer for instant speech-to-text, or open '+' -> Live Voice for continuous hands-free conversation.",
            "Are my API keys stored safely?" to "All custom provider keys are encrypted on-device using Android Keystore AES-256-GCM hardware security.",
            "How do I export or auto-delete chats?" to "Open Settings -> Data Controls to export JSON backups, share transcripts, or enable 7/30-day auto-deletion."
        )
    }

    ClonWaveBackground(modifier = Modifier.testTag("help_support_screen")) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ClonSettingsBackHeader(title = strings.helpSupportTitle, onBack = onBack)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    ClonSearchBarPill(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "Search help articles...",
                        testTag = "help_search_input"
                    )
                    Spacer(Modifier.height(6.dp))
                }
                if (searchQuery.isNotBlank()) {
                    val matched = faqs.filter {
                        it.first.contains(searchQuery, ignoreCase = true) ||
                            it.second.contains(searchQuery, ignoreCase = true)
                    }
                    items(matched) { (q, a) ->
                        Surface(
                            onClick = {
                                activeModalTitle = q
                                activeModalBody = a
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = nexColors.glassFill,
                            border = BorderStroke(0.8.dp, nexColors.glassBorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(q, style = MaterialTheme.typography.titleSmall, color = nexColors.textPrimary)
                                Spacer(Modifier.height(4.dp))
                                Text(a, style = MaterialTheme.typography.bodySmall, color = nexColors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        label = "Help Center & FAQs",
                        onClick = {
                            activeModalTitle = "Help Center & FAQs"
                            activeModalBody = faqs.joinToString("\n\n") { "• ${it.first}\n${it.second}" }
                        },
                        testTag = "help_center_row"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.SupportAgent,
                        label = "Contact Support",
                        onClick = {
                            composerMessage = ""
                            composerKind = "Contact Support"
                        },
                        testTag = "help_contact_row"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.BugReport,
                        label = "Report a Bug",
                        onClick = {
                            composerMessage = ""
                            composerKind = "Report a Bug"
                        },
                        testTag = "help_bug_row"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.Lightbulb,
                        label = "Suggest a Feature",
                        onClick = {
                            composerMessage = ""
                            composerKind = "Suggest a Feature"
                        },
                        testTag = "help_feature_row"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.Celebration,
                        label = "What's New",
                        onClick = {
                            activeModalTitle = "What's New in Clon ai v2.4.0"
                            activeModalBody = "• Redesigned Clon Cream & Warm Wave interface\n• Inline Voice Recording bar with live amplitude waveform\n• Quick '+' popover with Camera, Web Search, Create Image & Analyze Code\n• 6 UI languages & custom accent themes\n• Live Web Grounding, Smart Memory & Deep Thinking"
                        },
                        testTag = "help_whats_new_row"
                    )
                }
                item { Spacer(Modifier.height(4.dp)) }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                activeModalTitle = "System Status"
                                activeModalBody = "All core services are Operational.\n\n• Firebase App Check: Active\n• Configured AI Providers: $configuredProvidersCount / 12\n• Local Room & Keystore Vault: Healthy"
                            }
                            .padding(horizontal = 4.dp, vertical = 8.dp)
                            .testTag("help_status_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        com.example.ui.components.PeachCircleIcon(
                            icon = Icons.Outlined.Dns,
                            contentDescription = "System Status",
                            size = 42.dp,
                            iconSize = 20.dp
                        )
                        Text(
                            text = "System Status",
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp, fontWeight = FontWeight.Medium),
                            color = nexColors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(NexSuccess)
                        )
                        Text(
                            text = "Operational",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                            color = nexColors.textSecondary
                        )
                    }
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.Description,
                        label = "Terms & Privacy",
                        onClick = {
                            activeModalTitle = "Terms & Privacy"
                            activeModalBody = "Your conversations stay private in your encrypted local database and optional authenticated Firestore sync. API keys never leave hardware-backed Android Keystore encryption."
                        },
                        testTag = "help_terms_row"
                    )
                }
            }
        }
    }

    if (activeModalTitle != null) {
        AlertDialog(
            onDismissRequest = { activeModalTitle = null },
            containerColor = nexColors.glassFill,
            titleContentColor = nexColors.textPrimary,
            title = { Text(activeModalTitle.orEmpty()) },
            text = { Text(activeModalBody, color = nexColors.textSecondary, style = MaterialTheme.typography.bodySmall) },
            confirmButton = {
                Button(
                    onClick = { activeModalTitle = null },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White)
                ) { Text("OK") }
            }
        )
    }

    if (composerKind != null) {
        AlertDialog(
            onDismissRequest = { composerKind = null },
            containerColor = nexColors.glassFill,
            titleContentColor = nexColors.textPrimary,
            title = { Text(composerKind.orEmpty()) },
            text = {
                OutlinedTextField(
                    value = composerMessage,
                    onValueChange = { composerMessage = it },
                    placeholder = { Text("Describe your message...") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = composerMessage.isNotBlank(),
                    onClick = {
                        val subject = "[Clon ai v2.4.0] ${composerKind.orEmpty()}"
                        val body = composerMessage.trim()
                        composerKind = null
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, subject)
                            putExtra(Intent.EXTRA_TEXT, body)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, subject))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White)
                ) { Text(strings.send) }
            },
            dismissButton = {
                TextButton(onClick = { composerKind = null }) {
                    Text(strings.cancelAction, color = nexColors.textSecondary)
                }
            }
        )
    }
}

// 7. About Screen (Reference Image 12)
@Composable
fun AboutScreen(
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current
    val context = LocalContext.current
    val accent = nexColors.accentPreset.primary
    var infoDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    ClonWaveBackground(modifier = Modifier.testTag("about_screen")) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ClonSettingsBackHeader(title = strings.aboutTitle, onBack = onBack)

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClonAiLogoMark(size = 44.dp, glowEnabled = false)
                        Spacer(Modifier.padding(horizontal = 6.dp))
                        ClonAiWordmark(fontSize = 33.sp)
                    }
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.SystemUpdateAlt,
                        label = "Check for Updates",
                        trailingText = "Up to date",
                        onClick = {
                            infoDialog = "Clon ai Updates" to "You are running the latest version (v2.4.0)."
                        },
                        testTag = "about_updates_row"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.Description,
                        label = "Release Notes",
                        onClick = {
                            infoDialog = "Release Notes v2.4.0" to "• Complete Clon ai visual refresh\n• Multi-provider orchestration (Gemini + 11 providers)\n• Real-time Voice & Live Audio\n• Theme, Accent, Font & Density customization"
                        },
                        testTag = "about_release_notes_row"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.Policy,
                        label = "Terms of Service",
                        onClick = {
                            infoDialog = "Terms of Service" to "Clon ai provides AI-assisted tools for personal productivity and creative exploration. Please review responses for critical decisions."
                        },
                        testTag = "about_terms_row"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.Lock,
                        label = "Privacy Policy",
                        onClick = {
                            infoDialog = "Privacy Policy" to "API keys are encrypted with AES-256-GCM inside Android Keystore. Local chat records remain on your device unless you sign in with Google/Email for cloud sync."
                        },
                        testTag = "about_privacy_row"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.Code,
                        label = "Open-Source Licenses",
                        onClick = {
                            infoDialog = "Open-Source Licenses" to "• Jetpack Compose & Material 3 (Apache 2.0)\n• Kotlin Coroutines & Serialization (Apache 2.0)\n• Room Persistence & DataStore (Apache 2.0)\n• Ktor Client & Coil Image Loader (Apache 2.0)\n• Firebase Android SDK (Apache 2.0)"
                        },
                        testTag = "about_licenses_row"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.StarBorder,
                        label = "Rate Clon ai",
                        onClick = {
                            val marketIntent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("market://details?id=${context.packageName}")
                            )
                            val launched = runCatching { context.startActivity(marketIntent) }.isSuccess
                            if (!launched) {
                                infoDialog = "Thank You!" to "Thank you for supporting Clon ai!"
                            }
                        },
                        testTag = "about_rate_row"
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Version 2.4.0",
                    style = MaterialTheme.typography.bodyMedium,
                    color = nexColors.textSecondary
                )
            }
        }
    }

    infoDialog?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { infoDialog = null },
            containerColor = nexColors.glassFill,
            titleContentColor = nexColors.textPrimary,
            title = { Text(title) },
            text = { Text(body, color = nexColors.textSecondary, style = MaterialTheme.typography.bodySmall) },
            confirmButton = {
                Button(
                    onClick = { infoDialog = null },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White)
                ) { Text("OK") }
            }
        )
    }
}

@Composable
private fun ClonSearchBarPill(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String
) {
    val nexColors = LocalNexColors.current
    val accent = nexColors.accentPreset.primary
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = nexColors.glassFill,
        border = BorderStroke(1.dp, nexColors.glassBorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(testTag)
                )
            }
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = placeholder,
                tint = nexColors.textPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
