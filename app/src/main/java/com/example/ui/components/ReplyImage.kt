package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalNexColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/* ------------------------------------------------------------------------------------------
 * Image engine
 *
 * Finds a precise real picture for a subject chosen by the model. Sources, in order:
 *  1. Wikipedia: the lead image of the best matching article (very precise for named subjects)
 *  2. Wikimedia Commons: file search, results scored by how well the file text matches the query
 *  3. Openverse: openly licensed images from many providers (fallback)
 * A candidate is accepted only if its title/description shares enough words with the query.
 * ------------------------------------------------------------------------------------------ */

private class LoadedImage(val bitmap: Bitmap, val source: String, val title: String)

private class Candidate(val score: Double, val rank: Int, val url: String, val title: String)

private sealed interface ImageState {
    object Loading : ImageState
    object Failed : ImageState
    class Ready(val image: LoadedImage) : ImageState
}

private const val USER_AGENT = "NexAI/1.0 (https://github.com/cxczv66-design/NEX-AI; Android chat app)"
private const val MIN_MATCH = 0.5

private val BAD_TITLE_WORDS = listOf(
    "logo", "icon", "flag of", "coat of arms", "stamp", "signature", "map of", "locator",
    "blank", "template", "pictogram", "symbol", "screenshot", "cover", "poster"
)

private fun isBadTitle(query: String, title: String): Boolean {
    val t = title.lowercase()
    val q = query.lowercase()
    return BAD_TITLE_WORDS.any { bad -> t.contains(bad) && !q.contains(bad) }
}

private val STOP_WORDS = setOf(
    "the", "and", "for", "with", "from", "near", "over", "that", "this", "into", "photo", "image", "picture"
)

private object ImageEngine {
    private val cache = object : LruCache<String, LoadedImage>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: LoadedImage): Int = value.bitmap.byteCount
    }
    private val failed: MutableSet<String> = java.util.Collections.synchronizedSet(HashSet<String>())
    private val gate = Semaphore(3)

    suspend fun load(query: String, alt: String, width: Int): LoadedImage? {
        val key = "$width|$query|$alt"
        val cached = cache.get(key)
        if (cached != null) return cached
        if (failed.contains(key)) return null
        val result = gate.withPermit {
            withContext(Dispatchers.IO) { search(query, alt, width) }
        }
        if (result != null) cache.put(key, result) else failed.add(key)
        return result
    }

    private fun search(query: String, alt: String, width: Int): LoadedImage? {
        val q = query.trim()
        val a = alt.trim()
        val qTokens = tokenize(q)
        val aTokens = tokenize(if (a.isNotEmpty()) a else q)
        return wikipediaLead(q, qTokens, width)
            ?: commons(q, qTokens, width)
            ?: (if (a.isNotEmpty()) commons(a, aTokens, width) else null)
            ?: openverse(q, qTokens)
            ?: (if (a.isNotEmpty()) openverse(a, aTokens) else null)
    }

    private fun tokenize(text: String): List<String> =
        text.lowercase()
            .split(Regex("[^a-z0-9\\u00C0-\\u024F]+"))
            .filter { it.length >= 3 && it !in STOP_WORDS }
            .distinct()

    private fun score(tokens: List<String>, haystack: String): Double {
        if (tokens.isEmpty()) return 0.0
        val h = haystack.lowercase()
        return tokens.count { h.contains(it) }.toDouble() / tokens.size
    }

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    private fun wikipediaLead(q: String, tokens: List<String>, width: Int): LoadedImage? {
        val url = "https://en.wikipedia.org/w/api.php?action=query&format=json&generator=search" +
            "&gsrnamespace=0&gsrlimit=6&gsrsearch=${enc(q)}" +
            "&prop=pageimages&piprop=thumbnail&pithumbsize=$width&pilimit=6"
        val pages = getJson(url)?.optJSONObject("query")?.optJSONObject("pages") ?: return null
        val candidates = mutableListOf<Candidate>()
        val keys = pages.keys()
        while (keys.hasNext()) {
            val page = pages.optJSONObject(keys.next()) ?: continue
            val thumb = page.optJSONObject("thumbnail") ?: continue
            if (thumb.optInt("width") < 280) continue
            val title = page.optString("title")
            if (isBadTitle(q, title)) continue
            val s = score(tokens, title)
            if (s < MIN_MATCH) continue
            candidates.add(Candidate(s, page.optInt("index", 999), thumb.optString("source"), title))
        }
        return pick(candidates, "Wikipedia")
    }

    private fun commons(q: String, tokens: List<String>, width: Int): LoadedImage? {
        val search = enc("$q filetype:bitmap -nude -naked -porn -sex")
        val url = "https://commons.wikimedia.org/w/api.php?action=query&format=json" +
            "&generator=search&gsrnamespace=6&gsrlimit=15&gsrsearch=$search" +
            "&prop=imageinfo&iiprop=url%7Cmime%7Csize%7Cextmetadata" +
            "&iiextmetadatafilter=ObjectName%7CImageDescription&iiurlwidth=$width"
        val pages = getJson(url)?.optJSONObject("query")?.optJSONObject("pages") ?: return null
        val candidates = mutableListOf<Candidate>()
        val keys = pages.keys()
        while (keys.hasNext()) {
            val page = pages.optJSONObject(keys.next()) ?: continue
            val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
            val mime = info.optString("mime")
            if (mime != "image/jpeg" && mime != "image/png") continue
            if (info.optInt("width") < 500) continue
            val thumb = info.optString("thumburl")
            if (thumb.isBlank()) continue
            val meta = info.optJSONObject("extmetadata")
            val objectName = meta?.optJSONObject("ObjectName")?.optString("value").orEmpty()
            val description = meta?.optJSONObject("ImageDescription")?.optString("value").orEmpty()
                .replace(Regex("<[^>]*>"), " ")
            val title = page.optString("title").removePrefix("File:")
            if (isBadTitle(q, title)) continue
            val s = score(tokens, "$title $objectName $description")
            if (s < MIN_MATCH) continue
            candidates.add(Candidate(s, page.optInt("index", 999), thumb, title))
        }
        return pick(candidates, "Wikimedia Commons")
    }

    private fun openverse(q: String, tokens: List<String>): LoadedImage? {
        val url = "https://api.openverse.org/v1/images/?q=${enc(q)}&page_size=10&mature=false"
        val results = getJson(url)?.optJSONArray("results") ?: return null
        val candidates = mutableListOf<Candidate>()
        for (i in 0 until results.length()) {
            val item = results.optJSONObject(i) ?: continue
            val thumb = item.optString("thumbnail")
            if (thumb.isBlank()) continue
            val title = item.optString("title")
            if (isBadTitle(q, title)) continue
            val s = score(tokens, title)
            if (s < MIN_MATCH) continue
            candidates.add(Candidate(s, i, thumb, title))
        }
        return pick(candidates, "Openverse")
    }

    private fun pick(candidates: List<Candidate>, source: String): LoadedImage? {
        val ordered = candidates.sortedWith(compareByDescending<Candidate> { it.score }.thenBy { it.rank })
        for (candidate in ordered.take(3)) {
            val bytes = getBytes(candidate.url) ?: continue
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: continue
            return LoadedImage(bitmap, source, candidate.title)
        }
        return null
    }

    private fun getJson(url: String): JSONObject? {
        val bytes = getBytes(url) ?: return null
        return try {
            JSONObject(bytes.toString(Charsets.UTF_8))
        } catch (e: Exception) {
            null
        }
    }

    private fun getBytes(url: String): ByteArray? {
        return try {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 15000
            conn.setRequestProperty("User-Agent", USER_AGENT)
            try {
                if (conn.responseCode == 200) conn.inputStream.use { it.readBytes() } else null
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            null
        }
    }
}

@Composable
private fun rememberRemoteImage(query: String, alt: String, width: Int): ImageState =
    produceState<ImageState>(ImageState.Loading, query, alt, width) {
        val loaded = ImageEngine.load(query, alt, width)
        value = if (loaded != null) ImageState.Ready(loaded) else ImageState.Failed
    }.value

/* ------------------------------------------------------------------------------------------
 * UI (signatures are used by MarkdownRenderer)
 * ------------------------------------------------------------------------------------------ */

/** Wide illustration (hero image) with a source badge and optional caption; tap to enlarge. */
@Composable
fun ReplyImageCard(query: String, alt: String, caption: String, modifier: Modifier = Modifier) {
    val nexColors = LocalNexColors.current
    val state = rememberRemoteImage(query, alt, 900)
    val viewer = remember { mutableStateOf<LoadedImage?>(null) }

    when (state) {
        is ImageState.Loading -> ReplyImagePlaceholder(modifier)
        is ImageState.Failed -> {
            if (caption.isNotBlank()) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = nexColors.textSecondary,
                    modifier = modifier
                )
            }
        }
        is ImageState.Ready -> {
            Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { viewer.value = state.image }
                ) {
                    Image(
                        bitmap = state.image.bitmap.asImageBitmap(),
                        contentDescription = caption.ifBlank { query },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    SourceBadge(
                        text = state.image.source,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)
                    )
                }
                if (caption.isNotBlank()) {
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.bodySmall,
                        color = nexColors.textSecondary
                    )
                }
            }
        }
    }

    val open = viewer.value
    if (open != null) {
        ImageViewerDialog(image = open, caption = caption, onDismiss = { viewer.value = null })
    }
}

/** Small rounded thumbnail. The caller sizes it through [modifier]; it disappears if nothing is found. */
@Composable
fun ReplyThumb(query: String, alt: String, modifier: Modifier = Modifier) {
    val nexColors = LocalNexColors.current
    val state = rememberRemoteImage(query, alt, 480)
    val viewer = remember { mutableStateOf<LoadedImage?>(null) }

    when (state) {
        is ImageState.Loading -> {
            Box(
                modifier = modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(nexColors.glassFill),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = nexColors.warmAccent
                )
            }
        }
        is ImageState.Failed -> Unit
        is ImageState.Ready -> {
            Image(
                bitmap = state.image.bitmap.asImageBitmap(),
                contentDescription = query,
                contentScale = ContentScale.Crop,
                modifier = modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { viewer.value = state.image }
            )
        }
    }

    val open = viewer.value
    if (open != null) {
        ImageViewerDialog(image = open, caption = "", onDismiss = { viewer.value = null })
    }
}

/** Shown while an image loads, or while the model is still writing the block. */
@Composable
fun ReplyImagePlaceholder(modifier: Modifier = Modifier, aspect: Float = 16f / 10f) {
    val nexColors = LocalNexColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .clip(RoundedCornerShape(18.dp))
            .background(nexColors.glassFill),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(24.dp),
            strokeWidth = 2.dp,
            color = nexColors.warmAccent
        )
    }
}

@Composable
private fun SourceBadge(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x99000000))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
private fun ImageViewerDialog(image: LoadedImage, caption: String, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF2000000))
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = image.bitmap.asImageBitmap(),
                contentDescription = caption.ifBlank { image.title },
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth()
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (caption.isNotBlank()) {
                    Text(text = caption, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                }
                Text(
                    text = "${image.source} · ${image.title}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xB3FFFFFF),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
