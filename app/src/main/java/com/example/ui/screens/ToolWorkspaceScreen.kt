package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.AiAttachment
import com.example.ai.AiProviderId
import com.example.ai.AiToolType
import com.example.ui.ToolWorkspaceState
import com.example.ui.components.ChatAmbientBackground
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.MarkdownRenderer
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNexColors
import com.example.ui.theme.NexEmberOrange
import com.example.ui.theme.NexError
import com.example.ui.theme.NexWarmGold
import java.io.File

@Composable
fun ToolWorkspaceScreen(
    state: ToolWorkspaceState,
    activeProvider: AiProviderId,
    activeModelId: String,
    pendingAttachments: List<AiAttachment>,
    voiceInputText: String,
    isListening: Boolean,
    onBack: () -> Unit,
    onOpenModelSelector: () -> Unit,
    onAttachImageClick: () -> Unit,
    onAttachFileClick: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onVoiceClick: () -> Unit,
    onRunPrompt: (String, Boolean) -> Unit,
    onSpeakResult: (String) -> Unit,
    onBookmarkResult: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current
    val clipboard = LocalClipboardManager.current
    val tool = state.tool

    var inputPrompt by remember(tool, voiceInputText) {
        mutableStateOf(
            if (voiceInputText.isNotBlank()) voiceInputText else when (tool) {
                AiToolType.SPACE_DESIGNER -> "Modern warm walnut living room with floor-to-ceiling glass and sunset ambient cove lighting"
                AiToolType.IMAGE_GEN -> "Futuristic dark glass architectural penthouse overlooking city lights at dusk"
                AiToolType.TRANSLATOR -> ""
                else -> ""
            }
        )
    }
    var targetLang by remember { mutableStateOf("Arabic") }
    var designStyle by remember { mutableStateOf("Warm Luxury") }
    var alsoGenerateVisual by remember { mutableStateOf(tool == AiToolType.SPACE_DESIGNER || tool == AiToolType.IMAGE_GEN) }
    var bookmarkedNotice by remember { mutableStateOf(false) }

    ChatAmbientBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassCircleButton(onClick = onBack, size = 42.dp, testTag = "tool_back_btn") {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = nexColors.textPrimary)
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = tool.title(strings.isArabic),
                        style = MaterialTheme.typography.titleMedium,
                        color = nexColors.textPrimary
                    )
                    Text(
                        text = "${activeProvider.displayName} • $activeModelId",
                        style = MaterialTheme.typography.bodySmall,
                        color = NexWarmGold
                    )
                }
                GlassCircleButton(onClick = onOpenModelSelector, size = 42.dp) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "Switch Model", tint = NexWarmGold)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Space Designer Pro Showcase Gallery
                if (tool == AiToolType.SPACE_DESIGNER) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(
                            R.drawable.img_space_designer_hero_1796575701201,
                            R.drawable.img_space_designer_concept_1796575701274,
                            R.drawable.img_space_designer_lounge_1796575716057
                        ).forEach { resId ->
                            Image(
                                painter = painterResource(id = resId),
                                contentDescription = "Interior design reference",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = 180.dp, height = 112.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Warm Luxury", "Minimalist Oak", "Japandi Zen", "Neo Brutalist").forEach { style ->
                            val selected = style == designStyle
                            Surface(
                                onClick = { designStyle = style },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) NexEmberOrange.copy(alpha = 0.25f) else nexColors.glassFill,
                                border = BorderStroke(1.dp, if (selected) NexWarmGold else nexColors.glassBorderSubtle)
                            ) {
                                Text(
                                    text = style,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = nexColors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                // Translator target language pills
                if (tool == AiToolType.TRANSLATOR) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Arabic", "English", "French", "Spanish", "German", "Japanese").forEach { lang ->
                            val selected = lang == targetLang
                            Surface(
                                onClick = { targetLang = lang },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) NexEmberOrange.copy(alpha = 0.28f) else nexColors.glassFill,
                                border = BorderStroke(1.dp, if (selected) NexWarmGold else nexColors.glassBorderSubtle)
                            ) {
                                Text(
                                    text = "→ $lang",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = nexColors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                // Attachment controls for Vision / PDF / Space Designer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onAttachImageClick,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Photo")
                    }
                    OutlinedButton(
                        onClick = onAttachFileClick,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick PDF / Doc")
                    }
                    GlassCircleButton(onClick = onVoiceClick, size = 46.dp) {
                        Icon(
                            Icons.Rounded.Mic,
                            contentDescription = "Voice dictation",
                            tint = if (isListening) NexEmberOrange else nexColors.textPrimary
                        )
                    }
                }

                if (pendingAttachments.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pendingAttachments.forEach { att ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = NexWarmGold.copy(alpha = 0.18f),
                                onClick = { onRemoveAttachment(att.id) }
                            ) {
                                Text(
                                    text = "✕ ${att.displayName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = nexColors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = inputPrompt,
                    onValueChange = { inputPrompt = it },
                    label = { Text(tool.subtitle(strings.isArabic)) },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tool_prompt_input")
                )

                Button(
                    onClick = {
                        val finalPrompt = when (tool) {
                            AiToolType.TRANSLATOR -> "Translate the following text accurately into $targetLang:\n\n$inputPrompt"
                            AiToolType.SPACE_DESIGNER -> "Style: $designStyle. Request: $inputPrompt"
                            else -> inputPrompt
                        }
                        onRunPrompt(finalPrompt, alsoGenerateVisual || tool == AiToolType.IMAGE_GEN)
                    },
                    enabled = !state.isLoading && (inputPrompt.isNotBlank() || pendingAttachments.isNotEmpty()),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NexEmberOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("tool_run_btn")
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Processing with AI...")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.generate, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (state.errorMessage != null) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = NexError
                    ) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = NexError,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                if (!state.generatedImagePath.isNullOrBlank()) {
                    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                        AsyncImage(
                            model = File(state.generatedImagePath),
                            contentDescription = "Generated AI Visual",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(20.dp))
                        )
                    }
                }

                if (state.outputText.isNotBlank()) {
                    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("AI Result", style = MaterialTheme.typography.labelLarge, color = NexWarmGold)
                                Row {
                                    IconButton(onClick = { clipboard.setText(AnnotatedString(state.outputText)) }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = nexColors.textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onSpeakResult(state.outputText) }) {
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Speak", tint = nexColors.textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = {
                                        onBookmarkResult(tool.title(false), state.outputText)
                                        bookmarkedNotice = true
                                    }) {
                                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save", tint = if (bookmarkedNotice) NexWarmGold else nexColors.textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            MarkdownRenderer(markdown = state.outputText)
                        }
                    }
                }
            }
        }
    }
}
