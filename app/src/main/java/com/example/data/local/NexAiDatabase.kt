package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        ProviderConfigEntity::class,
        SavedResponseEntity::class,
        ArenaSessionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NexAiDatabase : RoomDatabase() {
    abstract fun nexAiDao(): NexAiDao

    companion object {
        @Volatile
        private var INSTANCE: NexAiDatabase? = null

        fun getInstance(context: Context): NexAiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NexAiDatabase::class.java,
                    "nex_ai_database.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
