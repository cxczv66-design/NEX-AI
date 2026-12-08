package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowDown
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiProviderId
import com.example.ai.AiProviderRegistry
import com.example.ai.UserMemoryCodec
import com.example.data.prefs.UserPreferences
import com.example.ui.components.ClonSegmentedControl
import com.example.ui.components.ClonToggleSwitch
import com.example.ui.components.ClonWaveBackground
import com.example.ui.components.PeachCircleIcon
import com.example.ui.components.PeachCircleIconButton
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.LocalNexColors
import com.example.ui.theme.NexError

// Shared Settings Header & Row Building Blocks

@Composable
fun ClonSettingsCloseHeader(
    title: String,
    onClose: () -> Unit,
    closeTestTag: String = "settings_close_btn"
) {
    val nexColors = LocalNexColors.current
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            ),
            color = nexColors.textPrimary
        )
        PeachCircleIconButton(
            onClick = onClose,
            icon = Icons.Rounded.Close,
            contentDescription = strings.cancelAction,
            size = 44.dp,
            iconSize = 20.dp,
            testTag = closeTestTag
        )
    }
}

@Composable
fun ClonSettingsBackHeader(
    title: String,
    onBack: () -> Unit,
    backTestTag: String = "settings_back_btn"
) {
    val nexColors = LocalNexColors.current
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PeachCircleIconButton(
            onClick = onBack,
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = strings.back,
            size = 44.dp,
            iconSize = 20.dp,
            testTag = backTestTag
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold
            ),
            color = nexColors.textPrimary
        )
    }
}

@Composable
fun ClonNavSettingRow(
    icon: ImageVector,
    label: String,
    trailingText: String? = null,
    showChevron: Boolean = true,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
    testTag: String = ""
) {
    val nexColors = LocalNexColors.current
    val accent = nexColors.accentPreset.primary
    val textColor = if (isDestructive) accent else nexColors.textPrimary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PeachCircleIcon(
            icon = icon,
            contentDescription = label,
            size = 42.dp,
            iconSize = 20.dp,
            tint = if (isDestructive) accent else nexColors.textPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium
            ),
            color = textColor,
            modifier = Modifier.weight(1f)
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = nexColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = nexColors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun ClonToggleSettingRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onLabelClick: (() -> Unit)? = null,
    testTag: String = ""
) {
    val nexColors = LocalNexColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .then(if (onLabelClick != null) Modifier.clickable(onClick = onLabelClick) else Modifier)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PeachCircleIcon(
            icon = icon,
            contentDescription = label,
            size = 42.dp,
            iconSize = 20.dp
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium
            ),
            color = nexColors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        ClonToggleSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            testTag = testTag
        )
    }
}

@Composable
fun <T> ClonSingleChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val nexColors = LocalNexColors.current
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = nexColors.glassFill,
        titleContentColor = nexColors.textPrimary,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelect(value)
                                onDismiss()
                            }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RadioButton(
                            selected = value == selected,
                            onClick = {
                                onSelect(value)
                                onDismiss()
                            }
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = nexColors.textPrimary
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelAction, color = nexColors.textSecondary)
            }
        }
    )
}

// 1. Settings Root Screen (Reference Image 8)
@Composable
fun SettingsHomeScreen(
    preferences: UserPreferences,
    onClose: () -> Unit,
    onOpenGeneral: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenLanguage: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onOpenDataControls: () -> Unit,
    onOpenHelpSupport: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenProvidersSettings: () -> Unit
) {
    val strings = LocalAppStrings.current

    val appearanceSummary = when (preferences.themeMode.lowercase()) {
        "dark" -> "Dark"
        "auto" -> "Auto"
        else -> "Light"
    }
    val languageSummary = when (preferences.languageCode.lowercase()) {
        "ar" -> "العربية"
        "fr" -> "Français"
        "es" -> "Español"
        "de" -> "Deutsch"
        "tr" -> "Türkçe"
        else -> "English"
    }

    ClonWaveBackground(modifier = Modifier.testTag("settings_home_screen")) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ClonSettingsCloseHeader(
                title = strings.settingsTitle,
                onClose = onClose
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("settings_list"),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.Settings,
                        label = strings.generalTitle,
                        onClick = onOpenGeneral,
                        testTag = "settings_row_general"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.LightMode,
                        label = strings.appearanceTitle,
                        trailingText = appearanceSummary,
                        onClick = onOpenAppearance,
                        testTag = "settings_row_appearance"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.Translate,
                        label = strings.languageTitle,
                        trailingText = languageSummary,
                        onClick = onOpenLanguage,
                        testTag = "settings_row_language"
                    )
                }
                item {
                    ClonToggleSettingRow(
                        icon = Icons.Outlined.NotificationsNone,
                        label = strings.notificationsTitle,
                        checked = preferences.notificationsEnabled,
                        onCheckedChange = onToggleNotifications,
                        testTag = "settings_notifications_toggle"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.Storage,
                        label = strings.dataControlsTitle,
                        onClick = onOpenDataControls,
                        testTag = "settings_row_data_controls"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        label = strings.helpSupportTitle,
                        onClick = onOpenHelpSupport,
                        testTag = "settings_row_help_support"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.Info,
                        label = strings.aboutTitle,
                        onClick = onOpenAbout,
                        testTag = "settings_row_about"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.Key,
                        label = strings.aiProviders,
                        trailingText = "12",
                        onClick = onOpenProvidersSettings,
                        testTag = "settings_row_providers"
                    )
                }
            }
        }
    }
}

// 2. General Settings Screen (Reference Image 6)
@Composable
fun GeneralSettingsScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onSetAiResponseMode: (String) -> Unit,
    onOpenModelSelector: () -> Unit,
    onSetCustomInstructions: (String) -> Unit,
    onToggleMemoryEnabled: (Boolean) -> Unit,
    onAddMemoryFact: (String) -> Unit,
    onRemoveMemoryFact: (String) -> Unit,
    onClearMemories: () -> Unit,
    onToggleWebSearch: (Boolean) -> Unit,
    onToggleCodeFileTools: (Boolean) -> Unit,
    onToggleStreamResponses: (Boolean) -> Unit,
    onSetVoiceStyle: (String) -> Unit,
    onToggleHapticFeedback: (Boolean) -> Unit,
    onToggleAutoScroll: (Boolean) -> Unit,
    onOpenProvidersSettings: () -> Unit
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current
    val accent = nexColors.accentPreset.primary

    var showCustomInstructionsDialog by remember { mutableStateOf(false) }
    var instructionsDraft by remember(preferences.customInstructions) { mutableStateOf(preferences.customInstructions) }
    var showVoiceStyleDialog by remember { mutableStateOf(false) }
    var showMemoryManagerDialog by remember { mutableStateOf(false) }
    var newMemoryDraft by remember { mutableStateOf("") }

    val defaultProvider = AiProviderId.fromId(preferences.defaultProviderId)
    val defaultModelLabel = AiProviderRegistry.displayNameForModel(defaultProvider, preferences.defaultModelId)
        .take(18)

    ClonWaveBackground(modifier = Modifier.testTag("general_settings_screen")) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ClonSettingsBackHeader(
                title = strings.generalTitle,
                onBack = onBack
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PeachCircleIcon(
                            icon = Icons.Outlined.AutoAwesome,
                            contentDescription = "AI Response Mode",
                            size = 42.dp,
                            iconSize = 20.dp
                        )
                        Text(
                            text = "AI Response Mode",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = nexColors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        ClonSegmentedControl(
                            options = listOf(
                                "fast" to "Fast",
                                "balanced" to "Balanced",
                                "creative" to "Creative"
                            ),
                            selected = preferences.aiResponseMode.lowercase(),
                            onSelect = onSetAiResponseMode,
                            testTagPrefix = "seg_ai_mode"
                        )
                    }
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.Psychology,
                        label = strings.availableModels,
                        trailingText = defaultModelLabel,
                        onClick = onOpenModelSelector,
                        testTag = "general_default_model_row"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.EditNote,
                        label = strings.customInstructionsTitle,
                        trailingText = if (preferences.customInstructions.isNotBlank()) "Set" else null,
                        onClick = {
                            instructionsDraft = preferences.customInstructions
                            showCustomInstructionsDialog = true
                        },
                        testTag = "general_custom_instructions_row"
                    )
                }
                item {
                    val memCount = remember(preferences.memoryItemsJson) {
                        UserMemoryCodec.decode(preferences.memoryItemsJson).size
                    }
                    ClonToggleSettingRow(
                        icon = Icons.Outlined.Memory,
                        label = if (memCount > 0) "${strings.savedMemoriesTitle} ($memCount)" else strings.savedMemoriesTitle,
                        checked = preferences.memoryEnabled,
                        onCheckedChange = onToggleMemoryEnabled,
                        onLabelClick = { showMemoryManagerDialog = true },
                        testTag = "general_smart_memory_toggle"
                    )
                }
                item {
                    ClonToggleSettingRow(
                        icon = Icons.Outlined.Public,
                        label = "Live ${strings.webSearchLabel}",
                        checked = preferences.webSearchEnabled,
                        onCheckedChange = onToggleWebSearch,
                        testTag = "general_web_search_toggle"
                    )
                }
                item {
                    ClonToggleSettingRow(
                        icon = Icons.Outlined.Code,
                        label = "Code & File Tools",
                        checked = preferences.codeFileToolsEnabled,
                        onCheckedChange = onToggleCodeFileTools,
                        testTag = "general_code_tools_toggle"
                    )
                }
                item {
                    ClonToggleSettingRow(
                        icon = Icons.Outlined.GraphicEq,
                        label = "Stream Responses",
                        checked = preferences.streamResponses,
                        onCheckedChange = onToggleStreamResponses,
                        testTag = "general_stream_toggle"
                    )
                }
                item {
                    val voiceDisplay = preferences.voiceStyle.replaceFirstChar { it.uppercase() }
                    ClonNavSettingRow(
                        icon = Icons.Outlined.Mic,
                        label = "Voice & Speech",
                        trailingText = voiceDisplay,
                        onClick = { showVoiceStyleDialog = true },
                        testTag = "general_voice_style_row"
                    )
                }
                item {
                    ClonToggleSettingRow(
                        icon = Icons.Outlined.Vibration,
                        label = "Haptic Feedback",
                        checked = preferences.hapticFeedbackEnabled,
                        onCheckedChange = onToggleHapticFeedback,
                        testTag = "general_haptic_toggle"
                    )
                }
                item {
                    ClonToggleSettingRow(
                        icon = Icons.Rounded.KeyboardDoubleArrowDown,
                        label = "Auto-Scroll Chat",
                        checked = preferences.autoScrollChat,
                        onCheckedChange = onToggleAutoScroll,
                        testTag = "general_autoscroll_toggle"
                    )
                }
                item {
                    ClonNavSettingRow(
                        icon = Icons.Outlined.Key,
                        label = strings.aiProviders,
                        trailingText = "12",
                        onClick = onOpenProvidersSettings,
                        testTag = "general_providers_row"
                    )
                }
            }
        }
    }

    if (showCustomInstructionsDialog) {
        AlertDialog(
            onDismissRequest = { showCustomInstructionsDialog = false },
            containerColor = nexColors.glassFill,
            titleContentColor = nexColors.textPrimary,
            title = { Text(strings.customInstructionsTitle) },
            text = {
                OutlinedTextField(
                    value = instructionsDraft,
                    onValueChange = { instructionsDraft = it },
                    placeholder = { Text(strings.customInstructionsHint) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetCustomInstructions(instructionsDraft)
                        showCustomInstructionsDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White)
                ) {
                    Text(strings.saveKey)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomInstructionsDialog = false }) {
                    Text(strings.cancelAction, color = nexColors.textSecondary)
                }
            }
        )
    }

    if (showVoiceStyleDialog) {
        ClonSingleChoiceDialog(
            title = "Voice & Speech",
            options = listOf(
                "natural" to "Natural",
                "warm" to "Warm",
                "clear" to "Clear",
                "crisp" to "Crisp"
            ),
            selected = preferences.voiceStyle.lowercase(),
            onSelect = onSetVoiceStyle,
            onDismiss = { showVoiceStyleDialog = false }
        )
    }

    if (showMemoryManagerDialog) {
        val items = remember(preferences.memoryItemsJson) {
            UserMemoryCodec.decode(preferences.memoryItemsJson).reversed()
        }
        AlertDialog(
            onDismissRequest = { showMemoryManagerDialog = false },
            containerColor = nexColors.glassFill,
            titleContentColor = nexColors.textPrimary,
            title = { Text("${strings.savedMemoriesTitle} (${items.size})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newMemoryDraft,
                            onValueChange = { newMemoryDraft = it },
                            placeholder = { Text(strings.addMemoryLabel) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (newMemoryDraft.isNotBlank()) {
                                    onAddMemoryFact(newMemoryDraft)
                                    newMemoryDraft = ""
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = strings.addMemoryLabel, tint = accent)
                        }
                    }
                    if (items.isEmpty()) {
                        Text(
                            text = strings.savedMemoriesSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = nexColors.textSecondary
                        )
                    } else {
                        items.take(8).forEach { mem ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "• ${mem.fact}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = nexColors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onRemoveMemoryFact(mem.id) },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = strings.delete,
                                        tint = nexColors.textMuted,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (items.isNotEmpty()) {
                    TextButton(onClick = onClearMemories) {
                        Text(strings.clearMemoriesLabel, color = NexError)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showMemoryManagerDialog = false }) {
                    Text(strings.cancelAction, color = nexColors.textSecondary)
                }
            }
        )
    }
}

// 3. Appearance Settings Screen (Reference Image 13)
@Composable
fun AppearanceSettingsScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onSetThemeMode: (String) -> Unit,
    onSetAccentColor: (String) -> Unit,
    onSetFontSize: (String) -> Unit,
    onSetChatDensity: (String) -> Unit,
    onSetFontStyle: (String) -> Unit,
    onSetBubbleStyle: (String) -> Unit,
    onSetShowChatAvatars: (Boolean) -> Unit,
    onSetBackgroundWaves: (Boolean) -> Unit,
    onSetHighContrast: (Boolean) -> Unit,
    onSetReduceMotion: (Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current

    ClonWaveBackground(modifier = Modifier.testTag("appearance_settings_screen")) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ClonSettingsBackHeader(
                title = strings.appearanceTitle,
                onBack = onBack
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    AppearanceSegmentRow(
                        icon = Icons.Outlined.LightMode,
                        label = "Theme Mode",
                        options = listOf("light" to "Light", "dark" to "Dark", "auto" to "Auto"),
                        selected = preferences.themeMode.lowercase(),
                        onSelect = onSetThemeMode,
                        testTagPrefix = "seg_theme"
                    )
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PeachCircleIcon(
                            icon = Icons.Outlined.Palette,
                            contentDescription = "Accent Color",
                            size = 42.dp,
                            iconSize = 20.dp
                        )
                        Text(
                            text = "Accent Color",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = nexColors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AccentPreset.entries.forEach { preset ->
                                val isSelected = preferences.accentColorId.equals(preset.id, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (isSelected) {
                                                Modifier
                                                    .border(2.dp, preset.primary, CircleShape)
                                                    .padding(3.dp)
                                            } else {
                                                Modifier.padding(2.dp)
                                            }
                                        )
                                        .clip(CircleShape)
                                        .background(preset.primary)
                                        .clickable { onSetAccentColor(preset.id) }
                                        .testTag("accent_swatch_${preset.id}")
                                )
                            }
                        }
                    }
                }
                item {
                    AppearanceSegmentRow(
                        icon = Icons.Outlined.TextFields,
                        label = "Font Size",
                        options = listOf("small" to "Small", "medium" to "Medium", "large" to "Large"),
                        selected = preferences.fontSizeScale.lowercase(),
                        onSelect = onSetFontSize,
                        testTagPrefix = "seg_font_size"
                    )
                }
                item {
                    AppearanceSegmentRow(
                        icon = Icons.Outlined.FormatListBulleted,
                        label = "Chat Density",
                        options = listOf("compact" to "Compact", "cozy" to "Cozy"),
                        selected = preferences.chatDensity.lowercase(),
                        onSelect = onSetChatDensity,
                        testTagPrefix = "seg_density"
                    )
                }
                item {
                    AppearanceSegmentRow(
                        icon = Icons.Outlined.TextFields,
                        label = "Font Style",
                        options = listOf("sans" to "Sans", "serif" to "Serif", "mono" to "Mono"),
                        selected = preferences.fontStyle.lowercase(),
                        onSelect = onSetFontStyle,
                        testTagPrefix = "seg_font_style"
                    )
                }
                item {
                    AppearanceSegmentRow(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        label = "Bubble Style",
                        options = listOf("rounded" to "Rounded", "flat" to "Flat"),
                        selected = preferences.bubbleStyle.lowercase(),
                        onSelect = onSetBubbleStyle,
                        testTagPrefix = "seg_bubble"
                    )
                }
                item {
                    ClonToggleSettingRow(
                        icon = Icons.Outlined.Memory,
                        label = "Show Chat Avatars",
                        checked = preferences.showChatAvatars,
                        onCheckedChange = onSetShowChatAvatars,
                        testTag = "appearance_avatars_toggle"
                    )
                }
                item {
                    ClonToggleSettingRow(
                        icon = Icons.Outlined.Waves,
                        label = "Background Waves",
                        checked = preferences.backgroundWaves,
                        onCheckedChange = onSetBackgroundWaves,
                        testTag = "appearance_waves_toggle"
                    )
                }
                item {
                    ClonToggleSettingRow(
                        icon = Icons.Outlined.Contrast,
                        label = "High Contrast",
                        checked = preferences.highContrast,
                        onCheckedChange = onSetHighContrast,
                        testTag = "appearance_contrast_toggle"
                    )
                }
                item {
                    ClonToggleSettingRow(
                        icon = Icons.Rounded.Loop,
                        label = "Reduce Motion",
                        checked = preferences.reduceMotion,
                        onCheckedChange = onSetReduceMotion,
                        testTag = "appearance_motion_toggle"
                    )
                }
            }
        }
    }
}

@Composable
private fun AppearanceSegmentRow(
    icon: ImageVector,
    label: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    testTagPrefix: String
) {
    val nexColors = LocalNexColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PeachCircleIcon(
            icon = icon,
            contentDescription = label,
            size = 42.dp,
            iconSize = 20.dp
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            ),
            color = nexColors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        ClonSegmentedControl(
            options = options,
            selected = selected,
            onSelect = onSelect,
            testTagPrefix = testTagPrefix
        )
    }
}
