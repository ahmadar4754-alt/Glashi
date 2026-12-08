package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface KisiDao {
    @Query("SELECT * FROM kisi_entries ORDER BY createdAt DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int = 200): Flow<List<KisiEntry>>

    @Query(
        """
        SELECT * FROM kisi_entries
        WHERE (:kategori = 'Semua' OR kategori = :kategori)
        ORDER BY id DESC
        LIMIT :limit
        """
    )
    fun observeByCategory(kategori: String, limit: Int = 250): Flow<List<KisiEntry>>

    @Query(
        """
        SELECT kisi_entries.* FROM kisi_entries
        JOIN kisi_entries_fts ON kisi_entries.id = kisi_entries_fts.rowid
        WHERE kisi_entries_fts MATCH :ftsQuery
        AND (:kategori = 'Semua' OR kisi_entries.kategori = :kategori)
        LIMIT :limit
        """
    )
    suspend fun searchFts(
        ftsQuery: String,
        kategori: String = "Semua",
        limit: Int = 100
    ): List<KisiEntry>

    @Query(
        """
        SELECT * FROM kisi_entries
        WHERE (:kategori = 'Semua' OR kategori = :kategori)
          AND (
            pertanyaan LIKE '%' || :query || '%'
            OR jawaban LIKE '%' || :query || '%'
            OR modulName LIKE '%' || :query || '%'
            OR kodeModul LIKE '%' || :query || '%'
            OR penjelasan LIKE '%' || :query || '%'
          )
        ORDER BY id DESC
        LIMIT :limit
        """
    )
    suspend fun searchLike(
        query: String,
        kategori: String = "Semua",
        limit: Int = 60
    ): List<KisiEntry>

    @Query("SELECT * FROM kisi_entries ORDER BY id ASC")
    suspend fun getAllForExport(): List<KisiEntry>

    @Query("SELECT * FROM kisi_entries ORDER BY id ASC LIMIT :limit OFFSET :offset")
    suspend fun getPage(limit: Int, offset: Int): List<KisiEntry>

    @Query("SELECT COUNT(*) FROM kisi_entries")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM kisi_entries")
    suspend fun getTotalCount(): Int

    @Query("SELECT COUNT(DISTINCT modulName) FROM kisi_entries")
    fun observeModuleCount(): Flow<Int>

    @Query("SELECT DISTINCT kategori FROM kisi_entries WHERE kategori != '' ORDER BY kategori ASC")
    fun observeCategories(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: KisiEntry): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<KisiEntry>)

    @Update
    suspend fun update(entry: KisiEntry)

    @Query("DELETE FROM kisi_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM kisi_entries")
    suspend fun deleteAll()
}

@Dao
interface ImportBatchDao {
    @Query("SELECT * FROM import_batches ORDER BY importedAt DESC")
    fun observeAll(): Flow<List<ImportBatch>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(batch: ImportBatch): Long

    @Query("DELETE FROM import_batches")
    suspend fun deleteAll()
}

@Dao
interface ChatHistoryDao {
    @Query("SELECT * FROM chat_history ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ChatHistoryItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ChatHistoryItem): Long

    @Query("DELETE FROM chat_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM chat_history")
    suspend fun deleteAll()
}
