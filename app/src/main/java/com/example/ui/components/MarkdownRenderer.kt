package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexColors
import com.example.ui.theme.NexWarmGold

private sealed interface MarkdownBlock {
    data class Paragraph(val text: String) : MarkdownBlock
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class Bullet(
        val text: String,
        val marker: String = "•",
        val depth: Int = 0,
        val isTask: Boolean = false,
        val isChecked: Boolean = false
    ) : MarkdownBlock
    data class Quote(val text: String) : MarkdownBlock
    data class Image(val description: String, val url: String) : MarkdownBlock
    data object Divider : MarkdownBlock
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock
    data class TableBlock(val headers: List<String>, val rows: List<List<String>>) : MarkdownBlock
}

@Composable
fun MarkdownRenderer(
    markdown: String,
    modifier: Modifier = Modifier
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    val nexColors = LocalNexColors.current

    SelectionContainer(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            blocks.forEach { block ->
                when (block) {
                    is MarkdownBlock.Heading -> {
                        val headingSize = when (block.level) {
                            1 -> 21.sp
                            2 -> 18.sp
                            3 -> 16.sp
                            else -> 15.sp
                        }
                        val headingColor = when (block.level) {
                            1 -> nexColors.textPrimary
                            2 -> nexColors.warmAccent
                            else -> nexColors.textPrimary
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = if (block.level <= 2) 5.dp else 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(if (block.level <= 2) 3.dp else 2.dp)
                                    .height(if (block.level <= 2) 23.dp else 18.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(nexColors.warmAccent.copy(alpha = if (block.level <= 2) 0.95f else 0.58f))
                            )
                            Text(
                                text = parseInlineStyles(block.text, nexColors.warmAccent),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = headingSize,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = (headingSize.value * 1.35f).sp
                                ),
                                color = headingColor
                            )
                        }
                    }
                    is MarkdownBlock.Paragraph -> {
                        Text(
                            text = parseInlineStyles(block.text, nexColors.warmAccent),
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
                            color = nexColors.textPrimary
                        )
                    }
                    is MarkdownBlock.Bullet -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = (block.depth * 14).dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (block.isTask) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 3.dp)
                                        .size(16.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (block.isChecked) nexColors.warmAccent.copy(alpha = 0.18f) else Color.Transparent)
                                        .border(1.dp, nexColors.warmAccent.copy(alpha = 0.8f), RoundedCornerShape(4.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (block.isChecked) {
                                        Text("✓", color = nexColors.warmAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            } else {
                                Text(
                                    text = block.marker,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = nexColors.warmAccent,
                                    modifier = Modifier.width(22.dp)
                                )
                            }
                            Text(
                                text = parseInlineStyles(block.text, nexColors.warmAccent),
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                color = nexColors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    is MarkdownBlock.Quote -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(nexColors.warmAccent.copy(alpha = 0.075f))
                                .padding(11.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(nexColors.warmAccent)
                            )
                            Text(
                                text = parseInlineStyles(block.text, nexColors.warmAccent),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontStyle = FontStyle.Italic,
                                    lineHeight = 22.sp
                                ),
                                color = nexColors.textPrimary
                            )
                        }
                    }
                    is MarkdownBlock.Image -> {
                        AsyncImage(
                            model = block.url,
                            contentDescription = block.description.ifBlank { "AI response image" },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, nexColors.glassBorderSubtle, RoundedCornerShape(14.dp))
                        )
                    }
                    MarkdownBlock.Divider -> {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 3.dp),
                            color = nexColors.glassBorderSubtle,
                            thickness = 1.dp
                        )
                    }
                    is MarkdownBlock.CodeBlock -> CodeBlockCard(language = block.language, code = block.code)
                    is MarkdownBlock.TableBlock -> MarkdownTableCard(headers = block.headers, rows = block.rows)
                }
            }
        }
    }
}

@Composable
private fun CodeBlockCard(language: String, code: String) {
    val clipboard = LocalClipboardManager.current
    val nexColors = LocalNexColors.current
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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(12.dp)
        ) {
            Text(
                text = highlightSyntax(code),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    lineHeight = 19.sp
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
            .background(Color(0x66120E0C))
            .border(1.dp, nexColors.glassBorderSubtle, RoundedCornerShape(12.dp))
            .horizontalScroll(rememberScrollState())
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier
                .background(Color(0x44F5A24B), RoundedCornerShape(8.dp))
                .padding(vertical = 7.dp, horizontal = 8.dp)
        ) {
            headers.forEach { header ->
                Text(
                    text = header,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = NexWarmGold,
                    modifier = Modifier.width(124.dp).padding(end = 8.dp)
                )
            }
        }
        rows.forEach { row ->
            HorizontalDivider(color = nexColors.glassBorderSubtle, thickness = 0.5.dp)
            Row(modifier = Modifier.padding(vertical = 7.dp, horizontal = 8.dp)) {
                headers.indices.forEach { idx ->
                    Text(
                        text = row.getOrElse(idx) { "" },
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = nexColors.textPrimary,
                        modifier = Modifier.width(124.dp).padding(end = 8.dp)
                    )
                }
            }
        }
    }
}

private fun parseMarkdownBlocks(raw: String): List<MarkdownBlock> {
    val lines = raw.replace("\r\n", "\n").replace('\r', '\n').split('\n')
    val blocks = mutableListOf<MarkdownBlock>()
    var i = 0

    fun isTableSeparator(value: String): Boolean =
        value.matches(Regex("^\\|?[\\s:|\\-]+\\|?$")) && value.contains('-')

    fun isHorizontalRule(value: String): Boolean =
        value.matches(Regex("^(\\*\\s*){3,}$|^(-\\s*){3,}$|^(_\\s*){3,}$"))

    fun isListLine(value: String): Boolean =
        Regex("^(?:[-*+]\\s+|\\d+[.)]\\s+)").containsMatchIn(value)

    fun isBlockStart(value: String): Boolean =
        value.isBlank() || value.startsWith("```") ||
            Regex("^#{1,6}\\s+").containsMatchIn(value) ||
            value.startsWith(">") || value.startsWith("|") || value.startsWith("![") ||
            isListLine(value) || isHorizontalRule(value)

    while (i < lines.size) {
        val original = lines[i]
        val trimmed = original.trim()
        if (trimmed.isEmpty()) {
            i++
            continue
        }

        if (trimmed.startsWith("```")) {
            val language = trimmed.removePrefix("```").trim()
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeLines.add(lines[i])
                i++
            }
            if (i < lines.size) i++
            blocks.add(MarkdownBlock.CodeBlock(language, codeLines.joinToString("\n")))
            continue
        }

        if (trimmed.startsWith("|") && i + 1 < lines.size && isTableSeparator(lines[i + 1].trim())) {
            val headers = splitTableRow(trimmed)
            i += 2
            val rows = mutableListOf<List<String>>()
            while (i < lines.size && lines[i].trim().startsWith("|")) {
                rows.add(splitTableRow(lines[i].trim()))
                i++
            }
            blocks.add(MarkdownBlock.TableBlock(headers, rows))
            continue
        }

        if (isHorizontalRule(trimmed)) {
            blocks.add(MarkdownBlock.Divider)
            i++
            continue
        }

        val imageMatch = Regex("^!\\[([^]]*)]\\((https?://[^\\s)]+)(?:\\s+\"[^\"]*\")?\\)$").find(trimmed)
        if (imageMatch != null) {
            blocks.add(MarkdownBlock.Image(imageMatch.groupValues[1], imageMatch.groupValues[2]))
            i++
            continue
        }

        val headingMatch = Regex("^(#{1,6})\\s+(.+?)\\s*#*$").find(trimmed)
        if (headingMatch != null) {
            blocks.add(MarkdownBlock.Heading(headingMatch.groupValues[1].length, headingMatch.groupValues[2]))
            i++
            continue
        }

        if (trimmed.startsWith(">")) {
            val quoteLines = mutableListOf<String>()
            while (i < lines.size && lines[i].trim().startsWith(">")) {
                quoteLines.add(lines[i].trim().removePrefix(">").trimStart())
                i++
            }
            blocks.add(MarkdownBlock.Quote(quoteLines.joinToString("\n")))
            continue
        }

        val listMatch = Regex("^(\\s*)([-*+]\\s+|\\d+[.)]\\s+)(.+)$").find(original)
        if (listMatch != null) {
            val indent = listMatch.groupValues[1].length
            val marker = listMatch.groupValues[2].trim()
            var itemText = listMatch.groupValues[3].trim()
            val taskMatch = Regex("^\\[([ xX])\\]\\s*(.*)$").find(itemText)
            val isTask = taskMatch != null
            val isChecked = taskMatch?.groupValues?.get(1)?.lowercase() == "x"
            if (taskMatch != null) itemText = taskMatch.groupValues[2]
            val displayMarker = if (marker.firstOrNull()?.isDigit() == true) marker else "•"
            blocks.add(
                MarkdownBlock.Bullet(
                    text = itemText,
                    marker = displayMarker,
                    depth = (indent / 2).coerceAtMost(4),
                    isTask = isTask,
                    isChecked = isChecked
                )
            )
            i++
            continue
        }

        val paragraph = mutableListOf(trimmed)
        i++
        while (i < lines.size && !isBlockStart(lines[i].trim())) {
            paragraph.add(lines[i].trim())
            i++
        }
        blocks.add(MarkdownBlock.Paragraph(paragraph.joinToString("\n")))
    }
    return blocks
}

private fun splitTableRow(row: String): List<String> =
    row.trim().removePrefix("|").removeSuffix("|").split("|").map { it.trim() }

private fun parseInlineStyles(text: String, accent: Color): AnnotatedString = buildAnnotatedString {
    val tokenRegex = Regex("(\\*\\*\\*.+?\\*\\*\\*|___?_.+?___?|\\*\\*.+?\\*\\*|__.+?__|~~.+?~~|`[^`]+`|\\*[^*]+\\*|_[^_]+_)")
    var lastIndex = 0
    for (match in tokenRegex.findAll(text)) {
        if (match.range.first > lastIndex) append(text.substring(lastIndex, match.range.first))
        val token = match.value
        when {
            (token.startsWith("***") && token.endsWith("***")) || (token.startsWith("___") && token.endsWith("___")) ->
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)) {
                    append(token.drop(3).dropLast(3))
                }
            (token.startsWith("**") && token.endsWith("**")) || (token.startsWith("__") && token.endsWith("__")) ->
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(token.drop(2).dropLast(2)) }
            token.startsWith("~~") && token.endsWith("~~") ->
                withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) { append(token.drop(2).dropLast(2)) }
            token.startsWith("`") && token.endsWith("`") ->
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        color = accent,
                        background = Color(0x22FFFFFF)
                    )
                ) { append(" ${token.removeSurrounding("`")} ") }
            (token.startsWith("*") && token.endsWith("*")) || (token.startsWith("_") && token.endsWith("_")) ->
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(token.drop(1).dropLast(1)) }
            else -> append(token)
        }
        lastIndex = match.range.last + 1
    }
    if (lastIndex < text.length) append(text.substring(lastIndex))
}

private val KEYWORDS = setOf(
    "fun", "val", "var", "class", "object", "interface", "return", "if", "else", "when",
    "for", "while", "import", "package", "suspend", "private", "public", "override",
    "def", "async", "await", "const", "let", "function", "export", "from", "true", "false", "null"
)

private fun highlightSyntax(code: String): AnnotatedString = buildAnnotatedString {
    val tokenRegex = Regex("(\\\"[^\\\"]*\\\"|'[^']*'|//.*|#.*|\\b\\d+(?:\\.\\d+)?\\b|\\b[A-Za-z_][A-Za-z0-9_]*\\b)")
    var index = 0
    for (match in tokenRegex.findAll(code)) {
        if (match.range.first > index) {
            withStyle(SpanStyle(color = Color(0xFFE5E0DC))) {
                append(code.substring(index, match.range.first))
            }
        }
        val token = match.value
        val tokenColor = when {
            token.startsWith("//") || token.startsWith("#") -> Color(0xFF7D8590)
            token.startsWith("\"") || token.startsWith("'") -> Color(0xFFA5D6FF)
            token in KEYWORDS -> Color(0xFFFF7B72)
            token.firstOrNull()?.isDigit() == true -> Color(0xFF79C0FF)
            token.firstOrNull()?.isUpperCase() == true -> Color(0xFFFFA657)
            else -> Color(0xFFE6EDF3)
        }
        withStyle(SpanStyle(color = tokenColor)) { append(token) }
        index = match.range.last + 1
    }
    if (index < code.length) {
        withStyle(SpanStyle(color = Color(0xFFE5E0DC))) { append(code.substring(index)) }
    }
}
