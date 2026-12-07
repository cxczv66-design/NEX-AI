package com.example.ai

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.util.UUID

@JsonClass(generateAdapter = true)
data class UserMemoryItem(
    val id: String = UUID.randomUUID().toString(),
    val fact: String,
    val category: String = "general",
    val createdAt: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class MemoryExtractionEnvelope(
    val facts: List<String> = emptyList()
)

object UserMemoryCodec {
    private val moshi: Moshi by lazy { Moshi.Builder().build() }
    private val listType by lazy {
        Types.newParameterizedType(List::class.java, UserMemoryItem::class.java)
    }
    private val listAdapter by lazy { moshi.adapter<List<UserMemoryItem>>(listType) }

    fun decode(json: String): List<UserMemoryItem> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            listAdapter.fromJson(json).orEmpty().filter { it.fact.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun encode(items: List<UserMemoryItem>): String {
        if (items.isEmpty()) return ""
        return runCatching { listAdapter.toJson(items) }.getOrDefault("")
    }

    fun addFact(
        existing: List<UserMemoryItem>,
        rawFact: String,
        category: String = "general",
        maxItems: Int = 25
    ): List<UserMemoryItem> {
        val cleaned = rawFact.trim().replace(Regex("\\s+"), " ").take(180)
        if (cleaned.length < 4) return existing

        val normNew = normalizeForMatch(cleaned)
        val duplicate = existing.any { item ->
            val normOld = normalizeForMatch(item.fact)
            normOld == normNew ||
                (normOld.length > 8 && normNew.length > 8 && (normOld.contains(normNew) || normNew.contains(normOld)))
        }
        if (duplicate) return existing

        val updated = existing + UserMemoryItem(
            id = UUID.randomUUID().toString(),
            fact = cleaned,
            category = category.ifBlank { "general" },
            createdAt = System.currentTimeMillis()
        )
        return if (updated.size > maxItems) updated.takeLast(maxItems) else updated
    }

    fun removeFact(existing: List<UserMemoryItem>, id: String): List<UserMemoryItem> =
        existing.filterNot { it.id == id }

    private fun normalizeForMatch(value: String): String =
        value.lowercase()
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
}

object MemoryExtractionParser {
    private val moshi: Moshi by lazy { Moshi.Builder().build() }
    private val listType by lazy {
        Types.newParameterizedType(List::class.java, String::class.java)
    }
    private val listAdapter by lazy { moshi.adapter<List<String>>(listType) }
    private val envelopeAdapter by lazy { moshi.adapter(MemoryExtractionEnvelope::class.java) }

    fun parse(raw: String): List<String> {
        val trimmed = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        if (trimmed.isBlank() || trimmed == "[]") return emptyList()

        // Try direct JSON array
        val arrStart = trimmed.indexOf('[')
        val arrEnd = trimmed.lastIndexOf(']')
        if (arrStart >= 0 && arrEnd > arrStart) {
            val parsed = runCatching {
                listAdapter.fromJson(trimmed.substring(arrStart, arrEnd + 1)).orEmpty()
            }.getOrNull()
            if (parsed != null) {
                return cleanFacts(parsed)
            }
        }

        // Try JSON object {"facts": [...]}
        val objStart = trimmed.indexOf('{')
        val objEnd = trimmed.lastIndexOf('}')
        if (objStart >= 0 && objEnd > objStart) {
            val parsedObj = runCatching {
                envelopeAdapter.fromJson(trimmed.substring(objStart, objEnd + 1))
            }.getOrNull()
            if (parsedObj != null) {
                return cleanFacts(parsedObj.facts)
            }
        }

        return emptyList()
    }

    private fun cleanFacts(items: List<String>): List<String> =
        items.asSequence()
            .map { it.trim().replace(Regex("\\s+"), " ").take(180) }
            .filter { it.length in 6..180 }
            .distinctBy { it.lowercase() }
            .take(2)
            .toList()
}
