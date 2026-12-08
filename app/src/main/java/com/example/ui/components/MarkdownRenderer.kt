package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.ArtifactExtractor
import com.example.ai.NexArtifact
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexColors
import com.example.ui.theme.NexWarmGold

private sealed interface MarkdownBlock {
    data class Paragraph(val text: String) : MarkdownBlock
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class Bullet(val text: String, val index: String? = null) : MarkdownBlock
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock
    data class TableBlock(val headers: List<String>, val rows: List<List<String>>) : MarkdownBlock
    data class ImageBlock(val query: String, val alt: String, val caption: String) : MarkdownBlock
}

@Composable
fun MarkdownRenderer(
    markdown: String,
    modifier: Modifier = Modifier,
    onOpenArtifact: ((NexArtifact) -> Unit)? = null
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    val nexColors = LocalNexColors.current
    var fallbackArtifact by remember { mutableStateOf<NexArtifact?>(null) }

    SelectionContainer(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            var codeIdx = 0
            blocks.forEach { block ->
                when (block) {
                    is MarkdownBlock.Heading -> {
                        val size = when (block.level) {
                            1 -> 18.sp
                            2 -> 16.sp
                            else -> 15.sp
                        }
                        val styledHeading = remember(block.text, nexColors.warmAccent) {
                            parseInlineStyles(block.text, nexColors.warmAccent)
                        }
                        Text(
                            text = styledHeading,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = size,
                                fontWeight = FontWeight.Bold
                            ),
                            color = nexColors.textPrimary
                        )
                    }
                    is MarkdownBlock.Paragraph -> {
                        val styledParagraph = remember(block.text, nexColors.warmAccent) {
                            parseInlineStyles(block.text, nexColors.warmAccent)
                        }
                        Text(
                            text = styledParagraph,
                            style = MaterialTheme.typography.bodyMedium,
                            color = nexColors.textPrimary
                        )
                    }
                    is MarkdownBlock.Bullet -> {
                        val styledBullet = remember(block.text, nexColors.warmAccent) {
                            parseInlineStyles(block.text, nexColors.warmAccent)
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = block.index ?: "•",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = nexColors.warmAccent,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Text(
                                text = styledBullet,
                                style = MaterialTheme.typography.bodyMedium,
                                color = nexColors.textPrimary
                            )
                        }
                    }
                    is MarkdownBlock.CodeBlock -> {
                        val currentCodeIdx = codeIdx++
                        CodeBlockCard(
                            language = block.language,
                            code = block.code,
                            index = currentCodeIdx,
                            onPreviewClick = { artifact ->
                                if (onOpenArtifact != null) {
                                    onOpenArtifact(artifact)
                                } else {
                                    fallbackArtifact = artifact
                                }
                            }
                        )
                    }
                    is MarkdownBlock.TableBlock -> {
                        MarkdownTableCard(headers = block.headers, rows = block.rows)
                    }
                    is MarkdownBlock.ImageBlock -> {
                        ReplyImageCard(
                            query = block.query,
                            alt = block.alt,
                            caption = block.caption
                        )
                    }
                }
            }
        }
    }

    fallbackArtifact?.let { artifact ->
        ArtifactCanvasDialog(
            artifact = artifact,
            onDismiss = { fallbackArtifact = null }
        )
    }
}

@Composable
private fun CodeBlockCard(
    language: String,
    code: String,
    index: Int,
    onPreviewClick: (NexArtifact) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val nexColors = LocalNexColors.current
    val strings = LocalAppStrings.current
    val canPreview = remember(language, code) { ArtifactExtractor.isPreviewEligible(language, code) }
    val kind = remember(language, code) { ArtifactExtractor.classify(language, code) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xE60B0C12))
            .border(1.dp, nexColors.glassBorderSubtle, RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF171822))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = language.ifBlank { "code" }.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = NexWarmGold
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (canPreview) {
                    Surface(
                        onClick = { onPreviewClick(ArtifactExtractor.buildArtifact(language, code, index)) },
                        shape = RoundedCornerShape(10.dp),
                        color = NexWarmGold.copy(alpha = 0.16f),
                        border = BorderStroke(0.8.dp, NexWarmGold.copy(alpha = 0.50f)),
                        modifier = Modifier.testTag("code_preview_btn_$index")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (kind.supportsLivePreview) Icons.Rounded.PlayArrow else Icons.Rounded.Visibility,
                                contentDescription = strings.artifactCanvasLabel,
                                tint = NexWarmGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (kind.supportsLivePreview) strings.previewModeLabel else strings.artifactCanvasLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = NexWarmGold
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { clipboard.setText(AnnotatedString(code)) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy code",
                        tint = Color(0xFFB8B4B0),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        val highlightedCode = remember(code) { highlightSyntax(code) }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(12.dp)
        ) {
            Text(
                text = highlightedCode,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    lineHeight = 18.sp
                )
            )
        }
    }
}

@Composable
private fun MarkdownTableCard(headers: List<String>, rows: List<List<String>>) {
    val nexColors = LocalNexColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (nexColors.isDark) Color(0x66120E0C) else Color(0xFFFAF1E8))
            .border(1.dp, nexColors.glassBorderSubtle, RoundedCornerShape(12.dp))
            .horizontalScroll(rememberScrollState())
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier
                .background(nexColors.peachCircle, RoundedCornerShape(8.dp))
                .padding(vertical = 6.dp, horizontal = 8.dp)
        ) {
            headers.forEach { header ->
                Text(
                    text = header,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = nexColors.warmAccent,
                    modifier = Modifier.width(120.dp).padding(end = 8.dp)
                )
            }
        }
        rows.forEach { row ->
            HorizontalDivider(color = nexColors.glassBorderSubtle, thickness = 0.5.dp)
            Row(modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp)) {
                headers.indices.forEach { idx ->
                    Text(
                        text = row.getOrElse(idx) { "" },
                        style = MaterialTheme.typography.bodySmall,
                        color = nexColors.textPrimary,
                        modifier = Modifier.width(120.dp).padding(end = 8.dp)
                    )
                }
            }
        }
    }
}

private fun parseMarkdownBlocks(raw: String): List<MarkdownBlock> {
    val lines = raw.replace("\r\n", "\n").split("\n")
    val blocks = mutableListOf<MarkdownBlock>()
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()

        if (trimmed.isEmpty()) {
            i++
            continue
        }

        // Fenced code block
        if (trimmed.startsWith("```")) {
            val lang = trimmed.removePrefix("```").trim()
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeLines.add(lines[i])
                i++
            }
            if (i < lines.size) i++
            blocks.add(MarkdownBlock.CodeBlock(lang, codeLines.joinToString("\n")))
            continue
        }

        // Markdown Table
        if (trimmed.startsWith("|") && i + 1 < lines.size && lines[i + 1].trim().matches(Regex("^\\|?[\\s:\\-|]+\\|?$"))) {
            val headers = trimmed.trim('|').split("|").map { it.trim() }
            i += 2
            val rows = mutableListOf<List<String>>()
            while (i < lines.size && lines[i].trim().startsWith("|")) {
                rows.add(lines[i].trim().trim('|').split("|").map { it.trim() })
                i++
            }
            blocks.add(MarkdownBlock.TableBlock(headers, rows))
            continue
        }

        // Headings
        val headingMatch = Regex("^(#{1,3})\\s+(.+)$").find(trimmed)
        if (headingMatch != null) {
            blocks.add(
                MarkdownBlock.Heading(
                    level = headingMatch.groupValues[1].length,
                    text = headingMatch.groupValues[2]
                )
            )
            i++
            continue
        }

        // Bullet or numbered list
        val bulletMatch = Regex("^[-*]\\s+(.+)$").find(trimmed)
        if (bulletMatch != null) {
            blocks.add(MarkdownBlock.Bullet(bulletMatch.groupValues[1]))
            i++
            continue
        }
        val numMatch = Regex("^(\\d+\\.)\\s+(.+)$").find(trimmed)
        if (numMatch != null) {
            blocks.add(MarkdownBlock.Bullet(numMatch.groupValues[2], index = numMatch.groupValues[1]))
            i++
            continue
        }

        // Image tag: ![alt](query_or_caption)
        val imgMatch = Regex("^!\\[([^\\]]*)\\]\\(([^)]+)\\)$").find(trimmed)
        if (imgMatch != null) {
            val alt = imgMatch.groupValues[1].trim()
            val target = imgMatch.groupValues[2].trim()
            val query = if (target.startsWith("http", ignoreCase = true)) alt.ifBlank { target } else target
            if (query.isNotBlank()) {
                blocks.add(MarkdownBlock.ImageBlock(query = query, alt = alt, caption = alt))
                i++
                continue
            }
        }

        // Paragraph accumulation
        val para = mutableListOf(trimmed)
        i++
        while (i < lines.size) {
            val next = lines[i].trim()
            if (next.isEmpty() || next.startsWith("```") || next.startsWith("#") ||
                next.startsWith("- ") || next.startsWith("* ") || next.startsWith("|") ||
                next.startsWith("![") || next.matches(Regex("^\\d+\\.\\s+.*"))
            ) {
                break
            }
            para.add(next)
            i++
        }
        blocks.add(MarkdownBlock.Paragraph(para.joinToString("\n")))
    }
    return blocks
}

private fun parseInlineStyles(text: String, accent: Color): AnnotatedString = buildAnnotatedString {
    val tokenRegex = Regex("(\\*\\*[^*]+\\*\\*|`[^`]+`|\\*[^*]+\\*)")
    var lastIdx = 0
    for (match in tokenRegex.findAll(text)) {
        if (match.range.first > lastIdx) {
            append(text.substring(lastIdx, match.range.first))
        }
        val token = match.value
        when {
            token.startsWith("**") && token.endsWith("**") -> {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(token.removeSurrounding("**"))
                }
            }
            token.startsWith("`") && token.endsWith("`") -> {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        color = accent,
                        background = accent.copy(alpha = 0.12f)
                    )
                ) {
                    append(" ${token.removeSurrounding("`")} ")
                }
            }
            token.startsWith("*") && token.endsWith("*") -> {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(token.removeSurrounding("*"))
                }
            }
            else -> append(token)
        }
        lastIdx = match.range.last + 1
    }
    if (lastIdx < text.length) {
        append(text.substring(lastIdx))
    }
}

private val KEYWORDS = setOf(
    "fun", "val", "var", "class", "object", "interface", "return", "if", "else", "when",
    "for", "while", "import", "package", "suspend", "private", "public", "override",
    "def", "async", "await", "const", "let", "function", "export", "from", "true", "false", "null"
)

private fun highlightSyntax(code: String): AnnotatedString = buildAnnotatedString {
    val tokenRegex = Regex("(\"[^\"]*\"|'[^']*'|//.*|#.*|\\b\\d+(?:\\.\\d+)?\\b|\\b[A-Za-z_][A-Za-z0-9_]*\\b)")
    var idx = 0
    for (match in tokenRegex.findAll(code)) {
        if (match.range.first > idx) {
            withStyle(SpanStyle(color = Color(0xFFE5E0DC))) {
                append(code.substring(idx, match.range.first))
            }
        }
        val tok = match.value
        val color = when {
            tok.startsWith("//") || tok.startsWith("#") -> Color(0xFF7D8590)
            tok.startsWith("\"") || tok.startsWith("'") -> Color(0xFFA5D6FF)
            tok in KEYWORDS -> Color(0xFFFF7B72)
            tok.firstOrNull()?.isDigit() == true -> Color(0xFF79C0FF)
            tok.firstOrNull()?.isUpperCase() == true -> Color(0xFFFFA657)
            else -> Color(0xFFE6EDF3)
        }
        withStyle(SpanStyle(color = color)) { append(tok) }
        idx = match.range.last + 1
    }
    if (idx < code.length) {
        withStyle(SpanStyle(color = Color(0xFFE5E0DC))) {
            append(code.substring(idx))
        }
    }
}
