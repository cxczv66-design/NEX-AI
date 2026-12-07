package com.example.ai

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class WebCitation(
    val title: String,
    val url: String,
    val domain: String = "",
    val snippet: String = ""
)

data class WebPageExtract(
    val url: String,
    val domain: String,
    val title: String,
    val content: String
)

data class WebGroundingContext(
    val citations: List<WebCitation> = emptyList(),
    val promptBlock: String = ""
)

object WebCitationsCodec {
    private val moshi: Moshi by lazy { Moshi.Builder().build() }
    private val listType by lazy {
        Types.newParameterizedType(List::class.java, WebCitation::class.java)
    }
    private val listAdapter by lazy { moshi.adapter<List<WebCitation>>(listType) }

    fun decode(json: String): List<WebCitation> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            listAdapter.fromJson(json).orEmpty().filter { it.url.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun encode(items: List<WebCitation>): String {
        val clean = deduplicate(items)
        if (clean.isEmpty()) return ""
        return runCatching { listAdapter.toJson(clean) }.getOrDefault("")
    }

    fun deduplicate(items: List<WebCitation>): List<WebCitation> {
        val seen = LinkedHashMap<String, WebCitation>()
        items.forEach { raw ->
            val url = raw.url.trim()
            if (url.isBlank()) return@forEach
            val key = url.lowercase().trimEnd('/')
            val domain = raw.domain.ifBlank { WebUrlExtractor.extractDomain(url) }
            val title = raw.title.trim().ifBlank { domain.ifBlank { url } }
            val normalized = raw.copy(title = title, url = url, domain = domain)
            val existing = seen[key]
            if (existing == null || (existing.snippet.isBlank() && normalized.snippet.isNotBlank())) {
                seen[key] = normalized
            }
        }
        return seen.values.take(10)
    }
}

object WebUrlExtractor {
    private val URL_REGEX = Regex("""https?://[^\s<>"{}|\\^`\[\]]+""", RegexOption.IGNORE_CASE)
    private val TITLE_REGEX = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val NOISE_BLOCK_REGEX = Regex(
        """<(script|style|noscript|svg|nav|footer|aside|iframe)[^>]*>.*?</\1>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val TAG_REGEX = Regex("""<[^>]+>""")
    private val RESULT_LINK_REGEX = Regex(
        """<a\b([^>]*class="[^"]*result__a[^"]*"[^>]*)>(.*?)</a>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val HREF_ATTR_REGEX = Regex(
        """href\s*=\s*"([^"]+)"""",
        RegexOption.IGNORE_CASE
    )
    private val RESULT_SNIPPET_REGEX = Regex(
        """<(?:a|div|span)\b[^>]*class="[^"]*result__snippet[^"]*"[^>]*>(.*?)</(?:a|div|span)>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )

    fun extractUrls(text: String, maxUrls: Int = 3): List<String> {
        if (text.isBlank()) return emptyList()
        return URL_REGEX.findAll(text)
            .map { match ->
                match.value.trimEnd('.', ',', ')', ']', ';', ':', '!', '?', '،', '؛', '؟', '\'', '"')
            }
            .filter { isSafePublicUrl(it) }
            .distinctBy { it.lowercase() }
            .take(maxUrls)
            .toList()
    }

    fun stripUrls(text: String): String =
        URL_REGEX.replace(text, " ").replace(Regex("\\s+"), " ").trim()

    fun extractDomain(url: String): String {
        return runCatching {
            URI(url.trim()).host.orEmpty().removePrefix("www.")
        }.getOrDefault("")
    }

    fun isSafePublicUrl(url: String): Boolean {
        val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme != "http" && scheme != "https") return false
        val host = uri.host?.lowercase()?.trim().orEmpty()
        if (host.isBlank() || !host.contains('.')) return false
        if (host == "localhost" || host.endsWith(".local") || host.endsWith(".internal")) return false
        if (host.startsWith("127.") || host.startsWith("10.") || host.startsWith("192.168.") ||
            host.startsWith("169.254.") || host == "0.0.0.0" || host == "::1"
        ) {
            return false
        }
        val parts = host.split('.')
        if (parts.size == 4 && parts[0] == "172") {
            val second = parts[1].toIntOrNull()
            if (second != null && second in 16..31) return false
        }
        return true
    }

    fun cleanHtmlToText(html: String): Pair<String, String> {
        val rawTitle = TITLE_REGEX.find(html)?.groupValues?.getOrNull(1).orEmpty()
        val title = decodeHtmlEntities(TAG_REGEX.replace(rawTitle, " ")).replace(Regex("\\s+"), " ").trim()
        val withoutNoise = NOISE_BLOCK_REGEX.replace(html, " ")
        val withoutTags = TAG_REGEX.replace(withoutNoise, "\n")
        val decoded = decodeHtmlEntities(withoutTags)
        val cleaned = decoded
            .lineSequence()
            .map { it.replace(Regex("[ \\t]+"), " ").trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n")
        return title to cleaned
    }

    fun parseDuckDuckGoHtmlResults(html: String, maxResults: Int = 5): List<WebCitation> {
        if (html.isBlank()) return emptyList()
        val linkMatches = RESULT_LINK_REGEX.findAll(html).toList()
        if (linkMatches.isEmpty()) return emptyList()
        val results = mutableListOf<WebCitation>()
        for (i in linkMatches.indices) {
            if (results.size >= maxResults) break
            val match = linkMatches[i]
            val attrs = match.groupValues[1]
            val rawHref = decodeHtmlEntities(HREF_ATTR_REGEX.find(attrs)?.groupValues?.getOrNull(1).orEmpty())
            val resolvedUrl = resolveDuckDuckGoRedirect(rawHref)
            if (!isSafePublicUrl(resolvedUrl)) continue
            val title = decodeHtmlEntities(TAG_REGEX.replace(match.groupValues[2], " "))
                .replace(Regex("\\s+"), " ")
                .trim()
            if (title.isBlank()) continue
            val segmentStart = (match.range.last + 1).coerceAtMost(html.length)
            val nextStart = linkMatches.getOrNull(i + 1)?.range?.first ?: html.length
            val segmentEnd = minOf(nextStart, segmentStart + 3000)
            val segment = if (segmentEnd > segmentStart) html.substring(segmentStart, segmentEnd) else ""
            val snippetRaw = RESULT_SNIPPET_REGEX.find(segment)?.groupValues?.getOrNull(1).orEmpty()
            val snippet = decodeHtmlEntities(TAG_REGEX.replace(snippetRaw, " "))
                .replace(Regex("\\s+"), " ")
                .trim()
            val domain = extractDomain(resolvedUrl)
            results.add(
                WebCitation(
                    title = title.take(120),
                    url = resolvedUrl,
                    domain = domain,
                    snippet = snippet.take(320)
                )
            )
        }
        return WebCitationsCodec.deduplicate(results)
    }

    private fun resolveDuckDuckGoRedirect(rawHref: String): String {
        val normalized = when {
            rawHref.startsWith("//") -> "https:$rawHref"
            rawHref.startsWith("/") -> "https://duckduckgo.com$rawHref"
            else -> rawHref
        }
        val uddgIndex = normalized.indexOf("uddg=")
        if (uddgIndex >= 0) {
            val encoded = normalized.substring(uddgIndex + 5).substringBefore('&')
            val decoded = runCatching { URLDecoder.decode(encoded, "UTF-8") }.getOrNull()
            if (!decoded.isNullOrBlank()) return decoded
        }
        return normalized
    }

    private fun decodeHtmlEntities(input: String): String {
        if (!input.contains('&')) return input
        var out = input
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
        out = Regex("&#(\\d+);").replace(out) { m ->
            val code = m.groupValues[1].toIntOrNull()
            if (code != null && code in 32..0x10FFFF) code.toChar().toString() else " "
        }
        return out
    }
}

object WebSearchAndReaderService {
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    private val shortClient by lazy {
        HttpClientHolder.client.newBuilder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .callTimeout(14, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun fetchUrlReadableContent(url: String, maxChars: Int = 4800): WebPageExtract? = withContext(Dispatchers.IO) {
        if (!WebUrlExtractor.isSafePublicUrl(url)) return@withContext null
        try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,text/plain,application/json;q=0.9,*/*;q=0.8")
                .get()
                .build()
            shortClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val contentType = resp.header("Content-Type").orEmpty().lowercase()
                if (contentType.isNotBlank() &&
                    !contentType.contains("text") &&
                    !contentType.contains("json") &&
                    !contentType.contains("xml")
                ) {
                    return@withContext null
                }
                val rawBody = resp.body?.string().orEmpty()
                if (rawBody.isBlank()) return@withContext null
                val clippedRaw = rawBody.take(250_000)
                val (parsedTitle, parsedText) = if (contentType.contains("html") || clippedRaw.contains("<html", ignoreCase = true)) {
                    WebUrlExtractor.cleanHtmlToText(clippedRaw)
                } else {
                    "" to clippedRaw.trim()
                }
                if (parsedText.isBlank()) return@withContext null
                val finalUrl = resp.request.url.toString()
                val domain = WebUrlExtractor.extractDomain(finalUrl).ifBlank { WebUrlExtractor.extractDomain(url) }
                WebPageExtract(
                    url = finalUrl,
                    domain = domain,
                    title = parsedTitle.ifBlank { domain.ifBlank { finalUrl } },
                    content = parsedText.take(maxChars)
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun searchWeb(query: String, maxResults: Int = 5): List<WebCitation> = withContext(Dispatchers.IO) {
        val trimmed = query.trim().take(240)
        if (trimmed.isBlank()) return@withContext emptyList()
        val encoded = URLEncoder.encode(trimmed, "UTF-8")

        val ddgResults = try {
            val req = Request.Builder()
                .url("https://html.duckduckgo.com/html/?q=$encoded")
                .header("User-Agent", USER_AGENT)
                .header("Accept-Language", "en-US,en;q=0.9,ar;q=0.8")
                .get()
                .build()
            shortClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    WebUrlExtractor.parseDuckDuckGoHtmlResults(resp.body?.string().orEmpty(), maxResults)
                } else emptyList()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
        if (ddgResults.isNotEmpty()) return@withContext ddgResults

        // Reliable secondary search fallback via Wikipedia OpenSearch
        val isArabic = trimmed.any { it in '\u0600'..'\u06FF' }
        val wikiHost = if (isArabic) "ar.wikipedia.org" else "en.wikipedia.org"
        try {
            val req = Request.Builder()
                .url("https://$wikiHost/w/api.php?action=opensearch&search=$encoded&limit=$maxResults&namespace=0&format=json")
                .header("User-Agent", "NexAI-Android/1.0")
                .get()
                .build()
            shortClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val arr = JSONArray(resp.body?.string().orEmpty())
                val titles = arr.optJSONArray(1) ?: return@withContext emptyList()
                val snippets = arr.optJSONArray(2)
                val urls = arr.optJSONArray(3) ?: return@withContext emptyList()
                val out = mutableListOf<WebCitation>()
                for (i in 0 until minOf(titles.length(), urls.length(), maxResults)) {
                    val u = urls.optString(i).orEmpty()
                    val t = titles.optString(i).orEmpty()
                    val s = snippets?.optString(i).orEmpty()
                    if (u.isNotBlank() && t.isNotBlank()) {
                        out.add(WebCitation(title = t, url = u, domain = wikiHost, snippet = s))
                    }
                }
                WebCitationsCodec.deduplicate(out)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun prepareWebContext(
        userPrompt: String,
        includeWebSearch: Boolean
    ): WebGroundingContext = coroutineScope {
        val urls = WebUrlExtractor.extractUrls(userPrompt, maxUrls = 2)
        val cleanQuery = WebUrlExtractor.stripUrls(userPrompt)

        val pageExtractsDeferred = urls.map { url ->
            async { fetchUrlReadableContent(url, maxChars = 4200) }
        }
        val searchDeferred = if (includeWebSearch && cleanQuery.length >= 3) {
            async { searchWeb(cleanQuery, maxResults = 5) }
        } else null

        val pageExtracts = pageExtractsDeferred.awaitAll().filterNotNull()
        val searchResults = searchDeferred?.await().orEmpty()

        // If web search returned hits with brief snippets and no explicit URLs were fetched, enrich top 1 result
        val enrichedTopPage = if (pageExtracts.isEmpty() && searchResults.isNotEmpty()) {
            fetchUrlReadableContent(searchResults.first().url, maxChars = 2600)
        } else null

        val allCitations = buildList {
            pageExtracts.forEach { page ->
                add(
                    WebCitation(
                        title = page.title,
                        url = page.url,
                        domain = page.domain,
                        snippet = page.content.take(220)
                    )
                )
            }
            addAll(searchResults)
        }.let { WebCitationsCodec.deduplicate(it) }

        if (allCitations.isEmpty() && pageExtracts.isEmpty() && enrichedTopPage == null) {
            return@coroutineScope WebGroundingContext()
        }

        val block = buildString {
            append("[Live Web Context & Verified Sources]\n")
            append("Use the retrieved sources below when answering. Cite relevant facts inline with [1], [2], etc., matching the numbered sources.\n\n")
            allCitations.forEachIndexed { idx, src ->
                append("[${idx + 1}] ${src.title} (${src.url})\n")
                if (src.snippet.isNotBlank()) {
                    append("Summary: ${src.snippet}\n")
                }
                append('\n')
            }
            pageExtracts.forEach { page ->
                append("--- Extracted Page: ${page.title} (${page.url}) ---\n")
                append(page.content).append("\n\n")
            }
            if (enrichedTopPage != null) {
                append("--- Top Search Result Excerpt: ${enrichedTopPage.title} (${enrichedTopPage.url}) ---\n")
                append(enrichedTopPage.content).append("\n\n")
            }
        }
        WebGroundingContext(citations = allCitations, promptBlock = block)
    }
}
