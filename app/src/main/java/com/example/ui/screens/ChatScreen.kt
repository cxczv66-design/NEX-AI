package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.ai.AiAttachment
import com.example.ai.AiProviderId
import com.example.ai.AiProviderRegistry
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.ui.components.AskSmarterComposer
import com.example.ui.components.ChatAmbientBackground
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.MarkdownRenderer
import com.example.ui.components.NexAiBotAvatar
import com.example.ui.components.ProviderLogoBadge
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNexColors
import com.example.ui.theme.NexEmberOrange
import com.example.ui.theme.NexError
import com.example.ui.theme.NexSuccess
import com.example.ui.theme.NexWarmGold
import kotlinx.coroutines.delay
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    messages: List<MessageEntity>,
    conversations: List<ConversationEntity>,
    activeConversationId: String?,
    activeProvider: AiProviderId,
    activeModelId: String,
    streamingText: String?,
    isSending: Boolean,
    speakingMessageId: String?,
    composerText: String,
    pendingAttachments: List<AiAttachment>,
    isListening: Boolean,
    onBack: () -> Unit,
    onComposerTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onNewChat: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onRenameConversation: (String, String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onAttachFileClick: () -> Unit,
    onAttachImageClick: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onVoiceClick: () -> Unit,
    onOpenModelSelector: () -> Unit,
    onOpenProvidersSettings: () -> Unit,
    onOpenModelArena: () -> Unit,
    onFeedback: (String, Int) -> Unit,
    onRegenerate: (MessageEntity) -> Unit,
    onSpeakToggle: (String, String) -> Unit,
    onBookmark: (MessageEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()

    var showHistorySheet by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<ConversationEntity?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var copiedMessageId by remember { mutableStateOf<String?>(null) }
    var zoomedImagePath by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(copiedMessageId) {
        if (copiedMessageId != null) {
            delay(2000)
            copiedMessageId = null
        }
    }

    LaunchedEffect(messages.size, streamingText) {
        if (messages.isNotEmpty() || streamingText != null) {
            val targetIdx = (messages.size + (if (streamingText != null) 1 else 0)).coerceAtLeast(0)
            if (targetIdx > 0) listState.animateScrollToItem(targetIdx - 1)
        }
    }

    ChatAmbientBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top Header: [<]  "Chat AI / Animated Model Pill"  [⋮]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassCircleButton(
                    onClick = onBack,
                    size = 44.dp,
                    testTag = "chat_back_btn"
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.back,
                        tint = nexColors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenModelSelector)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("chat_model_switcher")
                ) {
                    Text(
                        text = strings.chatAiTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = nexColors.textPrimary
                    )
                    Spacer(Modifier.height(3.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0x36FFFFFF),
                        border = BorderStroke(
                            1.dp,
                            Brush.horizontalGradient(
                                colors = listOf(
                                    activeProvider.accentColor.copy(alpha = 0.60f),
                                    nexColors.glassBorderSubtle
                                )
                            )
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            ProviderLogoBadge(
                                provider = activeProvider,
                                size = 18.dp,
                                isActive = isSending,
                                animated = isSending
                            )
                            Text(
                                text = AiProviderRegistry.displayNameForModel(activeProvider, activeModelId),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = nexColors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Switch model",
                                tint = nexColors.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                GlassCircleButton(
                    onClick = { showHistorySheet = true },
                    size = 44.dp,
                    testTag = "chat_menu_btn"
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = strings.conversations,
                        tint = nexColors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Messages Feed
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (messages.isEmpty() && streamingText == null) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            // Default Welcome Assistant Bubble matching Reference Screen 3
                            AssistantBubbleItem(
                                messageId = "welcome",
                                content = strings.welcomeChatMessage,
                                providerId = activeProvider.id,
                                modelId = activeModelId,
                                generatedImagePath = "",
                                isError = false,
                                feedback = 0,
                                isSpeaking = speakingMessageId == "welcome",
                                isCopied = copiedMessageId == "welcome",
                                onCopy = {
                                    clipboard.setText(AnnotatedString(strings.welcomeChatMessage))
                                    copiedMessageId = "welcome"
                                },
                                onLike = {},
                                onDislike = {},
                                onSpeak = { onSpeakToggle("welcome", strings.welcomeChatMessage) },
                                onRegenerate = null,
                                onBookmark = null,
                                onImageClick = { zoomedImagePath = it }
                            )

                            // Quick starter prompts
                            val starters = if (strings.isArabic) {
                                listOf(
                                    "صمم غرفة معيشة عصرية بألوان دافئة",
                                    "اكتب كود Kotlin Clean Architecture",
                                    "لخص أهم اتجاهات الذكاء الاصطناعي"
                                )
                            } else {
                                listOf(
                                    "Suggest interior colors and warm materials for a modern villa",
                                    "Write a clean Kotlin Coroutines retry helper",
                                    "Compare microservices vs modular monolith in a table"
                                )
                            }
                            Column(
                                modifier = Modifier.padding(start = 44.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                starters.forEach { starter ->
                                    GlassCard(
                                        onClick = { onComposerTextChange(starter) },
                                        shape = RoundedCornerShape(16.dp),
                                        fillColor = if (nexColors.isDark) Color(0x4D2A190E) else Color(0xD9FFFFFF),
                                        borderColor = NexWarmGold.copy(alpha = 0.34f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = NexWarmGold,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = starter,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = nexColors.textPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(messages, key = { it.id }) { msg ->
                        if (msg.role == "user") {
                            UserBubbleItem(
                                content = msg.content,
                                attachmentSummary = msg.attachmentSummary
                            )
                        } else {
                            AssistantBubbleItem(
                                messageId = msg.id,
                                content = msg.content,
                                providerId = msg.providerId,
                                modelId = msg.modelId,
                                generatedImagePath = msg.generatedImagePaths,
                                isError = msg.isError,
                                feedback = msg.feedback,
                                isSpeaking = speakingMessageId == msg.id,
                                isCopied = copiedMessageId == msg.id,
                                onCopy = {
                                    clipboard.setText(AnnotatedString(msg.content))
                                    copiedMessageId = msg.id
                                },
                                onLike = { onFeedback(msg.id, if (msg.feedback == 1) 0 else 1) },
                                onDislike = { onFeedback(msg.id, if (msg.feedback == -1) 0 else -1) },
                                onSpeak = { onSpeakToggle(msg.id, msg.content) },
                                onRegenerate = { onRegenerate(msg) },
                                onBookmark = { onBookmark(msg) },
                                onImageClick = { zoomedImagePath = it }
                            )
                        }
                    }

                    if (streamingText != null) {
                        item(key = "streaming_bubble") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                NexAiBotAvatar(size = 36.dp, isThinking = true)
                                Surface(
                                    modifier = Modifier.weight(1f, fill = false),
                                    shape = RoundedCornerShape(topStart = 6.dp, topEnd = 22.dp, bottomStart = 22.dp, bottomEnd = 22.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(
                                        1.dp,
                                        Brush.linearGradient(
                                            colors = listOf(
                                                NexWarmGold.copy(alpha = 0.65f),
                                                Color.White.copy(alpha = 0.16f)
                                            )
                                        )
                                    )
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                Brush.linearGradient(
                                                    colors = listOf(Color(0xAA2E190D), Color(0x961D1008))
                                                )
                                            )
                                            .padding(14.dp)
                                    ) {
                                        if (streamingText.isBlank()) {
                                            ThinkingPulseRow(label = strings.thinkingLabel)
                                        } else {
                                            MarkdownRenderer(markdown = streamingText)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom "Ask Smarter" Composer
            AskSmarterComposer(
                text = composerText,
                onTextChange = onComposerTextChange,
                onSend = onSend,
                onPlusClick = onNewChat,
                onAttachFileClick = onAttachFileClick,
                onAttachImageClick = onAttachImageClick,
                onToolsClick = onOpenModelSelector,
                onVoiceClick = onVoiceClick,
                onUpgradeClick = onOpenProvidersSettings,
                attachments = pendingAttachments,
                onRemoveAttachment = onRemoveAttachment,
                isListening = isListening,
                isSending = isSending,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }

    // Lightbox Dialog for tapping generated images
    zoomedImagePath?.let { path ->
        Dialog(onDismissRequest = { zoomedImagePath = null }) {
            GlassCard(
                shape = RoundedCornerShape(24.dp),
                fillColor = Color(0xEE140E0B)
            ) {
                Box(modifier = Modifier.padding(10.dp)) {
                    AsyncImage(
                        model = File(path),
                        contentDescription = "Zoomed AI generated visual",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(380.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                    GlassCircleButton(
                        onClick = { zoomedImagePath = null },
                        size = 38.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close preview", tint = Color.White)
                    }
                }
            }
        }
    }

    // Conversation History, Search, Rename, Delete & Arena Sheet
    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            containerColor = if (nexColors.isDark) Color(0xFF141110) else Color(0xFFFDFBF9),
            contentColor = nexColors.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.conversations, style = MaterialTheme.typography.titleLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = {
                            showHistorySheet = false
                            onOpenModelArena()
                        }) {
                            Text("Arena", color = NexWarmGold)
                        }
                        TextButton(onClick = {
                            onNewChat()
                            showHistorySheet = false
                        }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.newChat, color = NexWarmGold)
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchConversations) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                val filtered = conversations.filter {
                    searchQuery.isBlank() ||
                        it.title.contains(searchQuery, ignoreCase = true) ||
                        it.preview.contains(searchQuery, ignoreCase = true)
                }

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.History, contentDescription = null, tint = nexColors.textMuted)
                            Spacer(Modifier.height(6.dp))
                            Text("No saved conversations yet", color = nexColors.textSecondary)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.height(290.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { it.id }) { conv ->
                            val isActive = conv.id == activeConversationId
                            val convProvider = AiProviderId.fromId(conv.providerId)
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                borderColor = if (isActive) NexWarmGold else nexColors.glassBorderSubtle,
                                onClick = {
                                    onSelectConversation(conv.id)
                                    showHistorySheet = false
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ProviderLogoBadge(
                                        provider = convProvider,
                                        size = 32.dp,
                                        isActive = isActive,
                                        animated = isActive
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = conv.title,
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                            color = nexColors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${convProvider.displayName} • ${conv.modelId}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = NexWarmGold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            renameInput = conv.title
                                            renameTarget = conv
                                        }) {
                                            Icon(
                                                Icons.Rounded.DriveFileRenameOutline,
                                                contentDescription = strings.rename,
                                                tint = nexColors.textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(onClick = { onDeleteConversation(conv.id) }) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = strings.delete,
                                                tint = NexError,
                                                modifier = Modifier.size(18.dp)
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
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = Color(0xFF181412),
            titleContentColor = Color.White,
            title = { Text(strings.rename) },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameConversation(target.id, renameInput)
                    renameTarget = null
                }) {
                    Text(strings.saveKey, color = NexWarmGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text(strings.back, color = Color.White)
                }
            }
        )
    }
}

@Composable
private fun ThinkingPulseRow(label: String) {
    val nexColors = LocalNexColors.current
    val transition = rememberInfiniteTransition(label = "thinking_dots")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = EaseInOutSine),
            repeatMode = RepeatMode.Restart
        ),
        label = "dots_phase"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(3) { idx ->
                val dist = kotlin.math.abs(phase - idx)
                val alpha = (1f - (dist / 1.5f)).coerceIn(0.28f, 1f)
                val scale = (0.75f + alpha * 0.35f)
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(CircleShape)
                        .background(NexWarmGold.copy(alpha = alpha))
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = nexColors.textSecondary
        )
    }
}

@Composable
private fun UserBubbleItem(
    content: String,
    attachmentSummary: String
) {
    val nexColors = LocalNexColors.current
    val bubbleShape = RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
    val fillBrush = if (nexColors.isDark) {
        Brush.linearGradient(colors = listOf(Color(0xAB4A2A17), Color(0x992D190D)))
    } else {
        Brush.linearGradient(colors = listOf(Color(0xFFF3E2D5), Color(0xFFE7D0BF)))
    }
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            NexWarmGold.copy(alpha = 0.52f),
            Color.White.copy(alpha = 0.24f),
            NexEmberOrange.copy(alpha = 0.30f)
        )
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 292.dp),
            shape = bubbleShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, borderBrush)
        ) {
            Column(
                modifier = Modifier
                    .background(fillBrush)
                    .padding(horizontal = 15.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (attachmentSummary.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0x28FFFFFF),
                        border = BorderStroke(0.8.dp, NexWarmGold.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "📎 $attachmentSummary",
                            style = MaterialTheme.typography.labelMedium,
                            color = NexWarmGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = nexColors.textPrimary
                )
            }
        }
    }
}

@Composable
private fun AssistantBubbleItem(
    messageId: String,
    content: String,
    providerId: String,
    modelId: String,
    generatedImagePath: String,
    isError: Boolean,
    feedback: Int,
    isSpeaking: Boolean,
    isCopied: Boolean,
    onCopy: () -> Unit,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    onSpeak: () -> Unit,
    onRegenerate: (() -> Unit)?,
    onBookmark: (() -> Unit)?,
    onImageClick: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current
    val provider = remember(providerId) { AiProviderId.fromId(providerId) }
    var visible by remember(messageId) { mutableStateOf(false) }
    LaunchedEffect(messageId) { visible = true }

    val bubbleShape = RoundedCornerShape(topStart = 6.dp, topEnd = 22.dp, bottomStart = 22.dp, bottomEnd = 22.dp)
    val bubbleBrush = when {
        isError -> Brush.linearGradient(listOf(Color(0x884F1818), Color(0x66301010)))
        nexColors.isDark -> Brush.linearGradient(listOf(Color(0xA62B190E), Color(0x94190F09)))
        else -> Brush.linearGradient(listOf(Color(0xF5FFFFFF), Color(0xEBFAF6F2)))
    }
    val bubbleBorder = Brush.linearGradient(
        colors = if (isError) {
            listOf(NexError.copy(alpha = 0.72f), NexError.copy(alpha = 0.30f))
        } else {
            listOf(
                Color.White.copy(alpha = if (nexColors.isDark) 0.36f else 0.75f),
                NexWarmGold.copy(alpha = 0.30f),
                nexColors.glassBorderSubtle
            )
        }
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 12 }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NexAiBotAvatar(size = 36.dp)

                Surface(
                    modifier = Modifier.weight(1f, fill = false),
                    shape = bubbleShape,
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, bubbleBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .background(bubbleBrush)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Subtle Provider & Model Header Badge inside AI Bubble
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ProviderLogoBadge(
                                provider = provider,
                                size = 16.dp,
                                animated = false
                            )
                            Text(
                                text = AiProviderRegistry.displayNameForModel(provider, modelId),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = if (isError) NexError else NexWarmGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        MarkdownRenderer(markdown = content)

                        if (generatedImagePath.isNotBlank()) {
                            val paths = generatedImagePath.split("|").filter { it.isNotBlank() }
                            if (paths.size >= 2) {
                                // 2x2 / 2-column gallery matching Reference Screen 3
                                val rows = paths.chunked(2)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rows.forEach { rowPaths ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowPaths.forEach { path ->
                                                AsyncImage(
                                                    model = File(path),
                                                    contentDescription = "AI generated visual",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(118.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                                                        .clickable { onImageClick(path) }
                                                )
                                            }
                                            if (rowPaths.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            } else {
                                paths.forEach { path ->
                                    AsyncImage(
                                        model = File(path),
                                        contentDescription = "AI generated visual",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(210.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .border(1.dp, Color.White.copy(alpha = 0.26f), RoundedCornerShape(16.dp))
                                            .clickable { onImageClick(path) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Sleek Frosted Pill Action Bar directly beneath AI bubble
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 46.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (nexColors.isDark) Color(0x4D1E130D) else Color(0xD8FFFFFF),
                    border = BorderStroke(0.8.dp, nexColors.glassBorderSubtle)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Surface(
                            onClick = onCopy,
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCopied) NexSuccess.copy(alpha = 0.16f) else Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                    contentDescription = strings.copyAction,
                                    tint = if (isCopied) NexSuccess else nexColors.textSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                if (isCopied) {
                                    Text(
                                        text = strings.copiedAction,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NexSuccess
                                    )
                                }
                            }
                        }
                        IconButton(onClick = onLike, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.ThumbUp,
                                contentDescription = "Like response",
                                tint = if (feedback == 1) NexWarmGold else nexColors.textSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        IconButton(onClick = onDislike, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.ThumbDown,
                                contentDescription = "Dislike response",
                                tint = if (feedback == -1) NexError else nexColors.textSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        IconButton(onClick = onSpeak, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Read aloud",
                                tint = if (isSpeaking) NexWarmGold else nexColors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (onBookmark != null) {
                            IconButton(onClick = onBookmark, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.BookmarkAdd,
                                    contentDescription = "Save response",
                                    tint = nexColors.textSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                if (onRegenerate != null) {
                    Surface(
                        onClick = onRegenerate,
                        shape = CircleShape,
                        color = if (nexColors.isDark) Color(0x4D1E130D) else Color(0xD8FFFFFF),
                        border = BorderStroke(0.8.dp, nexColors.glassBorderSubtle),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Regenerate response",
                                tint = nexColors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
