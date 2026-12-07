package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNexColors
import com.example.ui.theme.NexWarmGold

private data class TopicItem(val text: String, val query: String)
private data class GalleryItem(val query: String, val caption: String)

private val HEADING_PALETTE_DARK = listOf(
    Color(0xFF7FB8FF), Color(0xFFC3A1FF), Color(0xFF6FE0B1),
    Color(0xFFFFB86B), Color(0xFF63DDE3), Color(0xFFFF8FB5)
)
private val HEADING_PALETTE_LIGHT = listOf(
    Color(0xFF1F6FD6), Color(0xFF7A45D6), Color(0xFF12915F),
    Color(0xFFC96A00), Color(0xFF0E8E96), Color(0xFFD1366F)
)

private fun paletteColor(index: Int, dark: Boolean): Color {
    val palette = if (dark) HEADING_PALETTE_DARK else HEADING_PALETTE_LIGHT
    return palette[index % palette.size]
}

private sealed interface MarkdownBlock {
    data class Paragraph(val text: String) : MarkdownBlock
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class Bullet(val text: String, val index: String? = null, val level: Int = 0) : MarkdownBlock
    data class Quote(val text: String) : MarkdownBlock
    object Divider : MarkdownBlock
    data class Steps(val items: List<String>) : MarkdownBlock
    data class Cards(val items: List<String>) : MarkdownBlock
    data class Callout(val kind: String, val body: String) : MarkdownBlock
    data class FollowUps(val items: List<String>) : MarkdownBlock
    data class Photo(val query: String, val alt: String, val caption: String, val closed: Boolean) : MarkdownBlock
    data class Topics(val items: List<TopicItem>, val closed: Boolean) : MarkdownBlock
    data class Gallery(val items: List<GalleryItem>, val closed: Boolean) : MarkdownBlock
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock
    data class TableBlock(val headers: List<String>, val rows: List<List<String>>) : MarkdownBlock
}

/**
 * Reply text without the :::directive markers and without the follow-up suggestions,
 * for copying and text-to-speech.
 */
fun plainReplyText(markdown: String): String {
    val out = mutableListOf<String>()
    var skipping = false
    for (line in markdown.replace("\r\n", "\n").split("\n")) {
        val t = line.trim()
        if (t.startsWith(":::")) {
            val name = t.removePrefix(":::").trim().lowercase().split(" ").first()
            skipping = name == "followups" || name == "follow-ups" || name == "suggestions" ||
                name == "image" || name == "photo" || name == "gallery"
            continue
        }
        if (!skipping) out.add(line.replace(Regex("\\s*\\|\\s*image:.*$", RegexOption.IGNORE_CASE), ""))
    }
    return out.joinToString("\n").trim()
}

/** Body text style tuned for comfortable chat reading (16sp / 26sp, like modern chat apps). */
@Composable
private fun chatBodyStyle(): TextStyle =
    MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 26.sp)

/**
 * Renders a model reply. Besides standard Markdown, the model may emit directive blocks
 * (:::steps, :::cards, :::tip, :::followups ...) which are drawn as rich components.
 * [onFollowUp] is only passed for the latest reply; without it follow-up blocks stay hidden.
 */
@Composable
fun MarkdownRenderer(
    markdown: String,
    modifier: Modifier = Modifier,
    onFollowUp: ((String) -> Unit)? = null
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }

    SelectionContainer(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            RenderBlocks(blocks, onFollowUp)
        }
    }
}

@Composable
private fun RenderBlocks(blocks: List<MarkdownBlock>, onFollowUp: ((String) -> Unit)?) {
    val nexColors = LocalNexColors.current
    var headingCount = 0
    blocks.forEach { block ->
        when (block) {
            is MarkdownBlock.Heading -> {
                val size = when (block.level) {
                    1 -> 23.sp
                    2 -> 20.sp
                    else -> 17.sp
                }
                val headingColor = paletteColor(headingCount, nexColors.isDark)
                headingCount++
                Text(
                    text = parseInlineStyles(block.text, nexColors.warmAccent),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = size,
                        lineHeight = (size.value + 9f).sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = headingColor,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
            is MarkdownBlock.Paragraph -> {
                Text(
                    text = parseInlineStyles(block.text, nexColors.warmAccent),
                    style = chatBodyStyle(),
                    color = nexColors.textPrimary
                )
            }
            is MarkdownBlock.Bullet -> {
                Row(modifier = Modifier.fillMaxWidth().padding(start = (block.level * 16).dp)) {
                    Text(
                        text = block.index ?: if (block.level > 0) "◦" else "•",
                        style = chatBodyStyle().copy(fontWeight = FontWeight.Bold),
                        color = nexColors.textSecondary,
                        modifier = Modifier.padding(end = 10.dp)
                    )
                    Text(
                        text = parseInlineStyles(block.text, nexColors.warmAccent),
                        style = chatBodyStyle(),
                        color = nexColors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            is MarkdownBlock.Quote -> {
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(2.dp))
                            .background(nexColors.glassBorderSubtle)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = parseInlineStyles(block.text, nexColors.warmAccent),
                        style = chatBodyStyle(),
                        color = nexColors.textSecondary
                    )
                }
            }
            is MarkdownBlock.Divider -> {
                HorizontalDivider(color = nexColors.glassBorderSubtle)
            }
            is MarkdownBlock.CodeBlock -> {
                CodeBlockCard(language = block.language, code = block.code)
            }
            is MarkdownBlock.TableBlock -> {
                MarkdownTableCard(headers = block.headers, rows = block.rows)
            }
            is MarkdownBlock.Steps -> StepsCard(block.items)
            is MarkdownBlock.Cards -> CardsGrid(block.items)
            is MarkdownBlock.Callout -> CalloutBox(block.kind, block.body, onFollowUp)
            is MarkdownBlock.FollowUps -> {
                if (onFollowUp != null) FollowUpList(block.items, onFollowUp)
            }
            is MarkdownBlock.Photo -> {
                if (block.closed) {
                    key(block.query) { ReplyImageCard(block.query, block.alt, block.caption) }
                } else {
                    ReplyImagePlaceholder()
                }
            }
            is MarkdownBlock.Topics -> TopicsList(block.items, block.closed)
            is MarkdownBlock.Gallery -> GalleryRow(block.items, block.closed)
        }
    }
}

@Composable
private fun StepsCard(items: List<String>) {
    val nexColors = LocalNexColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, nexColors.glassBorderSubtle, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 16.dp)
    ) {
        items.forEachIndexed { index, item ->
            val color = paletteColor(index, nexColors.isDark)
            val isLast = index == items.lastIndex
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(color.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = color
                        )
                    }
                    if (!isLast) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .weight(1f)
                                .background(color.copy(alpha = 0.30f))
                        )
                    }
                }
                Text(
                    text = parseInlineStyles(item, nexColors.warmAccent),
                    style = chatBodyStyle(),
                    color = nexColors.textPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = if (isLast) 0.dp else 16.dp)
                )
            }
        }
    }
}

/** Splits a leading emoji (a first token without letters or digits) from the rest of a card line. */
private fun splitLeadingIcon(item: String): Pair<String, String> {
    val first = item.substringBefore(' ')
    val hasSpace = item.contains(' ')
    val isIcon = hasSpace && first.length in 1..6 &&
        first.none { it.isLetterOrDigit() || it == '*' || it == '`' || it == '[' || it == '#' }
    return if (isIcon) first to item.substringAfter(' ').trim() else "" to item
}

@Composable
private fun CardsGrid(items: List<String>) {
    val nexColors = LocalNexColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(2).forEachIndexed { rowIndex, pair ->
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEachIndexed { colIndex, item ->
                    val color = paletteColor(rowIndex * 2 + colIndex, nexColors.isDark)
                    val (icon, rest) = splitLeadingIcon(item)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(18.dp))
                            .background(color.copy(alpha = 0.07f))
                            .border(1.dp, color.copy(alpha = 0.40f), RoundedCornerShape(18.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (icon.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(color.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = icon, style = chatBodyStyle().copy(fontSize = 19.sp))
                            }
                        }
                        Text(
                            text = parseInlineStyles(rest, nexColors.warmAccent),
                            style = chatBodyStyle().copy(fontSize = 15.sp, lineHeight = 23.sp),
                            color = nexColors.textPrimary
                        )
                    }
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

/** Text with a small illustration beside it, one row per topic. */
@Composable
private fun TopicsList(items: List<TopicItem>, loadImages: Boolean) {
    val nexColors = LocalNexColors.current
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        items.forEachIndexed { index, item ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (loadImages && item.query.isNotBlank()) {
                    key(item.query) {
                        ReplyThumb(query = item.query, alt = "", modifier = Modifier.size(96.dp))
                    }
                }
                Text(
                    text = parseInlineStyles(item.text, nexColors.warmAccent),
                    style = chatBodyStyle().copy(fontSize = 15.sp, lineHeight = 24.sp),
                    color = nexColors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
            if (index < items.lastIndex) {
                HorizontalDivider(color = nexColors.glassBorderSubtle)
            }
        }
    }
}

/** A row of up to three square thumbnails with short captions. */
@Composable
private fun GalleryRow(items: List<GalleryItem>, loadImages: Boolean) {
    val nexColors = LocalNexColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.take(3).forEach { item ->
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (loadImages) {
                    key(item.query) {
                        ReplyThumb(
                            query = item.query,
                            alt = "",
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                        )
                    }
                } else {
                    ReplyImagePlaceholder(aspect = 1f)
                }
                if (item.caption.isNotBlank()) {
                    Text(
                        text = item.caption,
                        style = MaterialTheme.typography.labelSmall,
                        color = nexColors.textSecondary,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@Composable
private fun CalloutBox(kind: String, body: String, onFollowUp: ((String) -> Unit)?) {
    val nexColors = LocalNexColors.current
    val (icon, tint) = when (kind) {
        "tip" -> "💡" to Color(0xFFE0A93B)
        "warning", "danger", "important" -> "⚠️" to Color(0xFFE5654F)
        "success" -> "✅" to Color(0xFF3DBE7A)
        else -> "📝" to nexColors.warmAccent
    }
    val inner = remember(body) { parseMarkdownBlocks(body) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.12f))
            .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(text = icon, style = chatBodyStyle())
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RenderBlocks(inner, onFollowUp)
        }
    }
}

@Composable
private fun FollowUpList(items: List<String>, onPick: (String) -> Unit) {
    val nexColors = LocalNexColors.current
    val arabic = items.any { line -> line.any { it in '\u0600'..'\u06FF' } }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (arabic) "اقتراحات للمتابعة" else "Suggested follow-ups",
            style = MaterialTheme.typography.labelMedium,
            color = nexColors.textSecondary
        )
        items.take(4).forEach { question ->
            Text(
                text = question,
                style = chatBodyStyle().copy(fontSize = 15.sp, lineHeight = 22.sp),
                color = nexColors.textPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, nexColors.glassBorderSubtle, RoundedCornerShape(14.dp))
                    .clickable { onPick(question) }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            )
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
            .background(Color(0x66120E0C))
            .border(1.dp, nexColors.glassBorderSubtle, RoundedCornerShape(12.dp))
            .horizontalScroll(rememberScrollState())
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier
                .background(Color(0x44F5A24B), RoundedCornerShape(8.dp))
                .padding(vertical = 6.dp, horizontal = 8.dp)
        ) {
            headers.forEach { header ->
                Text(
                    text = header,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = NexWarmGold,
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

private fun parseTopics(body: String): List<TopicItem> = parseListItems(body).map { raw ->
    val bar = raw.lastIndexOf('|')
    if (bar >= 0) {
        val tail = raw.substring(bar + 1).trim()
        if (tail.lowercase().startsWith("image:")) {
            TopicItem(raw.substring(0, bar).trim(), tail.substring(6).trim())
        } else {
            TopicItem(raw, "")
        }
    } else {
        TopicItem(raw, "")
    }
}

private fun parseGallery(body: String): List<GalleryItem> = parseListItems(body).map { raw ->
    val bar = raw.indexOf('|')
    if (bar >= 0) {
        GalleryItem(raw.substring(0, bar).trim(), raw.substring(bar + 1).trim())
    } else {
        GalleryItem(raw.trim(), "")
    }
}

private fun parseListItems(body: String): List<String> {
    val items = mutableListOf<String>()
    val itemRegex = Regex("^(?:\\d+[.)]|[-*•+])\\s+(.+)$")
    for (raw in body.split("\n")) {
        val t = raw.trim()
        if (t.isEmpty()) continue
        val m = itemRegex.find(t)
        if (m != null) {
            items.add(m.groupValues[1])
        } else if (items.isNotEmpty()) {
            items[items.size - 1] = items[items.size - 1] + " " + t
        } else {
            items.add(t)
        }
    }
    return items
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

        // Directive blocks: :::steps / :::cards / :::tip / :::followups ... :::
        if (trimmed.startsWith(":::")) {
            val name = trimmed.removePrefix(":::").trim().lowercase().split(" ").first()
            i++
            if (name.isEmpty()) continue // stray closing marker
            val inner = mutableListOf<String>()
            while (i < lines.size && lines[i].trim() != ":::") {
                inner.add(lines[i])
                i++
            }
            val closed = i < lines.size
            if (closed) i++ // consume closing marker
            val body = inner.joinToString("\n")
            when (name) {
                "steps" -> blocks.add(MarkdownBlock.Steps(parseListItems(body)))
                "cards" -> blocks.add(MarkdownBlock.Cards(parseListItems(body)))
                "followups", "follow-ups", "suggestions" ->
                    blocks.add(MarkdownBlock.FollowUps(parseListItems(body)))
                "tip", "note", "info", "warning", "danger", "important", "success" ->
                    blocks.add(MarkdownBlock.Callout(name, body))
                "image", "photo" -> {
                    var query = ""
                    var alt = ""
                    var caption = ""
                    for (rawLine in inner) {
                        val t = rawLine.trim()
                        val idx = t.indexOf(':')
                        if (idx <= 0) continue
                        val value = t.substring(idx + 1).trim()
                        when (t.substring(0, idx).trim().lowercase()) {
                            "query", "q", "search" -> query = value
                            "alt", "fallback" -> alt = value
                            "caption", "title" -> caption = value
                        }
                    }
                    if (query.isNotBlank()) blocks.add(MarkdownBlock.Photo(query, alt, caption, closed))
                }
                "topics" -> blocks.add(MarkdownBlock.Topics(parseTopics(body), closed))
                "gallery" -> blocks.add(MarkdownBlock.Gallery(parseGallery(body), closed))
                else -> blocks.addAll(parseMarkdownBlocks(body))
            }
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

        // Blockquote
        if (trimmed.startsWith(">")) {
            val quoteLines = mutableListOf<String>()
            while (i < lines.size && lines[i].trim().startsWith(">")) {
                quoteLines.add(lines[i].trim().removePrefix(">").trim())
                i++
            }
            blocks.add(MarkdownBlock.Quote(quoteLines.joinToString("\n")))
            continue
        }

        // Horizontal rule
        if (trimmed.matches(Regex("^([-*_])\\1{2,}$"))) {
            blocks.add(MarkdownBlock.Divider)
            i++
            continue
        }

        // Headings
        val headingMatch = Regex("^(#{1,6})\\s+(.+)$").find(trimmed)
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
        val level = ((line.length - line.trimStart().length) / 2).coerceAtMost(3)
        val bulletMatch = Regex("^[-*+]\\s+(.+)$").find(trimmed)
        if (bulletMatch != null) {
            blocks.add(MarkdownBlock.Bullet(bulletMatch.groupValues[1], level = level))
            i++
            continue
        }
        val numMatch = Regex("^(\\d+\\.)\\s+(.+)$").find(trimmed)
        if (numMatch != null) {
            blocks.add(MarkdownBlock.Bullet(numMatch.groupValues[2], index = numMatch.groupValues[1], level = level))
            i++
            continue
        }

        // Paragraph accumulation
        val para = mutableListOf(trimmed)
        i++
        while (i < lines.size) {
            val next = lines[i].trim()
            if (next.isEmpty() || next.startsWith("```") || next.startsWith("#") ||
                next.startsWith("- ") || next.startsWith("* ") || next.startsWith("+ ") ||
                next.startsWith("|") || next.startsWith(">") || next.startsWith(":::") ||
                next.matches(Regex("^([-*_])\\1{2,}$")) ||
                next.matches(Regex("^\\d+\\.\\s+.*"))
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
    val tokenRegex = Regex(
        "(\\[[^\\]]+\\]\\(https?://[^)\\s]+\\)|https?://[^\\s)\\]]+|\\*\\*[^*]+\\*\\*|`[^`]+`|\\*[^*]+\\*)"
    )
    val linkStyles = TextLinkStyles(SpanStyle(color = accent, textDecoration = TextDecoration.Underline))
    var lastIdx = 0
    for (match in tokenRegex.findAll(text)) {
        if (match.range.first > lastIdx) {
            append(text.substring(lastIdx, match.range.first))
        }
        val token = match.value
        when {
            token.startsWith("[") -> {
                val close = token.indexOf("](")
                val label = token.substring(1, close)
                val url = token.substring(close + 2, token.length - 1)
                withLink(LinkAnnotation.Url(url, linkStyles)) {
                    append(label)
                }
            }
            token.startsWith("http") -> {
                val url = token.trimEnd('.', ',', ';', ':', '!', '?', '،', '؛', '؟')
                withLink(LinkAnnotation.Url(url, linkStyles)) {
                    append(url)
                }
                append(token.substring(url.length))
            }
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
                        background = Color(0x33FFFFFF)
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
