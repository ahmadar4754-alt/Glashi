package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        KisiEntry::class,
        KisiEntryFts::class,
        ImportBatch::class,
        ChatHistoryItem::class
    ],
    version = 1,
    exportSchema = false
)
abstract class KisiDatabase : RoomDatabase() {
    abstract fun kisiDao(): KisiDao
    abstract fun importBatchDao(): ImportBatchDao
    abstract fun chatHistoryDao(): ChatHistoryDao

    companion object {
        const val DATABASE_NAME = "kisiai_vault.db"

        @Volatile
        private var INSTANCE: KisiDatabase? = null

        fun getInstance(context: Context): KisiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KisiDatabase::class.java,
                    DATABASE_NAME
                )
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
