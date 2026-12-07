package com.example.ai

/**
 * Pure-Kotlin HTTP resilience helpers (retryability classification, Retry-After parsing,
 * capped exponential backoff) and Speech-to-Text / Text-to-Speech Markdown sanitization.
 */
object HttpRetryPolicy {

    private val RETRYABLE_STATUS_CODES = setOf(408, 429, 500, 502, 503, 504)

    fun isRetryableStatus(code: Int): Boolean = code in RETRYABLE_STATUS_CODES

    fun parseRetryAfterMs(headerValue: String?, maxCapMs: Long = 10_000L): Long? {
        val raw = headerValue?.trim().orEmpty()
        if (raw.isEmpty()) return null
        val seconds = raw.toLongOrNull() ?: return null
        return (seconds.coerceAtLeast(1L) * 1000L).coerceAtMost(maxCapMs)
    }

    fun computeBackoffDelayMs(
        attempt: Int,
        retryAfterHeader: String? = null,
        baseDelayMs: Long = 700L,
        maxDelayMs: Long = 8_000L
    ): Long {
        parseRetryAfterMs(retryAfterHeader, maxCapMs = maxDelayMs.coerceAtLeast(10_000L))?.let {
            return it
        }
        val safeAttempt = attempt.coerceIn(0, 6)
        val raw = baseDelayMs shl safeAttempt
        return raw.coerceIn(250L, maxDelayMs)
    }
}

object SpeechMarkdownSanitizer {

    private val FENCED_CODE_REGEX = Regex("```[\\s\\S]*?```")
    private val INLINE_CODE_REGEX = Regex("`([^`]+)`")
    private val MARKDOWN_LINK_REGEX = Regex("\\[([^\\]]+)]\\((https?://[^)]+)\\)")
    private val BARE_URL_REGEX = Regex("https?://\\S+")
    private val CITATION_TAG_REGEX = Regex("\\[(\\d{1,3})]")
    private val HEADING_REGEX = Regex("(?m)^\\s{0,3}#{1,6}\\s+")
    private val BLOCKQUOTE_REGEX = Regex("(?m)^\\s*>+\\s?")
    private val LIST_MARKER_REGEX = Regex("(?m)^\\s*(?:[-*+]|\\d+\\.)\\s+")
    private val TABLE_DIVIDER_REGEX = Regex("(?m)^\\s*\\|?[\\s:\\-|]+\\|\\s*$")
    private val EMPHASIS_REGEX = Regex("(\\*\\*|__|~~|\\*|_)")
    private val MULTI_SPACE_REGEX = Regex("[ \\t]+")
    private val MULTI_NEWLINE_REGEX = Regex("\\n{2,}")

    fun containsArabic(text: String): Boolean =
        text.any { it in '\u0600'..'\u06FF' || it in '\u0750'..'\u077F' || it in '\u08A0'..'\u08FF' }

    fun sanitizeForSpeech(
        markdown: String,
        isArabicFallback: Boolean = false,
        maxChars: Int = 3600
    ): String {
        if (markdown.isBlank()) return ""
        val isArabic = containsArabic(markdown) || isArabicFallback
        val codeReplacement = if (isArabic) " مقتطف برمجي. " else " Code snippet omitted. "

        var cleaned = markdown.replace("\r\n", "\n")
        cleaned = FENCED_CODE_REGEX.replace(cleaned, codeReplacement)
        cleaned = MARKDOWN_LINK_REGEX.replace(cleaned) { it.groupValues[1] }
        cleaned = BARE_URL_REGEX.replace(cleaned, "")
        cleaned = CITATION_TAG_REGEX.replace(cleaned, "")
        cleaned = TABLE_DIVIDER_REGEX.replace(cleaned, "")
        cleaned = HEADING_REGEX.replace(cleaned, "")
        cleaned = BLOCKQUOTE_REGEX.replace(cleaned, "")
        cleaned = LIST_MARKER_REGEX.replace(cleaned, "")
        cleaned = INLINE_CODE_REGEX.replace(cleaned) { it.groupValues[1] }
        cleaned = EMPHASIS_REGEX.replace(cleaned, "")
        cleaned = cleaned.replace("|", ", ")
        cleaned = MULTI_NEWLINE_REGEX.replace(cleaned, ". ")
        cleaned = cleaned.replace("\n", " ")
        cleaned = MULTI_SPACE_REGEX.replace(cleaned, " ").trim()

        if (cleaned.length <= maxChars) return cleaned
        val slice = cleaned.substring(0, maxChars)
        val lastStop = maxOf(slice.lastIndexOf('.'), slice.lastIndexOf('!'), slice.lastIndexOf('?'), slice.lastIndexOf('؟'))
        return if (lastStop > maxChars / 2) {
            slice.substring(0, lastStop + 1).trim()
        } else {
            val lastSpace = slice.lastIndexOf(' ')
            if (lastSpace > maxChars / 2) slice.substring(0, lastSpace).trim() else slice.trim()
        }
    }
}
