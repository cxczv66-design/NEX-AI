package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AiProviderId
import com.example.ai.AiProviderRegistry
import com.example.ui.ArenaModelSlot
import com.example.ui.components.ChatAmbientBackground
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.MarkdownRenderer
import com.example.ui.components.ProviderLogoBadge
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNexColors
import com.example.ui.theme.NexEmberOrange
import com.example.ui.theme.NexError
import com.example.ui.theme.NexWarmGold

@Composable
fun ModelArenaScreen(
    arenaSlots: List<ArenaModelSlot>,
    configuredKeysMap: Map<AiProviderId, Boolean>,
    onBack: () -> Unit,
    onRunArena: (String, List<Pair<AiProviderId, String>>) -> Unit,
    onSaveSession: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current
    val clipboard = LocalClipboardManager.current

    val candidateModels = remember {
        listOf(
            AiProviderId.GEMINI to "gemini-4-hydrogen",
            AiProviderId.GEMINI to "gemini-3.5-flash-lite",
            AiProviderId.OPENAI to "gpt-4o-mini",
            AiProviderId.ANTHROPIC to "claude-sonnet-4-20250514",
            AiProviderId.DEEPSEEK to "deepseek-chat",
            AiProviderId.XAI to "grok-3-mini",
            AiProviderId.GROQ to "llama-3.3-70b-versatile",
            AiProviderId.MISTRAL to "mistral-small-latest"
        )
    }

    var selected by remember {
        mutableStateOf(
            setOf(
                AiProviderId.GEMINI to "gemini-4-hydrogen",
                AiProviderId.GEMINI to "gemini-3.5-flash-lite"
            )
        )
    }
    var prompt by remember { mutableStateOf("") }
    var savedBanner by remember { mutableStateOf(false) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassCircleButton(onClick = onBack, size = 42.dp, testTag = "arena_back_btn") {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = nexColors.textPrimary)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(strings.modelArena, style = MaterialTheme.typography.titleMedium, color = nexColors.textPrimary)
                    Text("Independent parallel model inference", style = MaterialTheme.typography.bodySmall, color = NexWarmGold)
                }
                if (arenaSlots.isNotEmpty()) {
                    GlassCircleButton(
                        onClick = {
                            onSaveSession(prompt)
                            savedBanner = true
                        },
                        size = 42.dp
                    ) {
                        Icon(
                            Icons.Rounded.BookmarkAdd,
                            contentDescription = "Save comparison",
                            tint = if (savedBanner) NexWarmGold else nexColors.textPrimary
                        )
                    }
                } else {
                    Spacer(Modifier.size(42.dp))
                }
            }

            // Selectable Model Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(candidateModels) { pair ->
                    val isSelected = pair in selected
                    val hasKey = !pair.first.requiresUserApiKey || (configuredKeysMap[pair.first] == true)
                    Surface(
                        onClick = {
                            selected = if (isSelected && selected.size > 1) selected - pair else selected + pair
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) pair.first.accentColor.copy(alpha = 0.24f) else nexColors.glassFill,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) pair.first.accentColor else nexColors.glassBorderSubtle
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ProviderLogoBadge(provider = pair.first, size = 28.dp)
                            Column {
                                Text(
                                    text = AiProviderRegistry.displayNameForModel(pair.first, pair.second),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = nexColors.textPrimary
                                )
                                Text(
                                    text = if (hasKey) pair.first.displayName else "${pair.first.displayName} (No Key)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (hasKey) nexColors.textSecondary else NexWarmGold
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = prompt,
                onValueChange = {
                    prompt = it
                    savedBanner = false
                },
                placeholder = { Text("Enter one prompt to compare ${selected.size} models simultaneously...") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("arena_prompt_input")
            )

            Button(
                onClick = { onRunArena(prompt, selected.toList()) },
                enabled = prompt.isNotBlank() && selected.isNotEmpty(),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NexEmberOrange),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("arena_compare_btn")
            ) {
                Icon(Icons.Rounded.CompareArrows, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("${strings.compareModels} (${selected.size})", fontWeight = FontWeight.SemiBold)
            }

            // Comparison Results Cards
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (arenaSlots.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Select 2+ models above and submit a prompt to compare responses side by side.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = nexColors.textSecondary
                            )
                        }
                    }
                } else {
                    items(arenaSlots, key = { "${it.providerId.id}_${it.modelId}" }) { slot ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            borderColor = if (slot.errorMessage != null) NexError.copy(alpha = 0.6f) else slot.providerId.accentColor.copy(alpha = 0.6f)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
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
                                        ProviderLogoBadge(provider = slot.providerId, size = 26.dp)
                                        Text(
                                            text = slot.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = slot.providerId.accentColor
                                        )
                                    }
                                    if (slot.responseText.isNotBlank()) {
                                        IconButton(
                                            onClick = { clipboard.setText(AnnotatedString(slot.responseText)) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.ContentCopy,
                                                contentDescription = "Copy response",
                                                tint = nexColors.textSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                when {
                                    slot.isLoading -> {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = NexWarmGold)
                                            Text("Streaming response...", style = MaterialTheme.typography.bodySmall, color = nexColors.textSecondary)
                                        }
                                    }
                                    slot.errorMessage != null -> {
                                        Text(slot.errorMessage, style = MaterialTheme.typography.bodySmall, color = NexError)
                                    }
                                    else -> {
                                        MarkdownRenderer(markdown = slot.responseText)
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
