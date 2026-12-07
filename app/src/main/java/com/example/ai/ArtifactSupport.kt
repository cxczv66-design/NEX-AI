package com.example.ai

import java.util.Locale

enum class ArtifactKind(
    val labelEn: String,
    val labelAr: String,
    val defaultExtension: String,
    val mimeType: String,
    val supportsLivePreview: Boolean
) {
    HTML("HTML Preview", "معاينة HTML", "html", "text/html", true),
    SVG("SVG Graphic", "رسم SVG", "svg", "image/svg+xml", true),
    MERMAID("Diagram", "مخطط بياني", "html", "text/html", true),
    CSV("Data Table", "جدول بيانات", "csv", "text/csv", true),
    JSON("Structured JSON", "بيانات JSON", "json", "application/json", true),
    MARKDOWN("Document", "مستند منسق", "md", "text/markdown", true),
    CODE("Code File", "ملف برمجي", "txt", "text/plain", false);

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
}

data class NexArtifact(
    val id: String,
    val title: String,
    val language: String,
    val kind: ArtifactKind,
    val content: String
) {
    val fileExtension: String
        get() = when (kind) {
            ArtifactKind.HTML -> "html"
            ArtifactKind.SVG -> "svg"
            ArtifactKind.MERMAID -> "html"
            ArtifactKind.CSV -> "csv"
            ArtifactKind.JSON -> "json"
            ArtifactKind.MARKDOWN -> "md"
            ArtifactKind.CODE -> ArtifactExtractor.extensionForLanguage(language)
        }

    val suggestedFileName: String
        get() {
            val slug = title.lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "nex_artifact" }
                .take(32)
            return "$slug.$fileExtension"
        }
}

data class ParsedTableData(
    val headers: List<String>,
    val rows: List<List<String>>
)

object ArtifactExtractor {

    private val FENCE_REGEX = Regex(
        """```([A-Za-z0-9_+-]*)[ \t]*\r?\n(.*?)```""",
        setOf(RegexOption.DOT_MATCHES_ALL)
    )

    private val FILE_EXT_MAP = mapOf(
        "kt" to "kt", "kotlin" to "kt",
        "java" to "java",
        "py" to "py", "python" to "py",
        "js" to "js", "javascript" to "js",
        "ts" to "ts", "typescript" to "ts",
        "tsx" to "tsx", "jsx" to "jsx",
        "css" to "css",
        "sql" to "sql",
        "xml" to "xml",
        "yaml" to "yaml", "yml" to "yaml",
        "sh" to "sh", "bash" to "sh",
        "c" to "c", "cpp" to "cpp", "csharp" to "cs", "cs" to "cs",
        "go" to "go", "rust" to "rs", "rs" to "rs",
        "dart" to "dart", "swift" to "swift", "php" to "php"
    )

    fun extensionForLanguage(language: String): String =
        FILE_EXT_MAP[language.trim().lowercase(Locale.US)] ?: "txt"

    fun classify(language: String, code: String): ArtifactKind {
        val lang = language.trim().lowercase(Locale.US)
        val trimmed = code.trim()
        return when {
            lang in setOf("html", "htm") -> ArtifactKind.HTML
            lang == "svg" || (lang == "xml" && trimmed.contains("<svg", ignoreCase = true)) -> ArtifactKind.SVG
            lang == "mermaid" -> ArtifactKind.MERMAID
            lang == "csv" -> ArtifactKind.CSV
            lang == "json" -> ArtifactKind.JSON
            lang in setOf("md", "markdown") -> ArtifactKind.MARKDOWN
            trimmed.startsWith("<!DOCTYPE html", ignoreCase = true) ||
                trimmed.startsWith("<html", ignoreCase = true) ||
                (trimmed.contains("<div", ignoreCase = true) && trimmed.contains("<style", ignoreCase = true)) -> ArtifactKind.HTML
            trimmed.startsWith("<svg", ignoreCase = true) && trimmed.contains("</svg>", ignoreCase = true) -> ArtifactKind.SVG
            else -> ArtifactKind.CODE
        }
    }

    fun buildArtifact(language: String, code: String, index: Int = 0): NexArtifact {
        val kind = classify(language, code)
        val title = inferTitle(kind, language, code, index)
        return NexArtifact(
            id = "art_${index}_${code.hashCode()}",
            title = title,
            language = language.ifBlank { kind.defaultExtension },
            kind = kind,
            content = code.trim()
        )
    }

    fun extractFromMarkdown(markdown: String): List<NexArtifact> {
        if (markdown.isBlank()) return emptyList()
        val list = mutableListOf<NexArtifact>()
        FENCE_REGEX.findAll(markdown).forEachIndexed { idx, match ->
            val lang = match.groupValues[1].trim()
            val body = match.groupValues[2].trim()
            if (body.isBlank()) return@forEachIndexed
            val kind = classify(lang, body)
            val lineCount = body.count { it == '\n' } + 1
            if (kind.supportsLivePreview || lineCount >= 4 || body.length >= 120) {
                list.add(buildArtifact(lang, body, idx))
            }
        }
        return list
    }

    fun isPreviewEligible(language: String, code: String): Boolean {
        val kind = classify(language, code)
        if (kind.supportsLivePreview) return true
        val lines = code.trim().count { it == '\n' } + 1
        return lines >= 4 || code.trim().length >= 120
    }

    private fun inferTitle(kind: ArtifactKind, language: String, code: String, index: Int): String {
        if (kind == ArtifactKind.HTML) {
            val titleMatch = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                .find(code)?.groupValues?.getOrNull(1)?.trim()
            if (!titleMatch.isNullOrBlank()) return titleMatch.take(40)
        }
        if (kind == ArtifactKind.SVG) return "Vector Graphic #${index + 1}"
        if (kind == ArtifactKind.MERMAID) return "Architecture Diagram #${index + 1}"
        if (kind == ArtifactKind.CSV) return "Dataset #${index + 1}"
        if (kind == ArtifactKind.JSON) return "JSON Payload #${index + 1}"
        if (kind == ArtifactKind.MARKDOWN) return "Formatted Document #${index + 1}"
        val langLabel = language.trim().uppercase(Locale.US).ifBlank { "CODE" }
        return "$langLabel Snippet #${index + 1}"
    }

    fun parseCsv(csvText: String, maxRows: Int = 100): ParsedTableData? {
        val lines = csvText.replace("\r\n", "\n").lineSequence()
            .map { it.trimEnd() }
            .filter { it.isNotBlank() }
            .take(maxRows + 1)
            .toList()
        if (lines.size < 2) return null
        val parsedLines = lines.map { splitCsvLine(it) }
        val headers = parsedLines.firstOrNull()?.takeIf { it.isNotEmpty() } ?: return null
        val rows = parsedLines.drop(1)
        return ParsedTableData(headers = headers, rows = rows)
    }

    private fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    result.add(current.toString().trim())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString().trim())
        return result
    }

    fun wrapSvgAsHtml(svg: String): String = """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0" />
          <style>
            html, body {
              margin: 0; padding: 16px; min-height: 100vh; box-sizing: border-box;
              background: radial-gradient(circle at top, #1d1510, #0c0a09);
              display: flex; align-items: center; justify-content: center;
            }
            svg { max-width: 100%; height: auto; filter: drop-shadow(0 8px 24px rgba(0,0,0,0.45)); }
          </style>
        </head>
        <body>$svg</body>
        </html>
    """.trimIndent()

    fun buildOfflineMermaidHtml(mermaidSource: String): String {
        val nodes = LinkedHashMap<String, String>()
        val edges = mutableListOf<Triple<String, String, String>>()
        val edgeRegex = Regex("""^\s*([A-Za-z0-9_.-]+)(?:\[([^\]]+)\]|\(([^)]+)\)|\{([^}]+)\})?\s*(?:--+[>.-]*|==+[>.]*|-\.+-?>)(?:\|([^|]+)\|)?\s*([A-Za-z0-9_.-]+)(?:\[([^\]]+)\]|\(([^)]+)\)|\{([^}]+)\})?""")

        mermaidSource.replace("\r\n", "\n").lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isBlank() || trimmed.startsWith("%%") ||
                trimmed.startsWith("graph ", true) ||
                trimmed.startsWith("flowchart ", true) ||
                trimmed.startsWith("sequenceDiagram", true) ||
                trimmed.startsWith("subgraph", true) ||
                trimmed == "end"
            ) return@forEach

            val m = edgeRegex.find(trimmed)
            if (m != null) {
                val fromId = m.groupValues[1]
                val fromLabel = listOf(m.groupValues[2], m.groupValues[3], m.groupValues[4]).firstOrNull { it.isNotBlank() } ?: fromId
                val edgeLabel = m.groupValues[5].trim()
                val toId = m.groupValues[6]
                val toLabel = listOf(m.groupValues[7], m.groupValues[8], m.groupValues[9]).firstOrNull { it.isNotBlank() } ?: toId
                nodes.putIfAbsent(fromId, fromLabel)
                if (fromLabel != fromId) nodes[fromId] = fromLabel
                nodes.putIfAbsent(toId, toLabel)
                if (toLabel != toId) nodes[toId] = toLabel
                edges.add(Triple(fromId, toId, edgeLabel))
            } else {
                val seqMatch = Regex("""^\s*([A-Za-z0-9_.\s-]+?)\s*-+>{1,2}\s*([A-Za-z0-9_.\s-]+?)\s*:\s*(.+)$""").find(trimmed)
                if (seqMatch != null) {
                    val fromId = seqMatch.groupValues[1].trim()
                    val toId = seqMatch.groupValues[2].trim()
                    val msg = seqMatch.groupValues[3].trim()
                    nodes.putIfAbsent(fromId, fromId)
                    nodes.putIfAbsent(toId, toId)
                    edges.add(Triple(fromId, toId, msg))
                }
            }
        }

        val svgContent = if (nodes.isEmpty()) {
            val escaped = escapeHtml(mermaidSource)
            """<div class="fallback-pre">$escaped</div>"""
        } else {
            val nodeList = nodes.entries.toList()
            val posMap = HashMap<String, Pair<Int, Int>>()
            val nodeW = 240
            val nodeH = 54
            val gapY = 44
            val startX = 60
            nodeList.forEachIndexed { idx, (id, _) ->
                posMap[id] = startX to (30 + idx * (nodeH + gapY))
            }
            val totalH = (nodeList.size * (nodeH + gapY) + 50).coerceAtLeast(200)
            val svgSb = StringBuilder()
            svgSb.append("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 380 $totalH" width="100%">""")
            svgSb.append("""<defs><marker id="arrow" markerWidth="8" markerHeight="8" refX="7" refY="4" orient="auto"><path d="M0,0 L8,4 L0,8 Z" fill="#F5A24B"/></marker></defs>""")
            edges.forEachIndexed { idx, (fromId, toId, label) ->
                val (fx, fy) = posMap[fromId] ?: return@forEachIndexed
                val (tx, ty) = posMap[toId] ?: return@forEachIndexed
                val x1 = fx + nodeW / 2
                val y1 = if (ty >= fy) fy + nodeH else fy
                val x2 = tx + nodeW / 2
                val y2 = if (ty >= fy) ty - 2 else ty + nodeH + 2
                val curveOffset = if (kotlin.math.abs(ty - fy) > nodeH + gapY + 5) 56 + (idx % 3) * 18 else 0
                val cx = x1 + curveOffset
                val cy = (y1 + y2) / 2
                svgSb.append("""<path d="M $x1 $y1 Q $cx $cy $x2 $y2" fill="none" stroke="#F5A24B" stroke-width="2" marker-end="url(#arrow)" opacity="0.88"/>""")
                if (label.isNotBlank()) {
                    svgSb.append("""<rect x="${cx - 48}" y="${cy - 11}" width="96" height="20" rx="6" fill="#23160E" stroke="#F5A24B" stroke-opacity="0.45"/>""")
                    svgSb.append("""<text x="$cx" y="${cy + 3}" text-anchor="middle" fill="#FFD394" font-size="10.5" font-family="sans-serif">${escapeHtml(label.take(18))}</text>""")
                }
            }
            nodeList.forEach { (id, label) ->
                val (nx, ny) = posMap[id] ?: return@forEach
                svgSb.append("""<rect x="$nx" y="$ny" width="$nodeW" height="$nodeH" rx="14" fill="#261912" stroke="#F5A24B" stroke-width="1.5"/>""")
                svgSb.append("""<text x="${nx + nodeW / 2}" y="${ny + 32}" text-anchor="middle" fill="#F8F3EF" font-size="13" font-weight="600" font-family="sans-serif">${escapeHtml(label.take(30))}</text>""")
            }
            svgSb.append("</svg>")
            svgSb.toString()
        }

        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <style>
                html, body { margin: 0; padding: 14px; background: #120D0A; color: #F5ECE4; font-family: sans-serif; }
                .fallback-pre { white-space: pre-wrap; font-family: monospace; font-size: 13px; background: #1B130E; padding: 14px; border-radius: 12px; border: 1px solid rgba(245,162,75,0.35); }
              </style>
            </head>
            <body>$svgContent</body>
            </html>
        """.trimIndent()
    }

    private fun escapeHtml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
