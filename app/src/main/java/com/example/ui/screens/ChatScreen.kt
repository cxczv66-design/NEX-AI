package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.ai.AiAttachment
import com.example.ai.AiProviderId
import com.example.ai.AiProviderRegistry
import com.example.ai.NexArtifact
import com.example.ai.ResponseTransformMode
import com.example.ai.WebCitation
import com.example.ai.WebCitationsCodec
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.data.local.MessageVersionsCodec
import com.example.ui.components.ArtifactCanvasDialog
import com.example.ui.components.AskSmarterComposer
import com.example.ui.components.ChatAmbientBackground
import com.example.ui.components.ClonAiLogoMark
import com.example.ui.components.ClonAiWordmark
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.MarkdownRenderer
import com.example.ui.components.NexAiBotAvatar
import com.example.ui.components.ProviderLogoBadge
import com.example.ui.components.ReplyActionChips
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNexColors
import com.example.ui.theme.NexEmberOrange
import com.example.ui.theme.NexError
import com.example.ui.theme.NexSuccess
import com.example.ui.theme.NexWarmGold
import com.example.ui.theme.PlayfairDisplayFontFamily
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
    modifier: Modifier = Modifier,
    onOpenDrawer: () -> Unit = onBack,
    onCameraClick: () -> Unit = {},
    isVoicePaused: Boolean = false,
    voiceElapsedSeconds: Int = 0,
    voiceAmplitudeHistory: List<Float> = emptyList(),
    onCancelVoice: () -> Unit = {},
    onTogglePauseVoice: () -> Unit = {},
    onSendVoice: () -> Unit = {},
    truncatedMessageIds: Set<String> = emptySet(),
    suggestedFollowUps: List<String> = emptyList(),
    onStop: () -> Unit = {},
    onContinue: (MessageEntity) -> Unit = {},
    onEditUserMessage: (MessageEntity, String) -> Unit = { _, _ -> },
    onSwitchVersion: (String, Int) -> Unit = { _, _ -> },
    onTransformResponse: (MessageEntity, ResponseTransformMode) -> Unit = { _, _ -> },
    onSelectFollowUp: (String) -> Unit = {},
    onQuickReply: ((String) -> Unit)? = null,
    streamingReasoning: String = "",
    isDeepThinking: Boolean = false,
    isTemporaryChat: Boolean = false,
    memorySavedNotice: String? = null,
    onToggleDeepThinking: () -> Unit = {},
    onToggleTemporaryChat: () -> Unit = {},
    onDismissMemoryNotice: () -> Unit = {},
    isSearchingWeb: Boolean = false,
    streamingCitations: List<WebCitation> = emptyList(),
    isWebSearch: Boolean = false,
    onToggleWebSearch: () -> Unit = {},
    isCreateImageMode: Boolean = false,
    onToggleCreateImageMode: () -> Unit = {},
    isAnalyzeCodeMode: Boolean = false,
    onToggleAnalyzeCodeMode: () -> Unit = {},
    autoScrollChat: Boolean = true,
    onOpenLiveVoice: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current
    val accent = nexColors.accentPreset.primary
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()
    val dispatchFollowUp = onQuickReply ?: onSelectFollowUp

    var showHistorySheet by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<ConversationEntity?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var copiedMessageId by remember { mutableStateOf<String?>(null) }
    var zoomedImagePath by remember { mutableStateOf<String?>(null) }
    var editingMessageId by remember { mutableStateOf<String?>(null) }
    var editingDraft by remember { mutableStateOf("") }
    var activeArtifact by remember { mutableStateOf<NexArtifact?>(null) }

    LaunchedEffect(copiedMessageId) {
        if (copiedMessageId != null) {
            delay(2000)
            copiedMessageId = null
        }
    }

    LaunchedEffect(memorySavedNotice) {
        if (!memorySavedNotice.isNullOrBlank()) {
            delay(5000)
            onDismissMemoryNotice()
        }
    }

    LaunchedEffect(messages.size, streamingText, suggestedFollowUps.size, autoScrollChat) {
        if (autoScrollChat && (messages.isNotEmpty() || streamingText != null)) {
            val extraItems = (if (streamingText != null) 1 else 0) +
                (if (!isSending && streamingText == null && suggestedFollowUps.isNotEmpty()) 1 else 0)
            val targetIdx = (messages.size + extraItems).coerceAtLeast(0)
            if (targetIdx > 0) listState.animateScrollToItem(targetIdx - 1)
        }
    }

    val modelBadgeLabel = remember(activeProvider, activeModelId, strings.clonProLabel) {
        if (activeProvider == AiProviderId.GEMINI && activeModelId == "gemini-4-hydrogen") {
            strings.clonProLabel
        } else {
            AiProviderRegistry.displayNameForModel(activeProvider, activeModelId)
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
            // Top Header: [☰]   [Clon Pro v]   [📝] (matching Reference Images 1, 3, 4)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .testTag("chat_menu_drawer_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = strings.conversations,
                        tint = nexColors.textPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Surface(
                    onClick = onOpenModelSelector,
                    shape = RoundedCornerShape(50),
                    color = nexColors.glassFill,
                    border = BorderStroke(1.dp, nexColors.glassBorderSubtle),
                    shadowElevation = if (nexColors.isDark) 0.dp else 1.dp,
                    modifier = Modifier.testTag("chat_model_switcher")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = modelBadgeLabel,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 14.5.sp,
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
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (messages.isNotEmpty() || isTemporaryChat) {
                        IconButton(
                            onClick = onToggleTemporaryChat,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(44.dp)
                                .testTag("chat_temp_toggle_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = strings.temporaryChat,
                                tint = if (isTemporaryChat) accent else nexColors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { showHistorySheet = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(44.dp)
                                .testTag("chat_menu_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = strings.conversations,
                                tint = nexColors.textPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onNewChat,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .testTag("chat_new_chat_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EditNote,
                            contentDescription = strings.newChat,
                            tint = nexColors.textPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = isTemporaryChat) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.40f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 2.dp)
                        .testTag("temp_chat_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = strings.temporaryChatBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = nexColors.textPrimary
                        )
                    }
                }
            }

            AnimatedVisibility(visible = !isTemporaryChat && !memorySavedNotice.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.38f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 2.dp)
                        .testTag("memory_saved_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Psychology,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${strings.memoryUpdatedLabel}: ${memorySavedNotice.orEmpty()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = nexColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismissMemoryNotice,
                            modifier = Modifier.size(22.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.cancelAction,
                                tint = nexColors.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            // Empty State Hero (Reference Image 1) vs Active Messages Feed
            if (messages.isEmpty() && streamingText == null) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .testTag("chat_empty_hero"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        ClonAiLogoMark(size = 86.dp, glowEnabled = true)
                        Spacer(Modifier.height(10.dp))
                        ClonAiWordmark(fontSize = 36.sp)
                        Spacer(Modifier.height(22.dp))
                        Text(
                            text = strings.emptyHeroGreeting,
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 33.sp,
                            lineHeight = 40.sp,
                            color = nexColors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings.emptyHeroQuestion,
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 21.sp,
                            lineHeight = 28.sp,
                            color = nexColors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                val messageSpacing = if (nexColors.chatDensity == "compact") 10.dp else 16.dp
                val latestAssistantMsg = remember(messages) {
                    messages.lastOrNull { it.role != "user" && !it.isError }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .align(Alignment.CenterHorizontally),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(messageSpacing)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        if (msg.role == "user") {
                            UserBubbleItem(
                                content = msg.content,
                                attachmentSummary = msg.attachmentSummary,
                                isEditing = editingMessageId == msg.id,
                                editDraft = if (editingMessageId == msg.id) editingDraft else "",
                                canEdit = !isSending,
                                onStartEdit = {
                                    editingMessageId = msg.id
                                    editingDraft = msg.content
                                },
                                onEditDraftChange = { editingDraft = it },
                                onCancelEdit = {
                                    editingMessageId = null
                                    editingDraft = ""
                                },
                                onConfirmEdit = {
                                    val updated = editingDraft.trim()
                                    editingMessageId = null
                                    editingDraft = ""
                                    if (updated.isNotBlank()) {
                                        onEditUserMessage(msg, updated)
                                    }
                                }
                            )
                        } else {
                            val versions = remember(msg.id, msg.versionsJson, msg.content) {
                                MessageVersionsCodec.decode(msg)
                            }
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
                                versionCount = versions.size,
                                activeVersionIndex = msg.activeVersionIndex.coerceIn(0, (versions.size - 1).coerceAtLeast(0)),
                                reasoningText = msg.reasoningText,
                                citationsJson = msg.citationsJson,
                                searchSuggestionsHtml = msg.searchSuggestionsHtml,
                                onCopy = {
                                    clipboard.setText(AnnotatedString(msg.content))
                                    copiedMessageId = msg.id
                                },
                                onLike = { onFeedback(msg.id, if (msg.feedback == 1) 0 else 1) },
                                onDislike = { onFeedback(msg.id, if (msg.feedback == -1) 0 else -1) },
                                onSpeak = { onSpeakToggle(msg.id, msg.content) },
                                onRegenerate = if (!isSending) ({ onRegenerate(msg) }) else null,
                                onBookmark = { onBookmark(msg) },
                                onImageClick = { zoomedImagePath = it },
                                isTruncated = !isSending && msg.id in truncatedMessageIds,
                                onContinue = { onContinue(msg) },
                                onSwitchVersion = { newIdx -> onSwitchVersion(msg.id, newIdx) },
                                onTransform = if (!isSending && !msg.isError) ({ mode -> onTransformResponse(msg, mode) }) else null,
                                onOpenArtifact = { artifact -> activeArtifact = artifact }
                            )

                            if (!isSending && streamingText == null && msg.id == latestAssistantMsg?.id) {
                                val chipStartPadding = if (nexColors.showChatAvatars) 46.dp else 0.dp
                                ReplyActionChips(
                                    replyText = msg.content,
                                    onPick = { prompt -> dispatchFollowUp(prompt) },
                                    modifier = Modifier.padding(start = chipStartPadding, top = 8.dp)
                                )
                            }
                        }
                    }

                    if (streamingText != null) {
                        item(key = "streaming_bubble") {
                            val streamFill = if (nexColors.isDark) {
                                Brush.linearGradient(colors = listOf(Color(0xAA2E190D), Color(0x961D1008)))
                            } else {
                                Brush.linearGradient(colors = listOf(Color(0xF5FFFFFF), Color(0xEBFAF6F2)))
                            }
                            val streamBorder = Brush.linearGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.65f),
                                    if (nexColors.isDark) Color.White.copy(alpha = 0.16f) else nexColors.glassBorderSubtle
                                )
                            )
                            val streamCorner = if (nexColors.bubbleStyle == "sharp") 12.dp else 22.dp
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (nexColors.showChatAvatars) {
                                    NexAiBotAvatar(size = 36.dp, isThinking = true)
                                }
                                Surface(
                                    modifier = Modifier.weight(1f, fill = false),
                                    shape = RoundedCornerShape(
                                        topStart = 6.dp,
                                        topEnd = streamCorner,
                                        bottomStart = streamCorner,
                                        bottomEnd = streamCorner
                                    ),
                                    color = Color.Transparent,
                                    border = BorderStroke(1.dp, streamBorder)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .background(streamFill)
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (streamingReasoning.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (nexColors.isDark) Color(0x38000000) else Color(0x12000000),
                                                border = BorderStroke(0.8.dp, accent.copy(alpha = 0.35f))
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Psychology,
                                                            contentDescription = null,
                                                            tint = accent,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Text(
                                                            text = strings.reasoningSteps,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                            color = accent
                                                        )
                                                    }
                                                    Text(
                                                        text = streamingReasoning.takeLast(650),
                                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                                        color = nexColors.textSecondary
                                                    )
                                                }
                                            }
                                        }
                                        if (streamingText.isBlank()) {
                                            ThinkingPulseRow(
                                                label = when {
                                                    isSearchingWeb -> strings.searchingWebLabel
                                                    isDeepThinking -> strings.thinkingDeeply
                                                    else -> strings.thinkingLabel
                                                }
                                            )
                                        } else {
                                            MarkdownRenderer(markdown = streamingText)
                                        }
                                        if (streamingCitations.isNotEmpty()) {
                                            SourcesStrip(citations = streamingCitations)
                                        }
                                    }
                                }
                            }
                        }
                    } else if (!isSending && suggestedFollowUps.isNotEmpty() && messages.isNotEmpty()) {
                        item(key = "follow_ups_section") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = if (nexColors.showChatAvatars) 46.dp else 0.dp, top = 2.dp)
                                    .testTag("follow_ups_section"),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Text(
                                    text = strings.followUpsTitle,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = nexColors.textSecondary
                                )
                                suggestedFollowUps.forEachIndexed { idx, suggestion ->
                                    GlassCard(
                                        onClick = { dispatchFollowUp(suggestion) },
                                        shape = RoundedCornerShape(14.dp),
                                        fillColor = if (nexColors.isDark) Color(0x4D2A190E) else Color(0xE6FFFFFF),
                                        borderColor = accent.copy(alpha = 0.36f),
                                        modifier = Modifier.testTag("follow_up_chip_$idx")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = suggestion,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = nexColors.textPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom "Message Clon ai..." Composer Pill with '+' Popover & Inline Voice Recorder
            AskSmarterComposer(
                text = composerText,
                onTextChange = onComposerTextChange,
                onSend = onSend,
                onPlusClick = {},
                onCameraClick = onCameraClick,
                onAttachFileClick = onAttachFileClick,
                onAttachImageClick = onAttachImageClick,
                onToolsClick = onOpenModelSelector,
                onVoiceClick = onVoiceClick,
                onUpgradeClick = onOpenProvidersSettings,
                attachments = pendingAttachments,
                onRemoveAttachment = onRemoveAttachment,
                isListening = isListening,
                isVoicePaused = isVoicePaused,
                voiceElapsedSeconds = voiceElapsedSeconds,
                voiceAmplitudeHistory = voiceAmplitudeHistory,
                onCancelVoice = onCancelVoice,
                onTogglePauseVoice = onTogglePauseVoice,
                onSendVoice = onSendVoice,
                isSending = isSending,
                onStop = onStop,
                isDeepThinking = isDeepThinking,
                onToggleDeepThinking = onToggleDeepThinking,
                isWebSearch = isWebSearch,
                onToggleWebSearch = onToggleWebSearch,
                isCreateImageMode = isCreateImageMode,
                onToggleCreateImageMode = onToggleCreateImageMode,
                isAnalyzeCodeMode = isAnalyzeCodeMode,
                onToggleAnalyzeCodeMode = onToggleAnalyzeCodeMode,
                onOpenLiveVoice = onOpenLiveVoice,
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }

    activeArtifact?.let { artifact ->
        ArtifactCanvasDialog(
            artifact = artifact,
            onDismiss = { activeArtifact = null },
            onAiFollowUp = if (!isSending) ({ prompt -> onSelectFollowUp(prompt) }) else null
        )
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
            containerColor = nexColors.glassElevated,
            titleContentColor = nexColors.textPrimary,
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
                    Text(strings.saveKey, color = accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text(strings.back, color = nexColors.textSecondary)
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
    attachmentSummary: String,
    isEditing: Boolean = false,
    editDraft: String = "",
    canEdit: Boolean = true,
    onStartEdit: () -> Unit = {},
    onEditDraftChange: (String) -> Unit = {},
    onCancelEdit: () -> Unit = {},
    onConfirmEdit: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current
    val bubbleCorner = if (nexColors.bubbleStyle == "sharp") 12.dp else 20.dp
    val bubbleShape = RoundedCornerShape(
        topStart = bubbleCorner,
        topEnd = 6.dp,
        bottomStart = bubbleCorner,
        bottomEnd = bubbleCorner
    )
    val fillBrush = if (nexColors.isDark) {
        Brush.linearGradient(colors = listOf(Color(0xAB4A2A17), Color(0x992D190D)))
    } else {
        Brush.linearGradient(colors = listOf(Color(0xFFF3E2D5), Color(0xFFE7D0BF)))
    }
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            nexColors.warmAccent.copy(alpha = 0.52f),
            Color.White.copy(alpha = if (nexColors.isDark) 0.24f else 0.65f),
            nexColors.emberAccent.copy(alpha = 0.30f)
        )
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 310.dp),
            shape = bubbleShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, borderBrush)
        ) {
            Column(
                modifier = Modifier
                    .background(fillBrush)
                    .padding(horizontal = 15.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (attachmentSummary.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (nexColors.isDark) Color(0x28FFFFFF) else Color(0xCCFFFFFF),
                        border = BorderStroke(0.8.dp, nexColors.warmAccent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "📎 $attachmentSummary",
                            style = MaterialTheme.typography.labelMedium,
                            color = nexColors.warmAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (isEditing) {
                    OutlinedTextField(
                        value = editDraft,
                        onValueChange = onEditDraftChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_user_msg_input"),
                        shape = RoundedCornerShape(14.dp),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = nexColors.textPrimary)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onCancelEdit,
                            modifier = Modifier.testTag("cancel_edit_btn")
                        ) {
                            Text(strings.cancelAction, color = nexColors.textSecondary)
                        }
                        Spacer(Modifier.width(4.dp))
                        Surface(
                            onClick = onConfirmEdit,
                            enabled = editDraft.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            color = NexWarmGold.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, NexWarmGold.copy(alpha = 0.6f)),
                            modifier = Modifier.testTag("save_edit_btn")
                        ) {
                            Text(
                                text = strings.saveAndResend,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = nexColors.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                } else {
                    Text(
                        text = content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = nexColors.textPrimary
                    )
                }
            }
        }

        if (!isEditing && canEdit) {
            Surface(
                onClick = onStartEdit,
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                modifier = Modifier.testTag("edit_user_msg_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = strings.editMessage,
                        tint = nexColors.textMuted,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = strings.editMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = nexColors.textMuted
                    )
                }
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
    versionCount: Int = 1,
    activeVersionIndex: Int = 0,
    reasoningText: String = "",
    citationsJson: String = "",
    searchSuggestionsHtml: String = "",
    onCopy: () -> Unit,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    onSpeak: () -> Unit,
    onRegenerate: (() -> Unit)?,
    onBookmark: (() -> Unit)?,
    onImageClick: (String) -> Unit,
    isTruncated: Boolean = false,
    onContinue: (() -> Unit)? = null,
    onSwitchVersion: ((Int) -> Unit)? = null,
    onTransform: ((ResponseTransformMode) -> Unit)? = null,
    onOpenArtifact: ((NexArtifact) -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current
    val provider = remember(providerId) { AiProviderId.fromId(providerId) }
    var visible by remember(messageId) { mutableStateOf(false) }
    var showTransformMenu by remember(messageId) { mutableStateOf(false) }
    var showReasoning by remember(messageId) { mutableStateOf(false) }
    LaunchedEffect(messageId) { visible = true }

    val bubbleCorner = if (nexColors.bubbleStyle == "sharp") 12.dp else 22.dp
    val bubbleShape = RoundedCornerShape(
        topStart = 6.dp,
        topEnd = bubbleCorner,
        bottomStart = bubbleCorner,
        bottomEnd = bubbleCorner
    )
    val bubbleBrush = when {
        isError && nexColors.isDark -> Brush.linearGradient(listOf(Color(0x884F1818), Color(0x66301010)))
        isError -> Brush.linearGradient(listOf(Color(0xFFFDECEC), Color(0xFFFBE2E2)))
        nexColors.isDark -> Brush.linearGradient(listOf(Color(0xA62B190E), Color(0x94190F09)))
        else -> Brush.linearGradient(listOf(Color(0xF5FFFFFF), Color(0xEBFAF6F2)))
    }
    val bubbleBorder = Brush.linearGradient(
        colors = if (isError) {
            listOf(NexError.copy(alpha = 0.72f), NexError.copy(alpha = 0.30f))
        } else {
            listOf(
                Color.White.copy(alpha = if (nexColors.isDark) 0.36f else 0.75f),
                nexColors.warmAccent.copy(alpha = 0.30f),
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
                if (nexColors.showChatAvatars) {
                    NexAiBotAvatar(size = 36.dp)
                }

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

                        if (reasoningText.isNotBlank() && !isError) {
                            Surface(
                                onClick = { showReasoning = !showReasoning },
                                shape = RoundedCornerShape(12.dp),
                                color = if (nexColors.isDark) Color(0x38000000) else Color(0x14000000),
                                border = BorderStroke(0.8.dp, NexWarmGold.copy(alpha = 0.34f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reasoning_toggle_btn")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Psychology,
                                                contentDescription = strings.reasoningSteps,
                                                tint = NexWarmGold,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = strings.reasoningSteps,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = NexWarmGold
                                            )
                                        }
                                        Icon(
                                            imageVector = if (showReasoning) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = strings.reasoningSteps,
                                            tint = nexColors.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    AnimatedVisibility(visible = showReasoning) {
                                        Text(
                                            text = reasoningText,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 12.sp,
                                                lineHeight = 17.sp
                                            ),
                                            color = nexColors.textSecondary
                                        )
                                    }
                                }
                            }
                        }

                        MarkdownRenderer(
                            markdown = content,
                            onOpenArtifact = onOpenArtifact
                        )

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

                        val citations = remember(messageId, citationsJson) {
                            WebCitationsCodec.decode(citationsJson)
                        }
                        if (citations.isNotEmpty() && !isError) {
                            SourcesStrip(citations = citations)
                        }
                        if (searchSuggestionsHtml.isNotBlank() && !isError) {
                            GoogleSearchEntryPointView(
                                html = searchSuggestionsHtml,
                                label = strings.searchSuggestionsLabel
                            )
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
                        if (onTransform != null && !isError) {
                            IconButton(
                                onClick = { showTransformMenu = !showTransformMenu },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("toggle_transform_menu_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = strings.transformLabel,
                                    tint = if (showTransformMenu) NexWarmGold else nexColors.textSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (versionCount > 1 && onSwitchVersion != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (nexColors.isDark) Color(0x4D1E130D) else Color(0xD8FFFFFF),
                            border = BorderStroke(0.8.dp, nexColors.glassBorderSubtle)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { onSwitchVersion(activeVersionIndex - 1) },
                                    enabled = activeVersionIndex > 0,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .testTag("version_prev_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = strings.previousVersion,
                                        tint = if (activeVersionIndex > 0) nexColors.textPrimary else nexColors.textMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = "${activeVersionIndex + 1}/$versionCount",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = NexWarmGold
                                )
                                IconButton(
                                    onClick = { onSwitchVersion(activeVersionIndex + 1) },
                                    enabled = activeVersionIndex < versionCount - 1,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .testTag("version_next_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = strings.nextVersion,
                                        tint = if (activeVersionIndex < versionCount - 1) nexColors.textPrimary else nexColors.textMuted,
                                        modifier = Modifier.size(16.dp)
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
                            modifier = Modifier.size(34.dp).testTag("regenerate_btn")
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

            AnimatedVisibility(visible = showTransformMenu && onTransform != null && !isError) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 46.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ResponseTransformMode.entries.forEach { mode ->
                        Surface(
                            onClick = {
                                showTransformMenu = false
                                onTransform?.invoke(mode)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (nexColors.isDark) Color(0x662A190E) else Color(0xE6FFFFFF),
                            border = BorderStroke(0.9.dp, NexWarmGold.copy(alpha = 0.42f)),
                            modifier = Modifier.testTag("transform_${mode.id}_btn")
                        ) {
                            Text(
                                text = mode.label(strings.isArabic),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = nexColors.textPrimary,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            if (isTruncated && onContinue != null && !isError) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 46.dp)
                ) {
                    Surface(
                        onClick = onContinue,
                        shape = RoundedCornerShape(16.dp),
                        color = NexWarmGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, NexWarmGold.copy(alpha = 0.50f)),
                        modifier = Modifier.testTag("continue_response_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = strings.continueResponse,
                                tint = NexWarmGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.continueResponse,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = nexColors.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SourcesStrip(
    citations: List<WebCitation>,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current
    val uriHandler = LocalUriHandler.current
    val webAccent = Color(0xFF38BDF8)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .testTag("sources_strip"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = strings.sourcesLabel,
                tint = webAccent,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "${strings.sourcesLabel} (${citations.size})",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = webAccent
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            citations.forEachIndexed { index, citation ->
                Surface(
                    onClick = {
                        runCatching { uriHandler.openUri(citation.url) }
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (nexColors.isDark) Color(0x40111D29) else Color(0xFFEFF8FF),
                    border = BorderStroke(0.8.dp, webAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.testTag("source_chip_$index")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "[${index + 1}]",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = webAccent
                        )
                        Text(
                            text = citation.title.ifBlank { citation.domain }.take(28),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = nexColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Rounded.NorthEast,
                            contentDescription = citation.url,
                            tint = nexColors.textSecondary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoogleSearchEntryPointView(
    html: String,
    label: String
) {
    val nexColors = LocalNexColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = nexColors.textMuted
        )
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(12.dp)),
            factory = { ctx ->
                WebView(ctx).apply {
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    settings.javaScriptEnabled = false
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            val targetUri = request?.url ?: return false
                            runCatching {
                                ctx.startActivity(
                                    Intent(Intent.ACTION_VIEW, targetUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                            return true
                        }
                    }
                }
            },
            update = { webView ->
                webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
            }
        )
    }
}
