package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface NexAiDao {
    // Conversations
    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
    fun observeConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE title LIKE '%' || :query || '%' OR preview LIKE '%' || :query || '%' ORDER BY updatedAt DESC")
    fun searchConversations(query: String): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id LIMIT 1")
    suspend fun getConversation(id: String): ConversationEntity?

    // @Upsert updates the existing row in place. The previous REPLACE strategy deleted the parent row,
    // and ON DELETE CASCADE then wiped every message of the conversation right after each reply.
    @Upsert
    suspend fun upsertConversation(conversation: ConversationEntity)

    @Query("UPDATE conversations SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    suspend fun renameConversation(id: String, title: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE conversations SET providerId = :providerId, modelId = :modelId, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateConversationModel(id: String, providerId: String, modelId: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteConversation(id: String)

    @Query("DELETE FROM conversations")
    suspend fun clearAllConversations()

    @Query("DELETE FROM conversations WHERE updatedAt < :cutoffTimestamp")
    suspend fun deleteConversationsOlderThan(cutoffTimestamp: Long)

    // Messages
    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    fun observeMessages(conversationId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    suspend fun getMessagesOnce(conversationId: String): List<MessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: MessageEntity)

    @Query("UPDATE messages SET feedback = :feedback WHERE id = :messageId")
    suspend fun updateMessageFeedback(messageId: String, feedback: Int)

    @Query("DELETE FROM messages WHERE id = :messageId")
    suspend fun deleteMessage(messageId: String)

    @Query("DELETE FROM messages WHERE conversationId = :conversationId AND createdAt >= :fromTimestamp")
    suspend fun deleteMessagesFrom(conversationId: String, fromTimestamp: Long)

    @Query("DELETE FROM messages WHERE conversationId = :conversationId AND createdAt > :afterTimestamp")
    suspend fun deleteMessagesAfter(conversationId: String, afterTimestamp: Long)

    // Provider Configs
    @Query("SELECT * FROM provider_configs")
    fun observeProviderConfigs(): Flow<List<ProviderConfigEntity>>

    @Query("SELECT * FROM provider_configs WHERE providerId = :providerId LIMIT 1")
    suspend fun getProviderConfig(providerId: String): ProviderConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProviderConfig(config: ProviderConfigEntity)

    // Saved Responses
    @Query("SELECT * FROM saved_responses ORDER BY createdAt DESC")
    fun observeSavedResponses(): Flow<List<SavedResponseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedResponse(saved: SavedResponseEntity)

    @Query("DELETE FROM saved_responses WHERE id = :id")
    suspend fun deleteSavedResponse(id: String)

    @Query("DELETE FROM saved_responses")
    suspend fun clearAllSavedResponses()

    // Arena Sessions
    @Query("SELECT * FROM arena_sessions ORDER BY createdAt DESC")
    fun observeArenaSessions(): Flow<List<ArenaSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArenaSession(session: ArenaSessionEntity)

    @Query("DELETE FROM arena_sessions WHERE id = :id")
    suspend fun deleteArenaSession(id: String)

    @Query("DELETE FROM arena_sessions")
    suspend fun clearAllArenaSessions()
}
