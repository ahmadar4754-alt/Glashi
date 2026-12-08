package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.GroundedAnswerResult
import com.example.data.ai.KisiAiEngine
import com.example.data.local.ChatHistoryItem
import com.example.data.local.ImportBatch
import com.example.data.local.KisiEntry
import com.example.data.repository.KisiRepository
import com.example.data.repository.VaultStorageStats
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "KisiViewModel"

sealed interface AnswerUiState {
    data object Idle : AnswerUiState
    data object ExtractingScreenshot : AnswerUiState
    data object SearchingLocalBank : AnswerUiState
    data class AnalyzingWithAi(val matchedLocalCount: Int) : AnswerUiState
    data class Success(
        val result: GroundedAnswerResult,
        val questionText: String,
        val screenshotPath: String?
    ) : AnswerUiState
    data class Error(val message: String) : AnswerUiState
}

sealed interface ImportExportUiState {
    data object Idle : ImportExportUiState
    data class Importing(val processedRows: Int) : ImportExportUiState
    data object Exporting : ImportExportUiState
    data class Completed(val message: String) : ImportExportUiState
    data class Error(val message: String) : ImportExportUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class KisiViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = KisiRepository(application.applicationContext)
    private val aiEngine = KisiAiEngine()

    private val _questionInput = MutableStateFlow("")
    val questionInput: StateFlow<String> = _questionInput.asStateFlow()

    private val _attachedScreenshotPath = MutableStateFlow<String?>(null)
    val attachedScreenshotPath: StateFlow<String?> = _attachedScreenshotPath.asStateFlow()

    private val _attachedBitmap = MutableStateFlow<Bitmap?>(null)

    private val _answerState = MutableStateFlow<AnswerUiState>(AnswerUiState.Idle)
    val answerState: StateFlow<AnswerUiState> = _answerState.asStateFlow()

    private val _importExportState = MutableStateFlow<ImportExportUiState>(ImportExportUiState.Idle)
    val importExportState: StateFlow<ImportExportUiState> = _importExportState.asStateFlow()

    private val _bankSearchQuery = MutableStateFlow("")
    val bankSearchQuery: StateFlow<String> = _bankSearchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Semua")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _storageRefreshTick = MutableStateFlow(0)

    val totalEntries: StateFlow<Int> = repository.observeTotalCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalModules: StateFlow<Int> = repository.observeModuleCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val categories: StateFlow<List<String>> = repository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val importBatches: StateFlow<List<ImportBatch>> = repository.observeImportBatches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatHistory: StateFlow<List<ChatHistoryItem>> = repository.observeChatHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bankEntries: StateFlow<List<KisiEntry>> = combine(
        _bankSearchQuery,
        _selectedCategory
    ) { query, category -> query to category }
        .flatMapLatest { (query, category) ->
            if (query.isBlank()) {
                repository.observeEntries(category)
            } else {
                flow {
                    emit(repository.searchBrowseEntries(query, category))
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val storageStats: StateFlow<VaultStorageStats> = combine(
        totalEntries,
        totalModules,
        _storageRefreshTick
    ) { entries, modules, _ ->
        val stats = repository.computeStorageStats()
        stats.copy(totalEntries = entries, totalModules = modules)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        VaultStorageStats(
            totalEntries = 0,
            totalModules = 0,
            databaseBytes = 0L,
            screenshotBytes = 0L,
            totalUsedBytes = 0L,
            deviceFreeBytes = 0L
        )
    )

    fun updateQuestionInput(value: String) {
        _questionInput.value = value
    }

    fun updateBankSearchQuery(query: String) {
        _bankSearchQuery.value = query
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun attachScreenshot(uri: Uri) {
        viewModelScope.launch {
            try {
                val (path, bitmap) = repository.prepareLocalScreenshot(uri)
                _attachedScreenshotPath.value = path
                _attachedBitmap.value = bitmap
                _storageRefreshTick.value++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to prepare screenshot", e)
                _answerState.value = AnswerUiState.Error(
                    e.localizedMessage ?: "Gagal memuat gambar tangkapan layar."
                )
            }
        }
    }

    fun clearAttachedScreenshot() {
        _attachedScreenshotPath.value = null
        _attachedBitmap.value = null
    }

    fun submitQuestion() {
        val rawQuestion = _questionInput.value.trim()
        val bitmap = _attachedBitmap.value
        val screenshotPath = _attachedScreenshotPath.value

        if (rawQuestion.isBlank() && bitmap == null) {
            _answerState.value = AnswerUiState.Error(
                "Masukkan teks soal atau lampirkan tangkapan layar terlebih dahulu."
            )
            return
        }

        viewModelScope.launch {
            try {
                var extractedQuestion = ""
                var searchQuery = rawQuestion

                if (bitmap != null) {
                    _answerState.value = AnswerUiState.ExtractingScreenshot
                    val extraction = aiEngine.extractFromScreenshot(bitmap, rawQuestion)
                    extractedQuestion = extraction.extractedQuestion
                    val combinedKeywords = (listOf(rawQuestion, extractedQuestion) + extraction.searchKeywords)
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                    searchQuery = combinedKeywords
                }

                _answerState.value = AnswerUiState.SearchingLocalBank
                val matchedReferences = repository.searchForContext(searchQuery, limit = 10)
                val bankCount = totalEntries.value

                _answerState.value = AnswerUiState.AnalyzingWithAi(matchedReferences.size)
                val result = aiEngine.generateGroundedAnswer(
                    questionText = rawQuestion,
                    extractedQuestion = extractedQuestion,
                    bitmap = bitmap,
                    matchedReferences = matchedReferences,
                    totalBankCount = bankCount
                )

                val displayQuestion = rawQuestion.ifBlank {
                    result.ringkasanSoal.ifBlank { "Analisis Tangkapan Layar Soal" }
                }

                repository.saveHistory(
                    ChatHistoryItem(
                        questionText = displayQuestion,
                        extractedQuestion = extractedQuestion,
                        imagePath = screenshotPath,
                        answerText = result.jawabanUtama,
                        explanationText = result.penjelasan,
                        basisStatus = result.statusBasis,
                        confidenceLabel = result.tingkatKeyakinan,
                        citedModulesSummary = result.citedEntries.joinToString(", ") {
                            "${it.kodeModul} (${it.modulName})"
                        }
                    )
                )
                _storageRefreshTick.value++
                _answerState.value = AnswerUiState.Success(
                    result = result,
                    questionText = displayQuestion,
                    screenshotPath = screenshotPath
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI analysis timed out", e)
                _answerState.value = AnswerUiState.Error(
                    "Waktu analisis AI habis. Periksa koneksi internet dan coba ulangi."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to answer question", e)
                _answerState.value = AnswerUiState.Error(
                    e.localizedMessage ?: "Terjadi kesalahan saat menganalisis soal."
                )
            }
        }
    }

    fun resetAnswerState() {
        _answerState.value = AnswerUiState.Idle
    }

    fun saveManualEntry(
        existingId: Long,
        kodeModul: String,
        modulName: String,
        kategori: String,
        pertanyaan: String,
        jawaban: String,
        penjelasan: String
    ) {
        viewModelScope.launch {
            repository.upsertEntry(
                KisiEntry(
                    id = existingId,
                    kodeModul = kodeModul.trim().ifBlank { "MANUAL-01" },
                    modulName = modulName.trim().ifBlank { "Modul Umum" },
                    kategori = kategori.trim().ifBlank { "Umum" },
                    pertanyaan = pertanyaan.trim(),
                    jawaban = jawaban.trim(),
                    penjelasan = penjelasan.trim(),
                    sumberFile = "Input Manual"
                )
            )
            _storageRefreshTick.value++
        }
    }

    fun deleteEntry(id: Long) {
        viewModelScope.launch {
            repository.deleteEntry(id)
            _storageRefreshTick.value++
        }
    }

    fun loadSampleRetailPack() {
        viewModelScope.launch {
            _importExportState.value = ImportExportUiState.Importing(0)
            try {
                val count = repository.loadSampleRetailPack()
                _storageRefreshTick.value++
                _importExportState.value = ImportExportUiState.Completed(
                    "Berhasil memuat $count soal contoh operasional ritel ke Bank Kisi-Kisi Lokal."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load sample pack", e)
                _importExportState.value = ImportExportUiState.Error(
                    e.localizedMessage ?: "Gagal memuat paket contoh."
                )
            }
        }
    }

    fun importFileFromUri(uri: Uri) {
        viewModelScope.launch {
            _importExportState.value = ImportExportUiState.Importing(0)
            try {
                val result = repository.importFromUri(uri) { rows ->
                    _importExportState.value = ImportExportUiState.Importing(rows)
                }
                _storageRefreshTick.value++
                val skippedNote = if (result.skippedCount > 0) {
                    " (${result.skippedCount} baris kosong dilewati)"
                } else {
                    ""
                }
                _importExportState.value = ImportExportUiState.Completed(
                    "Impor ${result.format} selesai: ${result.importedCount} baris dari ${result.fileName}$skippedNote."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "File import failed", e)
                _importExportState.value = ImportExportUiState.Error(
                    e.localizedMessage ?: "Gagal mengimpor file kisi-kisi."
                )
            }
        }
    }

    fun exportJsonToUri(uri: Uri) {
        viewModelScope.launch {
            _importExportState.value = ImportExportUiState.Exporting
            try {
                val count = repository.exportJsonToUri(uri)
                _importExportState.value = ImportExportUiState.Completed(
                    "Pencadangan JSON berhasil: $count entri kisi-kisi disimpan."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "JSON export failed", e)
                _importExportState.value = ImportExportUiState.Error(
                    e.localizedMessage ?: "Gagal mengekspor pencadangan JSON."
                )
            }
        }
    }

    fun exportXlsxToUri(uri: Uri) {
        viewModelScope.launch {
            _importExportState.value = ImportExportUiState.Exporting
            try {
                val count = repository.exportXlsxToUri(uri)
                val label = if (count == 0) {
                    "Template .xlsx kosong dengan contoh kolom berhasil dibuat."
                } else {
                    "Ekspor Excel (.xlsx) berhasil: $count entri kisi-kisi disimpan."
                }
                _importExportState.value = ImportExportUiState.Completed(label)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "XLSX export failed", e)
                _importExportState.value = ImportExportUiState.Error(
                    e.localizedMessage ?: "Gagal mengekspor file .xlsx."
                )
            }
        }
    }

    fun clearKnowledgeBase() {
        viewModelScope.launch {
            repository.clearKnowledgeBase()
            _storageRefreshTick.value++
            _importExportState.value = ImportExportUiState.Completed(
                "Seluruh isi Bank Kisi-Kisi Lokal telah dikosongkan."
            )
        }
    }

    fun clearScreenshotCache() {
        viewModelScope.launch {
            val count = repository.clearScreenshotCache()
            _storageRefreshTick.value++
            _importExportState.value = ImportExportUiState.Completed(
                "Membersihkan $count berkas cache tangkapan layar."
            )
        }
    }

    fun deleteHistoryItem(item: ChatHistoryItem) {
        viewModelScope.launch {
            repository.deleteHistoryItem(item)
            _storageRefreshTick.value++
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearChatHistory()
            _storageRefreshTick.value++
        }
    }

    fun dismissImportExportState() {
        _importExportState.value = ImportExportUiState.Idle
    }
}
