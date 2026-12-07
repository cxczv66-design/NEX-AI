package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ai.ArtifactExtractor
import com.example.ai.ArtifactKind
import com.example.ai.NexArtifact
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexColors
import com.example.ui.theme.NexSuccess
import com.example.ui.theme.NexWarmGold
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun ArtifactCanvasDialog(
    artifact: NexArtifact,
    onDismiss: () -> Unit,
    onAiFollowUp: ((String) -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var showPreview by remember(artifact.id) { mutableStateOf(artifact.kind.supportsLivePreview) }
    var copied by remember(artifact.id) { mutableStateOf(false) }
    var savedToast by remember(artifact.id) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800)
            copied = false
        }
    }
    LaunchedEffect(savedToast) {
        if (savedToast) {
            delay(2500)
            savedToast = false
        }
    }

    val saveDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(artifact.kind.mimeType)
    ) { uri ->
        if (uri != null) {
            runCatching {
                val payload = if (artifact.kind == ArtifactKind.MERMAID) {
                    ArtifactExtractor.buildOfflineMermaidHtml(artifact.content)
                } else {
                    artifact.content
                }
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(payload.toByteArray(Charsets.UTF_8))
                }
                savedToast = true
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFA120C08), Color(0xFA1D120C), Color(0xFA0E0A08))
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("artifact_canvas_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xE618120F))
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            colors = listOf(NexWarmGold.copy(alpha = 0.50f), nexColors.glassBorderSubtle)
                        ),
                        RoundedCornerShape(24.dp)
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(NexWarmGold.copy(alpha = 0.16f))
                                .border(1.dp, NexWarmGold.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = iconForArtifactKind(artifact.kind),
                                contentDescription = artifact.kind.label(strings.isArabic),
                                tint = NexWarmGold,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = artifact.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${artifact.kind.label(strings.isArabic)} • .${artifact.fileExtension}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NexWarmGold
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("artifact_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.cancelAction,
                            tint = Color.White
                        )
                    }
                }

                // Mode Switcher (Preview <-> Code) when live preview is supported
                if (artifact.kind.supportsLivePreview) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF100C0A))
                            .border(0.8.dp, nexColors.glassBorderSubtle, RoundedCornerShape(14.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ModeTabChip(
                            selected = showPreview,
                            label = strings.previewModeLabel,
                            icon = Icons.Rounded.Visibility,
                            onClick = { showPreview = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("artifact_mode_preview_btn")
                        )
                        ModeTabChip(
                            selected = !showPreview,
                            label = strings.codeModeLabel,
                            icon = Icons.Rounded.Code,
                            onClick = { showPreview = false },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("artifact_mode_code_btn")
                        )
                    }
                }

                // Main Viewport
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF0C0B0F))
                        .border(1.dp, nexColors.glassBorderSubtle, RoundedCornerShape(18.dp))
                ) {
                    if (showPreview && artifact.kind.supportsLivePreview) {
                        ArtifactLiveViewport(artifact = artifact)
                    } else {
                        ArtifactCodeViewport(code = artifact.content)
                    }
                }

                // AI Canvas Quick Follow-up Chips
                if (onAiFollowUp != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val quickPrompts = listOf(
                            Triple(
                                strings.improveArtifactLabel,
                                Icons.Rounded.AutoAwesome,
                                if (strings.isArabic) {
                                    "حسّن هذا الـ ${artifact.language} واجعله أكثر احترافية وأناقة مع الحفاظ على الوظيفة الأساسية:\n\n```${artifact.language}\n${artifact.content.take(3500)}\n```"
                                } else {
                                    "Improve and polish this ${artifact.language} artifact for higher quality, clarity, and visual/code craftsmanship:\n\n```${artifact.language}\n${artifact.content.take(3500)}\n```"
                                }
                            ),
                            Triple(
                                strings.fixArtifactLabel,
                                Icons.Rounded.Build,
                                if (strings.isArabic) {
                                    "راجع هذا الـ ${artifact.language} واكتشف أي أخطاء أو حالات حدية وأعد كتابته بنسخة محسنة وخالية من الأخطاء:\n\n```${artifact.language}\n${artifact.content.take(3500)}\n```"
                                } else {
                                    "Audit this ${artifact.language} artifact for bugs or edge cases and return a clean, fixed version:\n\n```${artifact.language}\n${artifact.content.take(3500)}\n```"
                                }
                            ),
                            Triple(
                                strings.explainArtifactLabel,
                                Icons.Rounded.Description,
                                if (strings.isArabic) {
                                    "اشرح لي كيف يعمل هذا الـ ${artifact.language} خطوة بخطوة:\n\n```${artifact.language}\n${artifact.content.take(3500)}\n```"
                                } else {
                                    "Explain how this ${artifact.language} artifact works step by step:\n\n```${artifact.language}\n${artifact.content.take(3500)}\n```"
                                }
                            )
                        )
                        quickPrompts.forEachIndexed { idx, (label, icon, prompt) ->
                            Surface(
                                onClick = {
                                    onDismiss()
                                    onAiFollowUp(prompt)
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0x4D2A190E),
                                border = BorderStroke(0.9.dp, NexWarmGold.copy(alpha = 0.45f)),
                                modifier = Modifier.testTag("artifact_ai_chip_$idx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(icon, contentDescription = label, tint = NexWarmGold, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Utility Bar (Copy, Save, Share)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArtifactToolbarButton(
                        icon = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        label = if (copied) strings.copiedAction else strings.copyAction,
                        tint = if (copied) NexSuccess else NexWarmGold,
                        onClick = {
                            clipboard.setText(AnnotatedString(artifact.content))
                            copied = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("artifact_copy_btn")
                    )
                    ArtifactToolbarButton(
                        icon = if (savedToast) Icons.Rounded.Check else Icons.Rounded.Download,
                        label = if (savedToast) strings.fileSavedLabel else strings.saveFileLabel,
                        tint = if (savedToast) NexSuccess else Color(0xFF38BDF8),
                        onClick = { saveDocLauncher.launch(artifact.suggestedFileName) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("artifact_save_btn")
                    )
                    ArtifactToolbarButton(
                        icon = Icons.Rounded.Share,
                        label = strings.shareFileLabel,
                        tint = Color(0xFFD5CFC9),
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, artifact.title)
                                putExtra(Intent.EXTRA_TEXT, artifact.content)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(sendIntent, artifact.title))
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("artifact_share_btn")
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeTabChip(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        color = if (selected) NexWarmGold.copy(alpha = 0.22f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, NexWarmGold.copy(alpha = 0.65f)) else null,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) NexWarmGold else Color(0xFFB0A8A0),
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 12.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) Color.White else Color(0xFFB0A8A0)
            )
        }
    }
}

@Composable
private fun ArtifactToolbarButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color(0x28FFFFFF),
        border = BorderStroke(0.8.dp, tint.copy(alpha = 0.42f)),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ArtifactLiveViewport(artifact: NexArtifact) {
    when (artifact.kind) {
        ArtifactKind.HTML, ArtifactKind.SVG, ArtifactKind.MERMAID -> {
            val htmlPayload = remember(artifact.id, artifact.content) {
                when (artifact.kind) {
                    ArtifactKind.HTML -> artifact.content
                    ArtifactKind.SVG -> ArtifactExtractor.wrapSvgAsHtml(artifact.content)
                    ArtifactKind.MERMAID -> ArtifactExtractor.buildOfflineMermaidHtml(artifact.content)
                    else -> artifact.content
                }
            }
            val enableJs = artifact.kind == ArtifactKind.HTML
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        setBackgroundColor(android.graphics.Color.parseColor("#0C0B0F"))
                        settings.javaScriptEnabled = enableJs
                        settings.domStorageEnabled = enableJs
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val targetUri = request?.url ?: return false
                                val scheme = targetUri.scheme?.lowercase().orEmpty()
                                if (scheme == "http" || scheme == "https") {
                                    runCatching {
                                        ctx.startActivity(
                                            Intent(Intent.ACTION_VIEW, targetUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                    return true
                                }
                                return false
                            }
                        }
                    }
                },
                update = { webView ->
                    webView.loadDataWithBaseURL("https://nexai.local/", htmlPayload, "text/html", "UTF-8", null)
                }
            )
        }

        ArtifactKind.CSV -> {
            val table = remember(artifact.content) { ArtifactExtractor.parseCsv(artifact.content) }
            if (table == null) {
                ArtifactCodeViewport(code = artifact.content)
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .background(NexWarmGold.copy(alpha = 0.22f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        table.headers.forEach { h ->
                            Text(
                                text = h,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = NexWarmGold,
                                modifier = Modifier
                                    .width(140.dp)
                                    .padding(end = 8.dp)
                            )
                        }
                    }
                    table.rows.forEach { row ->
                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f), thickness = 0.6.dp)
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            table.headers.indices.forEach { idx ->
                                Text(
                                    text = row.getOrElse(idx) { "" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFEAE5E0),
                                    modifier = Modifier
                                        .width(140.dp)
                                        .padding(end = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        ArtifactKind.JSON -> {
            val formatted = remember(artifact.content) {
                val raw = artifact.content.trim()
                runCatching {
                    when {
                        raw.startsWith("{") -> JSONObject(raw).toString(2)
                        raw.startsWith("[") -> JSONArray(raw).toString(2)
                        else -> raw
                    }
                }.getOrDefault(raw)
            }
            ArtifactCodeViewport(code = formatted)
        }

        ArtifactKind.MARKDOWN -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                MarkdownRenderer(markdown = artifact.content)
            }
        }

        ArtifactKind.CODE -> {
            ArtifactCodeViewport(code = artifact.content)
        }
    }
}

@Composable
private fun ArtifactCodeViewport(code: String) {
    val lines = remember(code) { code.replace("\r\n", "\n").split("\n") }
    SelectionContainer {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .horizontalScroll(rememberScrollState())
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(horizontalAlignment = Alignment.End) {
                lines.forEachIndexed { index, _ ->
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.5.sp,
                            lineHeight = 18.sp
                        ),
                        color = Color(0xFF6E7681)
                    )
                }
            }
            Column {
                lines.forEach { line ->
                    Text(
                        text = line.ifEmpty { " " },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        ),
                        color = Color(0xFFE6EDF3)
                    )
                }
            }
        }
    }
}

private fun iconForArtifactKind(kind: ArtifactKind) = when (kind) {
    ArtifactKind.HTML -> Icons.Rounded.Web
    ArtifactKind.SVG -> Icons.Rounded.AutoAwesome
    ArtifactKind.MERMAID -> Icons.Rounded.Hub
    ArtifactKind.CSV -> Icons.Rounded.TableChart
    ArtifactKind.JSON -> Icons.Rounded.Code
    ArtifactKind.MARKDOWN -> Icons.Rounded.Description
    ArtifactKind.CODE -> Icons.Rounded.Code
}
