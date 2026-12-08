package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.AiToolType
import com.example.ui.components.DashboardAmbientBackground
import com.example.ui.components.GlassCard
import com.example.ui.components.PeachCircleIconButton
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNexColors
import com.example.ui.theme.NexEmberOrange
import com.example.ui.theme.NexPurpleGlow
import com.example.ui.theme.NexWarmGold

@Composable
fun ToolsHubScreen(
    favoriteToolIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onOpenTool: (AiToolType) -> Unit,
    onOpenModelArena: () -> Unit,
    onOpenProviders: () -> Unit,
    onOpenLiveVoice: () -> Unit = {},
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current

    val toolItems = listOf(
        Triple(AiToolType.TRANSLATOR, Icons.Rounded.Translate, Color(0xFF60A5FA)),
        Triple(AiToolType.IMAGE_GEN, Icons.Rounded.Image, Color(0xFFF472B6)),
        Triple(AiToolType.IMAGE_ANALYSIS, Icons.Rounded.ImageSearch, Color(0xFFA855F7)),
        Triple(AiToolType.WRITER, Icons.Rounded.EditNote, Color(0xFFF59E42)),
        Triple(AiToolType.CODING, Icons.Rounded.Code, Color(0xFF34D399)),
        Triple(AiToolType.PDF_ASSISTANT, Icons.Rounded.Description, Color(0xFFF87171)),
        Triple(AiToolType.RESEARCHER, Icons.Rounded.Search, Color(0xFF38BDF8)),
        Triple(AiToolType.VOICE_ASSISTANT, Icons.Rounded.GraphicEq, Color(0xFFFB923C)),
        Triple(AiToolType.SUMMARIZER, Icons.Rounded.Summarize, Color(0xFFFBBF24))
    )

    DashboardAmbientBackground(modifier = modifier) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = 24.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PeachCircleIconButton(
                        onClick = onBack,
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.back,
                        size = 42.dp,
                        iconSize = 20.dp,
                        testTag = "tools_back_btn"
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.toolsEcosystem,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = nexColors.textPrimary
                        )
                        Text(
                            text = "12 specialized AI workspaces & multi-model arena",
                            style = MaterialTheme.typography.bodySmall,
                            color = nexColors.textSecondary
                        )
                    }
                    Surface(
                        onClick = onOpenProviders,
                        shape = RoundedCornerShape(14.dp),
                        color = nexColors.glassFill,
                        border = BorderStroke(1.dp, nexColors.glassBorder)
                    ) {
                        Text(
                            text = "12 APIs",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = nexColors.accentPreset.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Featured: AI Space Designer Pro
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .testTag("tools_space_designer_card"),
                    shape = RoundedCornerShape(22.dp),
                    onClick = { onOpenTool(AiToolType.SPACE_DESIGNER) }
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_space_designer_hero_1796575701201),
                            contentDescription = AiToolType.SPACE_DESIGNER.title(strings.isArabic),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0x22000000), Color(0xCC120D0A))
                                    )
                                )
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomStart),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.Architecture, contentDescription = null, tint = NexWarmGold, modifier = Modifier.size(16.dp))
                                        Text("PRO STUDIO", style = MaterialTheme.typography.labelMedium, color = NexWarmGold)
                                    }
                                    Text(
                                        text = AiToolType.SPACE_DESIGNER.title(strings.isArabic),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White
                                    )
                                    Text(
                                        text = AiToolType.SPACE_DESIGNER.subtitle(strings.isArabic),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                }
                                Icon(Icons.Rounded.NorthEast, contentDescription = null, tint = Color.White)
                            }
                        }
                    }
                }
            }

            // Featured: AI Model Arena
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tools_model_arena_card"),
                    shape = RoundedCornerShape(20.dp),
                    fillColor = if (nexColors.isDark) Color(0x9924182E) else nexColors.glassFill,
                    borderColor = NexPurpleGlow.copy(alpha = 0.55f),
                    onClick = onOpenModelArena
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(colors = listOf(NexPurpleGlow, NexEmberOrange))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.CompareArrows, contentDescription = null, tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.modelArena,
                                style = MaterialTheme.typography.titleMedium,
                                color = nexColors.textPrimary
                            )
                            Text(
                                text = strings.arenaSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = nexColors.textSecondary
                            )
                        }
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = nexColors.accentPreset.primary)
                    }
                }
            }

            // Featured: Interactive Live Voice Studio
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tools_live_voice_card"),
                    shape = RoundedCornerShape(20.dp),
                    fillColor = if (nexColors.isDark) Color(0x991E160F) else nexColors.glassFill,
                    borderColor = nexColors.accentPreset.primary.copy(alpha = 0.55f),
                    onClick = onOpenLiveVoice
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(colors = listOf(nexColors.accentPreset.highlight, nexColors.accentPreset.primary))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.liveVoiceTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = nexColors.textPrimary
                            )
                            Text(
                                text = strings.liveVoiceSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = nexColors.textSecondary
                            )
                        }
                        Icon(Icons.Rounded.NorthEast, contentDescription = null, tint = nexColors.accentPreset.primary)
                    }
                }
            }

            items(toolItems, key = { it.first.id }) { (tool, icon, color) ->
                val isFav = favoriteToolIds.contains(tool.id)
                ToolRowCard(
                    title = tool.title(strings.isArabic),
                    subtitle = tool.subtitle(strings.isArabic),
                    icon = icon,
                    accent = color,
                    isFavorite = isFav,
                    onToggleFavorite = { onToggleFavorite(tool.id) },
                    onClick = { onOpenTool(tool) }
                )
            }
        }
    }
}

@Composable
private fun ToolRowCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    val nexColors = LocalNexColors.current
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tool_card_${title.lowercase().replace(" ", "_")}"),
        shape = RoundedCornerShape(20.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = nexColors.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = nexColors.textSecondary
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "Favorite tool",
                    tint = if (isFavorite) NexWarmGold else nexColors.textMuted
                )
            }
        }
    }
}
