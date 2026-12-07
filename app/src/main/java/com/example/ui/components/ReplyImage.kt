package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalNexColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Real photo / diagram chosen by the model (":::image" block), fetched from Wikimedia Commons.
 * Nothing is shown if no suitable image is found.
 */
private class LoadedImage(val bitmap: Bitmap, val credit: String)

private sealed interface ImageState {
    object Loading : ImageState
    object Failed : ImageState
    class Ready(val image: LoadedImage) : ImageState
}

private const val USER_AGENT = "NexAI/1.0 (https://github.com/cxczv66-design/NEX-AI; Android chat app)"

private val imageCache = object : LruCache<String, LoadedImage>(16 * 1024 * 1024) {
    override fun sizeOf(key: String, value: LoadedImage): Int = value.bitmap.byteCount
}
private val failedQueries = HashSet<String>()

@Composable
fun ReplyImageCard(query: String, caption: String, modifier: Modifier = Modifier) {
    val nexColors = LocalNexColors.current
    val state = produceState<ImageState>(ImageState.Loading, query) {
        val cached = imageCache.get(query)
        value = when {
            cached != null -> ImageState.Ready(cached)
            failedQueries.contains(query) -> ImageState.Failed
            else -> {
                val loaded = withContext(Dispatchers.IO) { fetchCommonsImage(query) }
                if (loaded != null) {
                    imageCache.put(query, loaded)
                    ImageState.Ready(loaded)
                } else {
                    failedQueries.add(query)
                    ImageState.Failed
                }
            }
        }
    }.value

    when (state) {
        is ImageState.Loading -> ReplyImagePlaceholder(modifier)
        is ImageState.Failed -> {
            // No suitable image: stay silent, keep the caption as plain text if the model gave one.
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
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    Image(
                        bitmap = state.image.bitmap.asImageBitmap(),
                        contentDescription = caption.ifBlank { query },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f)
                    )
                    Text(
                        text = "Wikimedia Commons",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0x99000000))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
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
}

/** Shown while the image is loading, or while the model is still writing the block. */
@Composable
fun ReplyImagePlaceholder(modifier: Modifier = Modifier) {
    val nexColors = LocalNexColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
            .clip(RoundedCornerShape(16.dp))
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

private fun fetchCommonsImage(query: String): LoadedImage? {
    val search = URLEncoder.encode("$query filetype:bitmap", "UTF-8")
    val apiUrl = "https://commons.wikimedia.org/w/api.php?action=query&format=json" +
        "&generator=search&gsrnamespace=6&gsrlimit=8&gsrsearch=$search" +
        "&prop=imageinfo&iiprop=url%7Cmime%7Csize&iiurlwidth=800"
    val body = httpGetBytes(apiUrl)?.toString(Charsets.UTF_8) ?: return null
    val pages = try {
        JSONObject(body).optJSONObject("query")?.optJSONObject("pages")
    } catch (e: Exception) {
        null
    } ?: return null

    val candidates = mutableListOf<Triple<Int, String, String>>() // search rank, thumbnail url, file title
    val keys = pages.keys()
    while (keys.hasNext()) {
        val page = pages.optJSONObject(keys.next()) ?: continue
        val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
        val mime = info.optString("mime")
        if (mime != "image/jpeg" && mime != "image/png") continue
        if (info.optInt("width") < 500) continue
        val thumb = info.optString("thumburl")
        if (thumb.isBlank()) continue
        candidates.add(Triple(page.optInt("index", 999), thumb, page.optString("title")))
    }

    for (candidate in candidates.sortedBy { it.first }.take(3)) {
        val bytes = httpGetBytes(candidate.second) ?: continue
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: continue
        return LoadedImage(bitmap, candidate.third.removePrefix("File:"))
    }
    return null
}

private fun httpGetBytes(url: String): ByteArray? {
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
