package com.example.data.local

import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "kisi_entries",
    indices = [
        Index(value = ["kategori"]),
        Index(value = ["modulName"]),
        Index(value = ["kodeModul"])
    ]
)
data class KisiEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val kodeModul: String,
    val modulName: String,
    val kategori: String,
    val pertanyaan: String,
    val jawaban: String,
    val penjelasan: String = "",
    val sumberFile: String = "Input Manual",
    val createdAt: Long = System.currentTimeMillis()
)

@Fts4(contentEntity = KisiEntry::class)
@Entity(tableName = "kisi_entries_fts")
data class KisiEntryFts(
    val kodeModul: String,
    val modulName: String,
    val kategori: String,
    val pertanyaan: String,
    val jawaban: String,
    val penjelasan: String
)

@Entity(tableName = "import_batches")
data class ImportBatch(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fileName: String,
    val format: String,
    val rowCount: Int,
    val fileSizeBytes: Long,
    val importedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_history")
data class ChatHistoryItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val questionText: String,
    val extractedQuestion: String = "",
    val imagePath: String? = null,
    val answerText: String,
    val explanationText: String,
    val basisStatus: String,
    val confidenceLabel: String,
    val citedModulesSummary: String,
    val createdAt: Long = System.currentTimeMillis()
)
