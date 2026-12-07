package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object AttachmentProcessor {

    private const val MAX_DOCUMENT_BYTES = 16 * 1024 * 1024

    suspend fun processImageUri(context: Context, uri: Uri): AiAttachment? = withContext(Dispatchers.IO) {
        var original: Bitmap? = null
        var scaled: Bitmap? = null
        try {
            val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
            val name = queryDisplayName(context, uri) ?: "image_${System.currentTimeMillis()}.jpg"

            // Pass 1: measure image bounds without allocating full pixel memory (prevents OOM on 48MP+ photos)
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            } ?: return@withContext null

            val sampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, 1280, 1280)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            original = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            scaled = scaleDownBitmap(original, 1280)
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 85, baos)
            val bytes = baos.toByteArray()
            val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            AiAttachment(
                id = UUID.randomUUID().toString(),
                displayName = name,
                mimeType = mimeType,
                uriString = uri.toString(),
                isImage = true,
                base64Data = base64
            )
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        } finally {
            if (scaled != null && scaled !== original && !scaled.isRecycled) {
                scaled.recycle()
            }
            if (original != null && !original.isRecycled) {
                original.recycle()
            }
        }
    }

    suspend fun processDocumentUri(context: Context, uri: Uri): AiAttachment? = withContext(Dispatchers.IO) {
        try {
            val mimeType = context.contentResolver.getType(uri) ?: "application/pdf"
            val name = queryDisplayName(context, uri) ?: "document.pdf"
            val readResult = context.contentResolver.openInputStream(uri)?.use { stream ->
                readBoundedBytes(stream, MAX_DOCUMENT_BYTES)
            } ?: return@withContext null

            val bytes = readResult.first
            val wasTruncated = readResult.second
            val isPdf = mimeType.contains("pdf", ignoreCase = true) || name.endsWith(".pdf", true)
            val extracted = if (isPdf) {
                extractTextFromPdfBytes(bytes)
            } else {
                String(bytes, 0, minOf(bytes.size, 80_000), Charsets.UTF_8)
            }
            // Attach base64 PDF payload (<= 15 MB) so Gemini inlineData and Anthropic document blocks can read it natively.
            val pdfBase64 = if (isPdf && !wasTruncated && bytes.size <= 15 * 1024 * 1024) {
                Base64.encodeToString(bytes, Base64.NO_WRAP)
            } else null
            val safeText = extracted.ifBlank {
                when {
                    pdfBase64 != null -> "PDF document '$name' (${bytes.size / 1024} KB) attached."
                    wasTruncated -> "Document '$name' exceeded the 16 MB mobile limit; only extracted preview text is attached."
                    else -> "Document '$name' attached (${bytes.size / 1024} KB). Note: Complex compressed PDF streams may have limited plain-text extraction."
                }
            }
            AiAttachment(
                id = UUID.randomUUID().toString(),
                displayName = name,
                mimeType = if (isPdf) "application/pdf" else mimeType,
                uriString = uri.toString(),
                isImage = false,
                base64Data = pdfBase64,
                extractedText = safeText.take(24_000)
            )
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun readBoundedBytes(stream: java.io.InputStream, maxBytes: Int): Pair<ByteArray, Boolean> {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        var truncated = false
        while (true) {
            val remaining = maxBytes - total
            if (remaining <= 0) {
                if (stream.read() != -1) truncated = true
                break
            }
            val read = stream.read(buffer, 0, minOf(buffer.size, remaining))
            if (read == -1) break
            out.write(buffer, 0, read)
            total += read
        }
        return out.toByteArray() to truncated
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    fun decodeBase64ToBitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveBitmapToCache(context: Context, bitmap: Bitmap, prefix: String = "gen"): String =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "generated_images").apply { mkdirs() }
            val file = File(dir, "${prefix}_${UUID.randomUUID()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            file.absolutePath
        }

    private fun scaleDownBitmap(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDim && height <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / width, maxDim.toFloat() / height)
        val newW = (width * ratio).toInt().coerceAtLeast(1)
        val newH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
    }

    private fun extractTextFromPdfBytes(bytes: ByteArray): String {
        val raw = String(bytes.take(2 * 1024 * 1024).toByteArray(), Charsets.ISO_8859_1)
        val builder = StringBuilder()

        fun appendPdfLiterals(source: String) {
            val parenRegex = Regex("\\(([^()]{2,200})\\)")
            for (match in parenRegex.findAll(source)) {
                val token = match.groupValues[1]
                    .replace("\\n", "\n")
                    .replace("\\r", "")
                    .replace("\\(", "(")
                    .replace("\\)", ")")
                val printableCount = token.count { it.isLetterOrDigit() || it.isWhitespace() || it in ".,;:!?'-/()" }
                if (token.isNotBlank() && printableCount.toFloat() / token.length > 0.75f) {
                    builder.append(token).append(' ')
                }
                if (builder.length > 22_000) return
            }
        }

        // First scan compressed FlateDecode streams using java.util.zip.Inflater
        val streamRegex = Regex("stream\\r?\\n([\\s\\S]*?)\\r?\\nendstream")
        for (match in streamRegex.findAll(raw)) {
            if (builder.length > 22_000) break
            val streamBytes = match.groupValues[1].toByteArray(Charsets.ISO_8859_1)
            val inflated = tryInflate(streamBytes)
            if (inflated != null) {
                appendPdfLiterals(inflated)
            }
        }

        // Fallback: scan uncompressed literal text strings
        if (builder.length < 200) {
            appendPdfLiterals(raw)
        }
        return builder.toString().replace(Regex("\\s+"), " ").trim()
    }

    private fun tryInflate(compressed: ByteArray): String? {
        val inflater = java.util.zip.Inflater()
        return try {
            inflater.setInput(compressed)
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(4096)
            while (!inflater.finished() && out.size() < 256_000) {
                val count = inflater.inflate(buffer)
                if (count == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) break
                } else {
                    out.write(buffer, 0, count)
                }
            }
            if (out.size() > 0) String(out.toByteArray(), Charsets.ISO_8859_1) else null
        } catch (_: Exception) {
            null
        } finally {
            inflater.end()
        }
    }
}
