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

    suspend fun processImageUri(context: Context, uri: Uri): AiAttachment? = withContext(Dispatchers.IO) {
        try {
            val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
            val name = queryDisplayName(context, uri) ?: "image_${System.currentTimeMillis()}.jpg"
            val inputStream = context.contentResolver.openInputStream(uri) ?: return@withContext null
            val original = inputStream.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
            val scaled = scaleDownBitmap(original, 1280)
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
        } catch (_: Exception) {
            null
        }
    }

    suspend fun processDocumentUri(context: Context, uri: Uri): AiAttachment? = withContext(Dispatchers.IO) {
        try {
            val mimeType = context.contentResolver.getType(uri) ?: "application/pdf"
            val name = queryDisplayName(context, uri) ?: "document.pdf"
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext null
            val extracted = if (mimeType.contains("pdf", ignoreCase = true) || name.endsWith(".pdf", true)) {
                extractTextFromPdfBytes(bytes)
            } else {
                String(bytes.take(80_000).toByteArray(), Charsets.UTF_8)
            }
            val safeText = extracted.ifBlank {
                "Document '$name' attached (${bytes.size / 1024} KB). Note: Complex compressed PDF streams may have limited plain-text extraction."
            }
            AiAttachment(
                id = UUID.randomUUID().toString(),
                displayName = name,
                mimeType = mimeType,
                uriString = uri.toString(),
                isImage = false,
                extractedText = safeText.take(24_000)
            )
        } catch (_: Exception) {
            null
        }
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
        val raw = String(bytes.take(512_000).toByteArray(), Charsets.ISO_8859_1)
        val builder = StringBuilder()
        // Extract literal PDF text strings inside (...) operators as lightweight zero-dep fallback
        val parenRegex = Regex("\\(([^()]{2,200})\\)")
        for (match in parenRegex.findAll(raw)) {
            val token = match.groupValues[1]
                .replace("\\n", "\n")
                .replace("\\r", "")
                .replace("\\(", "(")
                .replace("\\)", ")")
            val printableCount = token.count { it.isLetterOrDigit() || it.isWhitespace() || it in ".,;:!?'-/()" }
            if (token.isNotBlank() && printableCount.toFloat() / token.length > 0.75f) {
                builder.append(token).append(' ')
            }
            if (builder.length > 20_000) break
        }
        return builder.toString().replace(Regex("\\s+"), " ").trim()
    }
}
