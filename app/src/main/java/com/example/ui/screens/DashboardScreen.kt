package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.AiAttachment
import com.example.ai.AiProviderId
import com.example.ai.AiToolType
import com.example.data.prefs.UserPreferences
import com.example.ui.components.AskSmarterComposer
import com.example.ui.components.DashboardAmbientBackground
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.ProviderLogoBadge
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNexColors
import com.example.ui.theme.NexPurpleGlow
import com.example.ui.theme.NexWarmGold
import com.google.firebase.auth.FirebaseUser

@Composable
fun DashboardScreen(
    preferences: UserPreferences,
    currentUser: FirebaseUser?,
    activeProvider: AiProviderId,
    activeModelId: String,
    composerText: String,
    pendingAttachments: List<AiAttachment>,
    isListening: Boolean,
    onComposerTextChange: (String) -> Unit,
    onSendComposer: () -> Unit,
    onAttachFileClick: () -> Unit,
    onAttachImageClick: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onVoiceClick: () -> Unit,
    onOpenModelSelector: () -> Unit,
    onOpenSpaceDesigner: () -> Unit,
    onOpenTool: (AiToolType) -> Unit,
    onOpenAllTools: () -> Unit,
    onOpenProvidersSettings: () -> Unit,
    onOpenModelArena: () -> Unit,
    onOpenProfile: () -> Unit,
    onToggleDeepThinking: () -> Unit = {},
    onToggleWebSearch: () -> Unit = {},
    onOpenLiveVoice: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current
    var assistantsExpanded by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }

    val secondaryAssistants = remember {
        listOf(
            Triple(AiToolType.WRITER, Icons.Rounded.EditNote, Color(0xFFF59E42)),
            Triple(AiToolType.RESEARCHER, Icons.Rounded.Search, Color(0xFF38BDF8)),
            Triple(AiToolType.CODING, Icons.Rounded.Code, Color(0xFF34D399)),
            Triple(AiToolType.IMAGE_ANALYSIS, Icons.Rounded.ImageSearch, Color(0xFFA855F7)),
            Triple(AiToolType.PDF_ASSISTANT, Icons.Rounded.Description, Color(0xFFF87171)),
            Triple(AiToolType.VOICE_ASSISTANT, Icons.Rounded.GraphicEq, Color(0xFFFB923C))
        )
    }

    DashboardAmbientBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = 86.dp) // room for FloatingBottomNav
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // 1. User Header (Avatar + "Hi 👋" + "Hunter James" + Gift/Notification + Settings)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val displayName = currentUser?.displayName?.takeIf { it.isNotBlank() } ?: preferences.userName
                        val photoModel: Any = currentUser?.photoUrl
                            ?: preferences.userPhotoUrl.takeIf { it.isNotBlank() }
                            ?: R.drawable.img_avatar_user_1796575701205

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(24.dp))
                                .clickable(onClick = onOpenProfile)
                                .padding(end = 8.dp)
                        ) {
                            AsyncImage(
                                model = photoModel,
                                placeholder = painterResource(id = R.drawable.img_avatar_user_1796575701205),
                                error = painterResource(id = R.drawable.img_avatar_user_1796575701205),
                                contentDescription = displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .border(
                                        1.5.dp,
                                        Brush.linearGradient(
                                            colors = listOf(NexWarmGold.copy(alpha = 0.85f), Color.White.copy(alpha = 0.40f))
                                        ),
                                        CircleShape
                                    )
                            )
                            Column {
                                Text(
                                    text = "${strings.hiGreeting} \uD83D\uDC4B",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                    color = nexColors.textSecondary
                                )
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = nexColors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = onOpenLiveVoice,
                                shape = CircleShape,
                                color = NexWarmGold.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, NexWarmGold.copy(alpha = 0.72f)),
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("dashboard_live_voice_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = strings.liveVoiceTitle,
                                        tint = NexWarmGold,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }

                            Surface(
                                onClick = onOpenModelSelector,
                                shape = CircleShape,
                                color = Color(0x36FFFFFF),
                                border = BorderStroke(1.dp, nexColors.glassBorder)
                            ) {
                                Box(modifier = Modifier.padding(4.dp)) {
                                    ProviderLogoBadge(
                                        provider = activeProvider,
                                        size = 34.dp,
                                        isActive = true,
                                        animated = true
                                    )
                                }
                            }

                            GlassCircleButton(
                                onClick = { showNotificationsDialog = true },
                                size = 44.dp,
                                testTag = "dashboard_notifications_btn"
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CardGiftcard,
                                    contentDescription = "Updates & AI Providers",
                                    tint = Color(0xFFFF6D3B),
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }

                // 2. "Popular AI Features" + "See All" + Layered 3-Card Stack
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.popularAiFeatures,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = nexColors.textPrimary
                            )
                            Text(
                                text = strings.seeAll,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                color = nexColors.textSecondary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onOpenAllTools)
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("dashboard_see_all_features")
                            )
                        }

                        // Stepped Diagonal 3-Card Depth Stack matching Reference Screen 2
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(276.dp)
                        ) {
                            // Back card 3 (top-rightmost)
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = 26.dp, bottom = 22.dp),
                                shape = RoundedCornerShape(24.dp),
                                fillColor = Color(0x553B322A)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_space_designer_lounge_1796575716057),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    alpha = 0.55f,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Middle card 2
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = 13.dp, end = 13.dp, top = 10.dp, bottom = 11.dp),
                                shape = RoundedCornerShape(24.dp),
                                fillColor = Color(0x772B241E)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_space_designer_concept_1796575701274),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    alpha = 0.72f,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Foreground Hero Card: AI Space Designer Pro
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = 20.dp, end = 26.dp)
                                    .testTag("space_designer_hero_card"),
                                shape = RoundedCornerShape(24.dp),
                                fillColor = Color(0xCC241E18),
                                onClick = onOpenSpaceDesigner
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_space_designer_hero_1796575701201),
                                        contentDescription = strings.spaceDesignerPro,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(176.dp)
                                            .padding(start = 4.dp, end = 4.dp, top = 4.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .align(Alignment.TopCenter)
                                    )

                                    // Frosted bottom gradient overlay with title + circular arrow button
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(102.dp)
                                            .align(Alignment.BottomCenter)
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color(0x10181411),
                                                        Color(0xCC2A241E),
                                                        Color(0xEE1F1B17)
                                                    )
                                                )
                                            )
                                            .padding(horizontal = 18.dp, vertical = 14.dp)
                                    ) {
                                        Text(
                                            text = strings.spaceDesignerPro,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontSize = 19.sp,
                                                lineHeight = 23.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = Color.White,
                                            modifier = Modifier.align(Alignment.CenterStart)
                                        )

                                        Surface(
                                            onClick = onOpenSpaceDesigner,
                                            shape = CircleShape,
                                            color = Color(0x52FFFFFF),
                                            border = BorderStroke(
                                                1.dp,
                                                Brush.linearGradient(
                                                    colors = listOf(Color.White.copy(alpha = 0.72f), NexWarmGold.copy(alpha = 0.45f))
                                                )
                                            ),
                                            modifier = Modifier
                                                .size(48.dp)
                                                .align(Alignment.CenterEnd)
                                                .testTag("space_designer_launch_btn")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.NorthEast,
                                                    contentDescription = "Open AI Space Designer Pro",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. "AI Assistants" + "See All" + Translator Card (expandable to all 7 assistants)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.aiAssistants,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = nexColors.textPrimary
                            )
                            Text(
                                text = strings.seeAll,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                color = nexColors.textSecondary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onOpenAllTools)
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("dashboard_see_all_assistants")
                            )
                        }

                        // Primary Translator Card matching Reference Screen 2
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dashboard_translator_card"),
                            shape = RoundedCornerShape(22.dp),
                            onClick = { onOpenTool(AiToolType.TRANSLATOR) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    // Vibrant 3D-style icon badge
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    colors = listOf(Color(0xFF60A5FA), NexPurpleGlow)
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Translate,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = strings.translator,
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                            color = nexColors.textPrimary
                                        )
                                        Text(
                                            text = strings.translatorSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = nexColors.textSecondary
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .clickable { assistantsExpanded = !assistantsExpanded }
                                        .testTag("dashboard_expand_assistants_btn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (assistantsExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Expand assistants",
                                        tint = nexColors.textSecondary
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = assistantsExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                secondaryAssistants.forEach { (tool, icon, color) ->
                                    AssistantQuickRow(
                                        title = tool.title(strings.isArabic),
                                        subtitle = tool.subtitle(strings.isArabic),
                                        icon = icon,
                                        badgeColor = color,
                                        onClick = {
                                            if (tool == AiToolType.VOICE_ASSISTANT) {
                                                onOpenLiveVoice()
                                            } else {
                                                onOpenTool(tool)
                                            }
                                        }
                                    )
                                }
                                AssistantQuickRow(
                                    title = strings.modelArena,
                                    subtitle = strings.arenaSubtitle,
                                    icon = Icons.Rounded.AutoAwesome,
                                    badgeColor = NexWarmGold,
                                    onClick = onOpenModelArena
                                )
                            }
                        }
                    }
                }
            }

            // 4. Floating "Ask Smarter" Composer anchored neatly above Bottom Nav
            AskSmarterComposer(
                text = composerText,
                onTextChange = onComposerTextChange,
                onSend = onSendComposer,
                onPlusClick = onOpenModelArena,
                onAttachFileClick = onAttachFileClick,
                onAttachImageClick = onAttachImageClick,
                onToolsClick = onOpenModelSelector,
                onVoiceClick = onVoiceClick,
                onUpgradeClick = onOpenProvidersSettings,
                attachments = pendingAttachments,
                onRemoveAttachment = onRemoveAttachment,
                isListening = isListening,
                isDeepThinking = preferences.deepThinkingEnabled,
                onToggleDeepThinking = onToggleDeepThinking,
                isWebSearch = preferences.webSearchEnabled,
                onToggleWebSearch = onToggleWebSearch,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
        }
    }

    if (showNotificationsDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            containerColor = Color(0xFF181412),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFD5CFC9),
            title = { Text("Nex AI Status") },
            text = {
                Text(
                    "Active Provider: ${activeProvider.displayName}\n" +
                        "Active Model: $activeModelId\n\n" +
                        "Tip: Tap Settings or Upgrade to connect up to 12 AI providers with encrypted on-device API keys, or open AI Model Arena to compare responses side by side."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showNotificationsDialog = false
                    onOpenProvidersSettings()
                }) {
                    Text("AI Providers", color = NexWarmGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotificationsDialog = false }) {
                    Text("Close", color = Color.White)
                }
            }
        )
    }
}

@Composable
private fun AssistantQuickRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeColor: Color,
    onClick: () -> Unit
) {
    val nexColors = LocalNexColors.current
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = nexColors.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = nexColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.NorthEast,
                contentDescription = null,
                tint = nexColors.textMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
