package com.example.ai

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

enum class ResponseTransformMode(
    val id: String,
    val labelEn: String,
    val labelAr: String,
    private val instructionEn: String,
    private val instructionAr: String
) {
    SHORTER(
        id = "shorter",
        labelEn = "Shorter",
        labelAr = "اختصر",
        instructionEn = "Rewrite your previous response to be concise and direct while keeping every essential fact.",
        instructionAr = "أعد صياغة إجابتك السابقة لتكون مختصرة ومباشرة مع الحفاظ على كل الحقائق الأساسية."
    ),
    DETAILED(
        id = "detailed",
        labelEn = "More detail",
        labelAr = "فصّل أكثر",
        instructionEn = "Expand your previous response with deeper explanation, practical examples, and clear headings.",
        instructionAr = "فصّل إجابتك السابقة بشرح أعمق وأمثلة عملية وعناوين واضحة."
    ),
    TABLE(
        id = "table",
        labelEn = "As table",
        labelAr = "كجدول",
        instructionEn = "Reorganize your previous response into a clean, well-structured Markdown table.",
        instructionAr = "أعد تنظيم إجابتك السابقة في جدول Markdown منظم وواضح."
    ),
    SIMPLER(
        id = "simpler",
        labelEn = "Simpler",
        labelAr = "بسّط",
        instructionEn = "Rewrite your previous response in plain, easy-to-understand language for anyone.",
        instructionAr = "أعد كتابة إجابتك السابقة بلغة مبسطة وواضحة يسهل فهمها."
    );

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
    fun instruction(isArabic: Boolean): String = if (isArabic) instructionAr else instructionEn
}

@JsonClass(generateAdapter = true)
internal data class FollowUpSuggestionsEnvelope(
    val suggestions: List<String> = emptyList()
)

object FollowUpSuggestionsParser {
    private val moshi = Moshi.Builder().build()
    private val stringListAdapter = moshi.adapter<List<String>>(
        Types.newParameterizedType(List::class.java, String::class.java)
    )
    private val envelopeAdapter = moshi.adapter(FollowUpSuggestionsEnvelope::class.java)

    fun parse(raw: String): List<String> {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return emptyList()

        // Strip optional code fence if returned by third-party providers
        val cleaned = trimmed
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        // Try JSON array or {"suggestions": [...]}
        runCatching {
            val list = when {
                cleaned.startsWith("[") -> stringListAdapter.fromJson(cleaned).orEmpty()
                cleaned.startsWith("{") -> envelopeAdapter.fromJson(cleaned)?.suggestions.orEmpty()
                else -> emptyList()
            }
            val normalized = list
                .map { it.trim() }
                .filter { it.length in 5..96 }
                .distinct()
                .take(3)
            if (normalized.isNotEmpty()) return normalized
        }

        // Fallback: line-by-line extraction
        return cleaned.lines()
            .map { line ->
                line.trim()
                    .replace(Regex("^(\\d+[.)]|[-*•])\\s*"), "")
                    .trim('"', '\'', ' ')
            }
            .filter { it.length in 5..96 && !it.startsWith("{") && !it.startsWith("[") }
            .distinct()
            .take(3)
    }
}
