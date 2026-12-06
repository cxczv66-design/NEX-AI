package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AiModelInfo
import com.example.ai.AiProviderId
import com.example.ai.AiProviderRegistry
import com.example.data.local.ProviderConfigEntity
import com.example.ui.theme.LocalNexColors
import com.example.ui.theme.NexSuccess
import com.example.ui.theme.NexWarmGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderModelSelectorSheet(
    activeProvider: AiProviderId,
    activeModelId: String,
    providerConfigs: Map<String, ProviderConfigEntity>,
    configuredKeysMap: Map<AiProviderId, Boolean>,
    parseModels: (AiProviderId, String) -> List<AiModelInfo>,
    onSelectModel: (AiProviderId, String) -> Unit,
    onOpenProvidersSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val nexColors = LocalNexColors.current
    var inspectingProvider by remember { mutableStateOf(activeProvider) }
    val models = remember(inspectingProvider, providerConfigs) {
        val cfg = providerConfigs[inspectingProvider.id]
        if (cfg != null) parseModels(inspectingProvider, cfg.cachedModelsJson)
        else AiProviderRegistry.defaultModelsFor(inspectingProvider)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (nexColors.isDark) Color(0xFF141110) else Color(0xFFFDFBF9),
        contentColor = nexColors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Select AI Provider & Model",
                        style = MaterialTheme.typography.titleLarge,
                        color = nexColors.textPrimary
                    )
                    Text(
                        text = "Switch models seamlessly mid-conversation",
                        style = MaterialTheme.typography.bodySmall,
                        color = nexColors.textSecondary
                    )
                }
                TextButton(onClick = {
                    onDismiss()
                    onOpenProvidersSettings()
                }) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Keys")
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(AiProviderId.entries) { provider ->
                    val isSelected = provider == inspectingProvider
                    val hasReadyKey = !provider.requiresUserApiKey || (configuredKeysMap[provider] == true)
                    Surface(
                        onClick = { inspectingProvider = provider },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) provider.accentColor.copy(alpha = 0.22f) else nexColors.glassFill,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) provider.accentColor else nexColors.glassBorderSubtle
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ProviderLogoBadge(
                                provider = provider,
                                size = 28.dp,
                                isActive = isSelected,
                                animated = true
                            )
                            Text(
                                text = provider.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = nexColors.textPrimary
                            )
                            if (hasReadyKey) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(NexSuccess)
                                )
                            }
                        }
                    }
                }
            }

            val needsKey = inspectingProvider.requiresUserApiKey && configuredKeysMap[inspectingProvider] != true
            if (needsKey) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NexWarmGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, NexWarmGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onDismiss()
                            onOpenProvidersSettings()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Key, contentDescription = null, tint = NexWarmGold)
                        Text(
                            text = "Add your ${inspectingProvider.displayName} API key in AI Providers to chat with these models.",
                            style = MaterialTheme.typography.bodySmall,
                            color = nexColors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.height(270.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(models, key = { it.id }) { model ->
                    val isCurrent = inspectingProvider == activeProvider && model.id == activeModelId
                    Surface(
                        onClick = {
                            onSelectModel(inspectingProvider, model.id)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isCurrent) NexWarmGold.copy(alpha = 0.18f) else nexColors.glassFill,
                        border = BorderStroke(
                            1.dp,
                            if (isCurrent) NexWarmGold else nexColors.glassBorderSubtle
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = model.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = nexColors.textPrimary
                                )
                                Text(
                                    text = buildString {
                                        append(model.id)
                                        append(" • ")
                                        append(model.contextLabel)
                                        if (model.supportsVision) append(" • Vision")
                                        if (model.supportsImageGen) append(" • Image Gen")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = nexColors.textSecondary
                                )
                            }
                            if (isCurrent) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Active",
                                    tint = NexWarmGold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
