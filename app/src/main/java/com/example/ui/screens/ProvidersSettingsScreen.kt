package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiModelInfo
import com.example.ai.AiProviderId
import com.example.ai.AiProviderRegistry
import com.example.ai.ConnectionStatus
import com.example.data.local.ProviderConfigEntity
import com.example.ui.components.DashboardAmbientBackground
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.ProviderLogoBadge
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNexColors
import com.example.ui.theme.NexEmberOrange
import com.example.ui.theme.NexError
import com.example.ui.theme.NexSuccess
import com.example.ui.theme.NexWarmGold
import com.example.ui.theme.NexWarning

@Composable
fun ProvidersSettingsScreen(
    providerConfigs: List<ProviderConfigEntity>,
    testingProvider: AiProviderId?,
    defaultProviderId: String,
    defaultModelId: String,
    getApiKey: (AiProviderId) -> String,
    parseModels: (AiProviderId, String) -> List<AiModelInfo>,
    onSaveKey: (AiProviderId, String) -> Unit,
    onRemoveKey: (AiProviderId) -> Unit,
    onTestConnection: (AiProviderId, String?) -> Unit,
    onSetEnabled: (AiProviderId, Boolean) -> Unit,
    onSelectModel: (AiProviderId, String, Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    vaultRecoveryProviders: List<String> = emptyList(),
    onDismissVaultWarning: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current
    val configMap = remember(providerConfigs) { providerConfigs.associateBy { it.providerId } }

    DashboardAmbientBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCircleButton(onClick = onBack, size = 42.dp, testTag = "providers_back_btn") {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = nexColors.textPrimary)
                }
                Column {
                    Text(strings.aiProviders, style = MaterialTheme.typography.titleLarge, color = nexColors.textPrimary)
                    Text(strings.apiProvidersSubtitle, style = MaterialTheme.typography.bodySmall, color = nexColors.textSecondary)
                }
            }

            if (vaultRecoveryProviders.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NexWarning.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, NexWarning.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 4.dp)
                        .testTag("vault_recovery_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = NexWarning,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.vaultRecoveryNotice + vaultRecoveryProviders.joinToString(", "),
                            style = MaterialTheme.typography.bodySmall,
                            color = nexColors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        androidx.compose.material3.TextButton(onClick = onDismissVaultWarning) {
                            Text(strings.cancelAction, color = NexWarmGold)
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(AiProviderId.entries, key = { it.id }) { provider ->
                    val cfg = configMap[provider.id]
                    val models = remember(provider, cfg?.cachedModelsJson) {
                        parseModels(provider, cfg?.cachedModelsJson.orEmpty())
                    }
                    ProviderConfigCard(
                        provider = provider,
                        config = cfg,
                        models = models,
                        initialKey = remember(provider) { getApiKey(provider) },
                        isTesting = testingProvider == provider,
                        isGlobalDefault = defaultProviderId == provider.id,
                        globalDefaultModelId = defaultModelId,
                        onSaveKey = { onSaveKey(provider, it) },
                        onRemoveKey = { onRemoveKey(provider) },
                        onTestConnection = { onTestConnection(provider, it) },
                        onSetEnabled = { onSetEnabled(provider, it) },
                        onSelectModel = { modelId, makeGlobalDefault ->
                            onSelectModel(provider, modelId, makeGlobalDefault)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProviderConfigCard(
    provider: AiProviderId,
    config: ProviderConfigEntity?,
    models: List<AiModelInfo>,
    initialKey: String,
    isTesting: Boolean,
    isGlobalDefault: Boolean,
    globalDefaultModelId: String,
    onSaveKey: (String) -> Unit,
    onRemoveKey: () -> Unit,
    onTestConnection: (String?) -> Unit,
    onSetEnabled: (Boolean) -> Unit,
    onSelectModel: (String, Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current

    var keyInput by remember(provider.id) { mutableStateOf(initialKey) }
    var showKey by remember { mutableStateOf(false) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    val selectedModelId = config?.selectedModelId?.takeIf { it.isNotBlank() }
        ?: AiProviderRegistry.defaultModelFor(provider).id

    val status = try {
        ConnectionStatus.valueOf(config?.connectionStatus ?: ConnectionStatus.UNTESTED.name)
    } catch (_: Exception) {
        ConnectionStatus.UNTESTED
    }

    val statusColor = when (status) {
        ConnectionStatus.CONNECTED, ConnectionStatus.BUILT_IN_READY -> NexSuccess
        ConnectionStatus.AUTH_ERROR, ConnectionStatus.NETWORK_ERROR -> NexError
        ConnectionStatus.RATE_LIMITED -> NexWarning
        ConnectionStatus.UNTESTED -> nexColors.textMuted
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("provider_card_${provider.id}"),
        shape = RoundedCornerShape(22.dp),
        borderColor = if (isGlobalDefault) NexWarmGold.copy(alpha = 0.7f) else nexColors.glassBorderSubtle
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: Provider Logo Badge + Name + Enable Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ProviderLogoBadge(
                        provider = provider,
                        size = 44.dp,
                        isActive = isGlobalDefault || status == ConnectionStatus.CONNECTED || status == ConnectionStatus.BUILT_IN_READY,
                        animated = true
                    )
                    Column {
                        Text(
                            text = provider.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = nexColors.textPrimary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Text(
                                text = config?.statusMessage?.ifBlank { status.name } ?: status.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = statusColor
                            )
                        }
                    }
                }

                Switch(
                    checked = config?.enabled ?: (provider == AiProviderId.GEMINI),
                    onCheckedChange = onSetEnabled
                )
            }

            // API Key Field (optional/built-in for Gemini, required for 11 others)
            if (provider.requiresUserApiKey) {
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it },
                    label = { Text("API Key") },
                    placeholder = { Text(provider.keyPlaceholder) },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(
                                imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Toggle key visibility"
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onSaveKey(keyInput) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NexEmberOrange),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.saveKey, fontSize = 13.sp)
                    }

                    OutlinedButton(
                        onClick = { onTestConnection(keyInput.takeIf { it.isNotBlank() }) },
                        enabled = !isTesting,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.25f)
                    ) {
                        if (isTesting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text(strings.testConnection, fontSize = 13.sp)
                        }
                    }

                    if (keyInput.isNotBlank()) {
                        IconButton(onClick = {
                            keyInput = ""
                            onRemoveKey()
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.removeKey, tint = NexError)
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NexSuccess.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, NexSuccess.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Built-in Firebase AI Logic (No API key needed)",
                            style = MaterialTheme.typography.bodySmall,
                            color = nexColors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { onTestConnection(null) },
                            enabled = !isTesting,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            if (isTesting) CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            else Text("Verify", fontSize = 12.sp)
                        }
                    }
                }
            }

            // Models Dropdown + Set Default Provider/Model
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    Surface(
                        onClick = { dropdownExpanded = true },
                        shape = RoundedCornerShape(12.dp),
                        color = nexColors.glassElevated,
                        border = BorderStroke(1.dp, nexColors.glassBorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.availableModels, style = MaterialTheme.typography.bodySmall, color = nexColors.textMuted)
                                Text(selectedModelId, style = MaterialTheme.typography.labelLarge, color = nexColors.textPrimary)
                            }
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = nexColors.textSecondary)
                        }
                    }

                    DropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false }
                    ) {
                        models.forEach { model ->
                            DropdownMenuItem(
                                text = { Text("${model.displayName} (${model.id})") },
                                onClick = {
                                    dropdownExpanded = false
                                    onSelectModel(model.id, isGlobalDefault)
                                }
                            )
                        }
                    }
                }

                Surface(
                    onClick = { onSelectModel(selectedModelId, true) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isGlobalDefault && globalDefaultModelId == selectedModelId) NexWarmGold.copy(alpha = 0.25f) else nexColors.glassFill,
                    border = BorderStroke(1.dp, if (isGlobalDefault) NexWarmGold else nexColors.glassBorderSubtle)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isGlobalDefault) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = NexWarmGold, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = if (isGlobalDefault) "Default" else "Set Default",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isGlobalDefault) NexWarmGold else nexColors.textPrimary
                        )
                    }
                }
            }
        }
    }
}
