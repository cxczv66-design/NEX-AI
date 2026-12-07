package com.example.data.local

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

@JsonClass(generateAdapter = true)
data class MessageVersion(
    val content: String,
    val providerId: String,
    val modelId: String,
    val reasoningText: String = "",
    val citationsJson: String = "",
    val searchSuggestionsHtml: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

object MessageVersionsCodec {

    private val moshi = Moshi.Builder().build()
    private val listType = Types.newParameterizedType(List::class.java, MessageVersion::class.java)
    private val listAdapter = moshi.adapter<List<MessageVersion>>(listType)

    fun decode(message: MessageEntity): List<MessageVersion> {
        val fallback = listOf(
            MessageVersion(
                content = message.content,
                providerId = message.providerId,
                modelId = message.modelId,
                reasoningText = message.reasoningText,
                citationsJson = message.citationsJson,
                searchSuggestionsHtml = message.searchSuggestionsHtml,
                createdAt = message.createdAt
            )
        )
        if (message.versionsJson.isBlank()) return fallback
        return try {
            val parsed = listAdapter.fromJson(message.versionsJson).orEmpty()
                .filter { it.content.isNotBlank() }
            parsed.ifEmpty { fallback }
        } catch (_: Exception) {
            fallback
        }
    }

    fun encode(versions: List<MessageVersion>): String =
        listAdapter.toJson(versions)

    fun appendVersion(
        existing: MessageEntity,
        newContent: String,
        providerId: String,
        modelId: String,
        reasoningText: String = "",
        citationsJson: String = "",
        searchSuggestionsHtml: String = ""
    ): MessageEntity {
        val currentVersions = if (existing.isError) emptyList() else decode(existing)
        val updated = currentVersions + MessageVersion(
            content = newContent,
            providerId = providerId,
            modelId = modelId,
            reasoningText = reasoningText,
            citationsJson = citationsJson,
            searchSuggestionsHtml = searchSuggestionsHtml,
            createdAt = System.currentTimeMillis()
        )
        return existing.copy(
            content = newContent,
            providerId = providerId,
            modelId = modelId,
            reasoningText = reasoningText,
            citationsJson = citationsJson,
            searchSuggestionsHtml = searchSuggestionsHtml,
            isError = false,
            versionsJson = encode(updated),
            activeVersionIndex = updated.lastIndex
        )
    }

    fun selectVersion(existing: MessageEntity, targetIndex: Int): MessageEntity {
        val versions = decode(existing)
        if (versions.isEmpty()) return existing
        val safeIndex = targetIndex.coerceIn(0, versions.lastIndex)
        val chosen = versions[safeIndex]
        return existing.copy(
            content = chosen.content,
            providerId = chosen.providerId,
            modelId = chosen.modelId,
            reasoningText = chosen.reasoningText,
            citationsJson = chosen.citationsJson,
            searchSuggestionsHtml = chosen.searchSuggestionsHtml,
            isError = false,
            versionsJson = if (existing.versionsJson.isBlank() && versions.size == 1) "" else encode(versions),
            activeVersionIndex = safeIndex
        )
    }
}
