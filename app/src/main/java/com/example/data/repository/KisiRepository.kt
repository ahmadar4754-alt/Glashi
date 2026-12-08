package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.StatFs
import android.provider.OpenableColumns
import androidx.room.withTransaction
import com.example.data.local.ChatHistoryItem
import com.example.data.local.ImportBatch
import com.example.data.local.KisiDatabase
import com.example.data.local.KisiEntry
import com.example.data.parser.JsonBackupCodec
import com.example.data.parser.XlsxStreamParser
import com.example.data.parser.XlsxTemplateWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

data class VaultStorageStats(
    val totalEntries: Int,
    val totalModules: Int,
    val databaseBytes: Long,
    val screenshotBytes: Long,
    val totalUsedBytes: Long,
    val vaultQuotaBytes: Long = TEN_GB_BYTES,
    val deviceFreeBytes: Long
) {
    val usageFraction: Float
        get() = (totalUsedBytes.toDouble() / vaultQuotaBytes.toDouble()).toFloat().coerceIn(0f, 1f)

    companion object {
        const val TEN_GB_BYTES: Long = 10L * 1024L * 1024L * 1024L
    }
}

data class ImportResult(
    val fileName: String,
    val format: String,
    val importedCount: Int,
    val skippedCount: Int
)

class KisiRepository(private val context: Context) {

    private val db = KisiDatabase.getInstance(context)
    private val kisiDao = db.kisiDao()
    private val batchDao = db.importBatchDao()
    private val historyDao = db.chatHistoryDao()

    private val screenshotsDir: File by lazy {
        File(context.filesDir, "screenshots").apply { mkdirs() }
    }

    fun observeTotalCount(): Flow<Int> = kisiDao.observeTotalCount()
    fun observeModuleCount(): Flow<Int> = kisiDao.observeModuleCount()
    fun observeCategories(): Flow<List<String>> = kisiDao.observeCategories()
    fun observeImportBatches(): Flow<List<ImportBatch>> = batchDao.observeAll()
    fun observeChatHistory(): Flow<List<ChatHistoryItem>> = historyDao.observeAll()

    fun observeEntries(kategori: String): Flow<List<KisiEntry>> =
        kisiDao.observeByCategory(kategori = kategori, limit = 250)

    suspend fun searchBrowseEntries(query: String, kategori: String): List<KisiEntry> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isBlank()) {
                return@withContext emptyList()
            }
            val ftsQuery = buildFtsQuery(trimmed, requireAll = false)
            val ftsHits = if (ftsQuery.isNotBlank()) {
                runCatching { kisiDao.searchFts(ftsQuery, kategori, limit = 120) }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
            if (ftsHits.isNotEmpty()) {
                rankEntries(trimmed, ftsHits)
            } else {
                kisiDao.searchLike(trimmed, kategori, limit = 80)
            }
        }

    suspend fun searchForContext(queryText: String, limit: Int = 10): List<KisiEntry> =
        withContext(Dispatchers.IO) {
            val trimmed = queryText.trim()
            if (trimmed.isBlank()) return@withContext emptyList()

            val ftsQuery = buildFtsQuery(trimmed, requireAll = false)
            val candidates = LinkedHashMap<Long, KisiEntry>()

            if (ftsQuery.isNotBlank()) {
                runCatching {
                    kisiDao.searchFts(ftsQuery, "Semua", limit = 60)
                }.getOrNull()?.forEach { candidates[it.id] = it }
            }

            if (candidates.size < limit) {
                val keywords = extractKeywords(trimmed).take(4)
                for (kw in keywords) {
                    kisiDao.searchLike(kw, "Semua", limit = 15).forEach {
                        candidates[it.id] = it
                    }
                }
            }

            rankEntries(trimmed, candidates.values.toList()).take(limit)
        }

    suspend fun upsertEntry(entry: KisiEntry) = withContext(Dispatchers.IO) {
        if (entry.id == 0L) {
            kisiDao.insert(entry)
        } else {
            kisiDao.update(entry)
        }
    }

    suspend fun deleteEntry(id: Long) = withContext(Dispatchers.IO) {
        kisiDao.deleteById(id)
    }

    suspend fun clearKnowledgeBase() = withContext(Dispatchers.IO) {
        db.withTransaction {
            kisiDao.deleteAll()
            batchDao.deleteAll()
        }
    }

    suspend fun loadSampleRetailPack(): Int = withContext(Dispatchers.IO) {
        val entries = SampleKisiPack.retailTrainingEntries()
        db.withTransaction {
            kisiDao.insertAll(entries)
            batchDao.insert(
                ImportBatch(
                    fileName = "Paket_Contoh_Ritel_KisiAI.xlsx",
                    format = "SAMPLE",
                    rowCount = entries.size,
                    fileSizeBytes = 12_400L
                )
            )
        }
        entries.size
    }

    suspend fun importFromUri(
        uri: Uri,
        onProgress: (Int) -> Unit = {}
    ): ImportResult = withContext(Dispatchers.IO) {
        val fileName = resolveFileName(uri)
        val fileSize = resolveFileSize(uri)
        val lowerName = fileName.lowercase(Locale.getDefault())
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase(Locale.getDefault())

        val isJson = lowerName.endsWith(".json") || mime.contains("json")
        val isXlsx = lowerName.endsWith(".xlsx") || mime.contains("spreadsheetml")

        if (!isJson && !isXlsx) {
            throw IllegalArgumentException(
                "Format file tidak didukung ($fileName). Pilih file Excel (.xlsx) atau pencadangan (.json)."
            )
        }

        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Tidak dapat membuka berkas yang dipilih.")

        input.use { stream ->
            if (isXlsx) {
                val summary = XlsxStreamParser.parseToBatches(
                    inputStream = stream,
                    sourceFileName = fileName,
                    cacheDir = context.cacheDir,
                    onProgress = onProgress
                ) { batch ->
                    db.withTransaction {
                        kisiDao.insertAll(batch)
                    }
                }
                if (summary.totalRowsImported == 0) {
                    throw IllegalStateException(
                        "Tidak ada baris soal-jawaban yang valid ditemukan pada file .xlsx ini. Pastikan kolom Pertanyaan dan Jawaban terisi."
                    )
                }
                batchDao.insert(
                    ImportBatch(
                        fileName = fileName,
                        format = "XLSX",
                        rowCount = summary.totalRowsImported,
                        fileSizeBytes = fileSize
                    )
                )
                ImportResult(
                    fileName = fileName,
                    format = "XLSX",
                    importedCount = summary.totalRowsImported,
                    skippedCount = summary.skippedRows
                )
            } else {
                val count = JsonBackupCodec.importStream(
                    inputStream = stream,
                    sourceFileName = fileName,
                    onProgress = onProgress
                ) { batch ->
                    db.withTransaction {
                        kisiDao.insertAll(batch)
                    }
                }
                if (count == 0) {
                    throw IllegalStateException("File JSON tidak berisi data kisi-kisi yang valid.")
                }
                batchDao.insert(
                    ImportBatch(
                        fileName = fileName,
                        format = "JSON",
                        rowCount = count,
                        fileSizeBytes = fileSize
                    )
                )
                ImportResult(
                    fileName = fileName,
                    format = "JSON",
                    importedCount = count,
                    skippedCount = 0
                )
            }
        }
    }

    suspend fun exportJsonToUri(uri: Uri): Int = withContext(Dispatchers.IO) {
        val out = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("Gagal membuat berkas tujuan ekspor JSON.")
        out.use { stream ->
            JsonBackupCodec.exportStream(stream) { limit, offset ->
                kisiDao.getPage(limit, offset)
            }
        }
    }

    suspend fun exportXlsxToUri(uri: Uri): Int = withContext(Dispatchers.IO) {
        val entries = kisiDao.getAllForExport()
        val out = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("Gagal membuat berkas tujuan ekspor .xlsx.")
        out.use { stream ->
            XlsxTemplateWriter.writeEntriesToXlsx(stream, entries)
        }
        entries.size
    }

    suspend fun saveHistory(item: ChatHistoryItem) = withContext(Dispatchers.IO) {
        historyDao.insert(item)
    }

    suspend fun deleteHistoryItem(item: ChatHistoryItem) = withContext(Dispatchers.IO) {
        item.imagePath?.let { path ->
            runCatching { File(path).delete() }
        }
        historyDao.deleteById(item.id)
    }

    suspend fun clearChatHistory() = withContext(Dispatchers.IO) {
        historyDao.deleteAll()
        screenshotsDir.listFiles()?.forEach { it.delete() }
    }

    suspend fun clearScreenshotCache(): Int = withContext(Dispatchers.IO) {
        var deleted = 0
        screenshotsDir.listFiles()?.forEach {
            if (it.delete()) deleted++
        }
        deleted
    }

    suspend fun prepareLocalScreenshot(sourceUri: Uri): Pair<String, Bitmap> =
        withContext(Dispatchers.IO) {
            val bitmap = decodeScaledBitmap(sourceUri, maxDimension = 1600)
                ?: throw IllegalStateException("Gagal membaca gambar tangkapan layar.")

            val targetFile = File(screenshotsDir, "shot_${UUID.randomUUID()}.jpg")
            FileOutputStream(targetFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            targetFile.absolutePath to bitmap
        }

    suspend fun loadBitmapFromPath(path: String): Bitmap? = withContext(Dispatchers.IO) {
        if (!File(path).exists()) return@withContext null
        BitmapFactory.decodeFile(path)
    }

    suspend fun computeStorageStats(): VaultStorageStats = withContext(Dispatchers.IO) {
        val dbFile = context.getDatabasePath(KisiDatabase.DATABASE_NAME)
        val walFile = File("${dbFile.absolutePath}-wal")
        val shmFile = File("${dbFile.absolutePath}-shm")

        val dbBytes = listOf(dbFile, walFile, shmFile)
            .filter { it.exists() }
            .sumOf { it.length() }

        val mediaBytes = screenshotsDir.listFiles()
            ?.filter { it.isFile }
            ?.sumOf { it.length() }
            ?: 0L

        val totalEntries = kisiDao.getTotalCount()
        val statFs = StatFs(context.filesDir.absolutePath)
        val freeBytes = statFs.availableBytes

        VaultStorageStats(
            totalEntries = totalEntries,
            totalModules = 0, // updated reactively in ViewModel flow
            databaseBytes = dbBytes,
            screenshotBytes = mediaBytes,
            totalUsedBytes = dbBytes + mediaBytes,
            deviceFreeBytes = freeBytes
        )
    }

    private fun decodeScaledBitmap(uri: Uri, maxDimension: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        val width = boundsOpts.outWidth
        val height = boundsOpts.outHeight
        if (width <= 0 || height <= 0) return null

        var sampleSize = 1
        while (width / sampleSize > maxDimension || height / sampleSize > maxDimension) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        }
    }

    private fun resolveFileName(uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "berkas_impor"
    }

    private fun resolveFileSize(uri: Uri): Long {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0) return cursor.getLong(idx)
                }
            }
        return 0L
    }

    private fun extractKeywords(text: String): List<String> {
        val stopwords = setOf(
            "yang", "dan", "di", "ke", "dari", "adalah", "apa", "bagaimana", "kapan", "siapa",
            "mengapa", "kenapa", "berapa", "mana", "untuk", "pada", "dengan", "atau", "jika",
            "bila", "apabila", "oleh", "tentang", "dalam", "sebagai", "agar", "supaya", "dapat",
            "bisa", "harus", "wajib", "soal", "pertanyaan", "jawaban", "berikut", "ini", "itu",
            "the", "and", "for", "with", "what", "how", "when", "why", "which", "are", "is"
        )
        return Regex("[\\p{L}\\p{N}]{2,}")
            .findAll(text.lowercase(Locale.getDefault()))
            .map { it.value }
            .filter { it !in stopwords }
            .distinct()
            .take(12)
            .toList()
    }

    private fun buildFtsQuery(text: String, requireAll: Boolean): String {
        val tokens = extractKeywords(text)
            .ifEmpty {
                Regex("[\\p{L}\\p{N}]{2,}")
                    .findAll(text.lowercase(Locale.getDefault()))
                    .map { it.value }
                    .distinct()
                    .take(8)
                    .toList()
            }
        if (tokens.isEmpty()) return ""
        val separator = if (requireAll) " AND " else " OR "
        return tokens.joinToString(separator) { "${it}*" }
    }

    private fun rankEntries(query: String, items: List<KisiEntry>): List<KisiEntry> {
        val keywords = extractKeywords(query)
        val normalizedQuery = query.lowercase(Locale.getDefault())
        return items.sortedByDescending { item ->
            val qLower = item.pertanyaan.lowercase(Locale.getDefault())
            val aLower = item.jawaban.lowercase(Locale.getDefault())
            val mLower = item.modulName.lowercase(Locale.getDefault())
            val cLower = item.kodeModul.lowercase(Locale.getDefault())
            var score = 0
            if (qLower.contains(normalizedQuery)) score += 30
            if (cLower.contains(normalizedQuery)) score += 20
            for (kw in keywords) {
                if (qLower.contains(kw)) score += 5
                if (mLower.contains(kw)) score += 3
                if (aLower.contains(kw)) score += 2
                if (cLower.contains(kw)) score += 4
            }
            score
        }
    }
}
