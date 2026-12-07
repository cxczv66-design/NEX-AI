package com.example.ai

/**
 * State machine & streaming sentence chunker for Nex AI's interactive Live Voice Mode.
 * Pure Kotlin (no Android framework types) so it can be unit-tested on JVM.
 */
enum class LiveVoicePhase {
    CONNECTING,
    LISTENING,
    THINKING,
    SPEAKING,
    PAUSED,
    ERROR
}

enum class VoicePersona(
    val id: String,
    val pitch: Float,
    val rateMultiplier: Float,
    val titleEn: String,
    val titleAr: String
) {
    SOL("sol", 1.00f, 1.00f, "Sol • Warm", "سول • دافئ"),
    NOVA("nova", 1.07f, 1.05f, "Nova • Crisp", "نوفا • واضح"),
    EMBER("ember", 0.92f, 0.95f, "Ember • Deep", "إمبر • عميق"),
    SPARK("spark", 1.12f, 1.12f, "Spark • Bright", "سبارك • حيوي");

    companion object {
        fun fromId(id: String): VoicePersona =
            entries.firstOrNull { it.id == id } ?: SOL
    }
}

data class LiveVoiceSettings(
    val personaId: String = VoicePersona.SOL.id,
    val speechRate: Float = 1.05f,
    val autoListenLoop: Boolean = true,
    val showCaptions: Boolean = true
)

data class LiveVoiceTurn(
    val id: String,
    val role: String,
    val text: String
)

data class LiveVoiceUiState(
    val isActive: Boolean = false,
    val phase: LiveVoicePhase = LiveVoicePhase.PAUSED,
    val isMuted: Boolean = false,
    val isSearchingWeb: Boolean = false,
    val micAmplitude: Float = 0f,
    val liveTranscript: String = "",
    val aiCaptionText: String = "",
    val statusNotice: String? = null,
    val recentTurns: List<LiveVoiceTurn> = emptyList(),
    val settings: LiveVoiceSettings = LiveVoiceSettings()
)

/**
 * Incrementally extracts speakable, sentence-complete chunks from streamed LLM text
 * so TTS begins speaking after the very first sentence rather than waiting for full completion.
 */
class LiveSpeechChunker(
    private val isArabicFallback: Boolean = false,
    private val minSentenceChars: Int = 28
) {
    private var emittedEndIndex: Int = 0
    private val sentenceTerminators = charArrayOf('.', '!', '?', '؟', '؛', '\n')

    fun reset() {
        emittedEndIndex = 0
    }

    fun pushDelta(fullStreamText: String): List<String> {
        if (fullStreamText.length <= emittedEndIndex) return emptyList()
        val results = mutableListOf<String>()
        var cursor = emittedEndIndex

        // Never split inside an unclosed fenced code block
        while (cursor < fullStreamText.length) {
            val openFence = fullStreamText.indexOf("```", cursor)
            if (openFence in cursor until fullStreamText.length) {
                val closeFence = fullStreamText.indexOf("```", openFence + 3)
                if (closeFence < 0) {
                    // Wait until the fenced code block finishes streaming
                    break
                }
            }

            var splitIdx = -1
            for (i in cursor until fullStreamText.length) {
                val ch = fullStreamText[i]
                if (ch !in sentenceTerminators) continue
                val chunkLen = (i + 1) - cursor
                if (chunkLen < minSentenceChars) continue

                // Avoid splitting inside decimals like 3.14 or numbered list prefixes like "1. "
                if (ch == '.') {
                    val prev = fullStreamText.getOrNull(i - 1)
                    val next = fullStreamText.getOrNull(i + 1)
                    if (prev?.isDigit() == true && (next?.isDigit() == true || next == ' ')) {
                        continue
                    }
                    // Don't split on triple dots "..."
                    if (next == '.') continue
                }
                splitIdx = i + 1
                break
            }

            if (splitIdx < 0) break

            val rawSlice = fullStreamText.substring(cursor, splitIdx)
            val clean = SpeechMarkdownSanitizer.sanitizeForSpeech(
                markdown = rawSlice,
                isArabicFallback = isArabicFallback
            )
            cursor = splitIdx
            emittedEndIndex = cursor
            if (clean.isNotBlank()) {
                results.add(clean)
            }
        }
        return results
    }

    fun flushRemaining(fullFinalText: String): List<String> {
        if (fullFinalText.length <= emittedEndIndex) return emptyList()
        val tail = fullFinalText.substring(emittedEndIndex)
        emittedEndIndex = fullFinalText.length
        val clean = SpeechMarkdownSanitizer.sanitizeForSpeech(
            markdown = tail,
            isArabicFallback = isArabicFallback
        )
        return if (clean.isNotBlank()) listOf(clean) else emptyList()
    }
}
