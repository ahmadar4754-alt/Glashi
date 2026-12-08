package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.KisiEntry
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "KisiAiEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class ScreenshotExtraction(
    val extractedQuestion: String,
    val searchKeywords: List<String>
)

data class GroundedAnswerResult(
    val ringkasanSoal: String,
    val jawabanUtama: String,
    val penjelasan: String,
    val statusBasis: String,
    val tingkatKeyakinan: String,
    val citedEntries: List<KisiEntry>,
    val retrievedCount: Int
)

class KisiAiEngine {

    private val extractionSchema = Schema.obj(
        properties = mapOf(
            "extractedQuestion" to Schema.string(
                description = "Teks lengkap soal dan pilihan jawaban yang terlihat pada gambar screenshot."
            ),
            "searchKeywords" to Schema.array(
                items = Schema.string(),
                description = "4 sampai 8 kata kunci penting untuk mencari referensi di bank kisi-kisi lokal."
            )
        )
    )

    private val answerSchema = Schema.obj(
        properties = mapOf(
            "ringkasanSoal" to Schema.string(
                description = "Ringkasan atau transkrip singkat soal yang sedang dijawab."
            ),
            "jawabanUtama" to Schema.string(
                description = "Jawaban langsung, akurat, dan ringkas. Sertakan huruf opsi jika soal pilihan ganda."
            ),
            "penjelasan" to Schema.string(
                description = "Pembahasan yang merujuk langsung pada aturan atau isi bank kisi-kisi."
            ),
            "statusBasis" to Schema.enumeration(
                values = listOf("TERVERIFIKASI_LOKAL", "SEBAGIAN_RELEVAN", "PENGETAHUAN_UMUM_AI"),
                description = "Gunakan TERVERIFIKASI_LOKAL jika jawaban ditemukan tepat di bank kisi-kisi, SEBAGIAN_RELEVAN jika terkait sebagian, atau PENGETAHUAN_UMUM_AI jika tidak ada di bank kisi-kisi."
            ),
            "tingkatKeyakinan" to Schema.enumeration(
                values = listOf("TINGGI", "SEDANG", "RENDAH"),
                description = "Tingkat keyakinan jawaban berdasarkan kecocokan soal dengan bank kisi-kisi."
            ),
            "sitasiKodeModul" to Schema.array(
                items = Schema.string(),
                description = "Daftar persis kodeModul dari referensi bank kisi-kisi yang digunakan. Kosongkan jika tidak ada yang cocok."
            )
        )
    )

    private val extractionSystemInstruction = content {
        text(
            "Anda adalah modul OCR & ekstraktor soal KisiAI. " +
                "Baca teks soal dan opsi pilihan ganda pada tangkapan layar secara akurat dalam Bahasa Indonesia."
        )
    }

    private val answerSystemInstruction = content {
        text(
            "Anda adalah KisiAI, asisten penjawab soal berbasis Bank Kisi-Kisi Lokal. " +
                "ATURAN WAJIB:\n" +
                "1. Utamakan jawaban berdasarkan referensi Bank Kisi-Kisi Lokal yang diberikan dalam prompt.\n" +
                "2. Jangan pernah mengarang kodeModul atau mengklaim sitasi modul jika kode tersebut tidak ada di daftar referensi.\n" +
                "3. Jika referensi yang diberikan menjawab soal secara langsung, pilih statusBasis = TERVERIFIKASI_LOKAL.\n" +
                "4. Jika referensi hanya membantu sebagian, pilih statusBasis = SEBAGIAN_RELEVAN.\n" +
                "5. Jika Bank Kisi-Kisi kosong atau tidak memuat topik soal tersebut, jawab sebaik mungkin dengan jujur dan pilih statusBasis = PENGETAHUAN_UMUM_AI serta jelaskan bahwa jawaban belum terverifikasi oleh kisi-kisi lokal.\n" +
                "6. Jawab dalam Bahasa Indonesia yang jelas, rapi, dan langsung pada intinya."
        )
    }

    private val extractionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = extractionSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = extractionSystemInstruction
        )
    }

    private fun createAnswerModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = answerSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = answerSystemInstruction
        )

    private val primaryAnswerModel by lazy {
        createAnswerModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackAnswerModel by lazy {
        createAnswerModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    suspend fun extractFromScreenshot(
        bitmap: Bitmap,
        userHint: String
    ): ScreenshotExtraction {
        val prompt = content {
            image(bitmap)
            text(
                buildString {
                    append("Ekstrak teks soal, konteks, dan pilihan jawaban (jika ada) dari tangkapan layar ini.")
                    if (userHint.isNotBlank()) {
                        append("\nCatatan tambahan pengguna: $userHint")
                    }
                }
            )
        }

        val jsonText = withTimeout(PRIMARY_TIMEOUT_MS) {
            val buffer = StringBuilder()
            extractionModel.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            return ScreenshotExtraction(extractedQuestion = userHint, searchKeywords = emptyList())
        }

        val json = JSONObject(jsonText)
        val extracted = json.optString("extractedQuestion", "").trim()
        val keywordsArr = json.optJSONArray("searchKeywords")
        val keywords = if (keywordsArr != null) {
            (0 until keywordsArr.length()).mapNotNull { idx ->
                keywordsArr.optString(idx).trim().takeIf { it.isNotBlank() }
            }
        } else {
            emptyList()
        }
        return ScreenshotExtraction(
            extractedQuestion = extracted.ifBlank { userHint },
            searchKeywords = keywords
        )
    }

    suspend fun generateGroundedAnswer(
        questionText: String,
        extractedQuestion: String,
        bitmap: Bitmap?,
        matchedReferences: List<KisiEntry>,
        totalBankCount: Int,
        onStreamingProgress: (String) -> Unit = {}
    ): GroundedAnswerResult {
        val referenceBlock = if (matchedReferences.isEmpty()) {
            "Tidak ada entri yang cocok di Bank Kisi-Kisi Lokal (Total tersimpan: $totalBankCount entri)."
        } else {
            buildString {
                append("Berikut ${matchedReferences.size} referensi paling relevan dari Bank Kisi-Kisi Lokal:\n")
                matchedReferences.forEachIndexed { idx, entry ->
                    append("\n[Referensi ${idx + 1}]\n")
                    append("kodeModul: ${entry.kodeModul}\n")
                    append("modulName: ${entry.modulName}\n")
                    append("kategori: ${entry.kategori}\n")
                    append("pertanyaanKisi: ${entry.pertanyaan}\n")
                    append("jawabanResmi: ${entry.jawaban}\n")
                    if (entry.penjelasan.isNotBlank()) {
                        append("penjelasanModul: ${entry.penjelasan}\n")
                    }
                }
            }
        }

        val prompt = content {
            if (bitmap != null) {
                image(bitmap)
            }
            text(
                buildString {
                    if (questionText.isNotBlank()) {
                        append("Pertanyaan Pengguna:\n$questionText\n\n")
                    }
                    if (extractedQuestion.isNotBlank() && extractedQuestion != questionText) {
                        append("Teks Soal Terbaca dari Screenshot:\n$extractedQuestion\n\n")
                    }
                    append(referenceBlock)
                    append("\n\nBerikan jawaban terbaik sesuai aturan KisiAI dalam format JSON yang ditentukan.")
                }
            )
        }

        val jsonText = runWithFallback(
            primary = primaryAnswerModel,
            fallback = fallbackAnswerModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamingProgress(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Model AI mengembalikan respons kosong.")
        }

        val json = JSONObject(jsonText)
        val ringkasan = json.optString("ringkasanSoal", questionText.ifBlank { extractedQuestion })
        val jawabanUtama = json.optString("jawabanUtama", "").trim()
        val penjelasan = json.optString("penjelasan", "").trim()
        val statusBasis = json.optString("statusBasis", "PENGETAHUAN_UMUM_AI").trim()
        val tingkatKeyakinan = json.optString("tingkatKeyakinan", "SEDANG").trim()

        val citedCodes = mutableSetOf<String>()
        val codesArray = json.optJSONArray("sitasiKodeModul")
        if (codesArray != null) {
            for (i in 0 until codesArray.length()) {
                val code = codesArray.optString(i).trim()
                if (code.isNotBlank()) citedCodes.add(code.lowercase())
            }
        }

        val citedEntries = matchedReferences.filter { entry ->
            entry.kodeModul.lowercase() in citedCodes
        }.ifEmpty {
            if (statusBasis != "PENGETAHUAN_UMUM_AI") matchedReferences.take(3) else emptyList()
        }

        return GroundedAnswerResult(
            ringkasanSoal = ringkasan,
            jawabanUtama = jawabanUtama.ifBlank { "Tidak dapat menyimpulkan jawaban." },
            penjelasan = penjelasan,
            statusBasis = statusBasis,
            tingkatKeyakinan = tingkatKeyakinan,
            citedEntries = citedEntries,
            retrievedCount = matchedReferences.size
        )
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }
}
