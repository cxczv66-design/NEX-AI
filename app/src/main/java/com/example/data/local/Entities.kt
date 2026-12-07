package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val providerId: String,
    val modelId: String,
    val toolId: String? = null,
    val preview: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("conversationId")]
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val role: String, // "user" or "assistant"
    val content: String,
    val providerId: String,
    val modelId: String,
    val attachmentSummary: String = "",
    val generatedImagePaths: String = "", // pipe-delimited local cached image paths
    val feedback: Int = 0, // 0 none, 1 liked, -1 disliked
    val isError: Boolean = false,
    val versionsJson: String = "",
    val activeVersionIndex: Int = 0,
    val reasoningText: String = "",
    val citationsJson: String = "",
    val searchSuggestionsHtml: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "provider_configs")
data class ProviderConfigEntity(
    @PrimaryKey val providerId: String,
    val enabled: Boolean = true,
    val selectedModelId: String = "",
    val cachedModelsJson: String = "",
    val connectionStatus: String = "UNTESTED",
    val statusMessage: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_responses")
data class SavedResponseEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val providerId: String,
    val modelId: String,
    val category: String = "Chat",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "arena_sessions")
data class ArenaSessionEntity(
    @PrimaryKey val id: String,
    val prompt: String,
    val resultsJson: String,
    val createdAt: Long = System.currentTimeMillis()
)
