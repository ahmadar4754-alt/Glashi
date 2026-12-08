package com.example.data.parser

import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import com.example.data.local.KisiEntry
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.OutputStreamWriter

object JsonBackupCodec {

    private const val BATCH_SIZE = 500

    suspend fun importStream(
        inputStream: InputStream,
        sourceFileName: String,
        onProgress: (Int) -> Unit = {},
        onBatch: suspend (List<KisiEntry>) -> Unit
    ): Int {
        var totalImported = 0
        val batch = ArrayList<KisiEntry>(BATCH_SIZE)

        JsonReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
            reader.isLenient = true
            when (reader.peek()) {
                JsonToken.BEGIN_ARRAY -> {
                    totalImported += readEntriesArray(reader, sourceFileName, batch, onProgress, onBatch)
                }
                JsonToken.BEGIN_OBJECT -> {
                    reader.beginObject()
                    while (reader.hasNext()) {
                        val name = reader.nextName()
                        if ((name == "entries" || name == "data" || name == "kisi" || name == "items") &&
                            reader.peek() == JsonToken.BEGIN_ARRAY
                        ) {
                            totalImported += readEntriesArray(reader, sourceFileName, batch, onProgress, onBatch)
                        } else {
                            reader.skipValue()
                        }
                    }
                    reader.endObject()
                }
                else -> throw IllegalArgumentException("Format JSON tidak dikenali.")
            }
        }

        if (batch.isNotEmpty()) {
            onBatch(batch.toList())
            batch.clear()
            onProgress(totalImported)
        }
        return totalImported
    }

    private suspend fun readEntriesArray(
        reader: JsonReader,
        sourceFileName: String,
        batch: ArrayList<KisiEntry>,
        onProgress: (Int) -> Unit,
        onBatch: suspend (List<KisiEntry>) -> Unit
    ): Int {
        var count = 0
        reader.beginArray()
        while (reader.hasNext()) {
            if (reader.peek() == JsonToken.BEGIN_OBJECT) {
                val entry = readSingleEntry(reader, sourceFileName, count + 1)
                if (entry != null) {
                    batch.add(entry)
                    count++
                    if (batch.size >= BATCH_SIZE) {
                        onBatch(batch.toList())
                        batch.clear()
                        onProgress(count)
                    }
                }
            } else {
                reader.skipValue()
            }
        }
        reader.endArray()
        return count
    }

    private fun readSingleEntry(
        reader: JsonReader,
        sourceFileName: String,
        rowNumber: Int
    ): KisiEntry? {
        var kodeModul = ""
        var modulName = ""
        var kategori = ""
        var pertanyaan = ""
        var jawaban = ""
        var penjelasan = ""

        reader.beginObject()
        while (reader.hasNext()) {
            val key = reader.nextName().lowercase()
            if (reader.peek() == JsonToken.NULL) {
                reader.nextNull()
                continue
            }
            val value = when (reader.peek()) {
                JsonToken.STRING -> reader.nextString()
                JsonToken.NUMBER -> reader.nextString()
                JsonToken.BOOLEAN -> reader.nextBoolean().toString()
                else -> {
                    reader.skipValue()
                    ""
                }
            }.trim()

            when (key) {
                "kodemodul", "kode_modul", "kode", "code" -> kodeModul = value
                "modulname", "modul_name", "modul", "module", "materi" -> modulName = value
                "kategori", "category", "divisi" -> kategori = value
                "pertanyaan", "soal", "question", "kisi" -> pertanyaan = value
                "jawaban", "kunci", "answer" -> jawaban = value
                "penjelasan", "pembahasan", "explanation", "referensi" -> penjelasan = value
            }
        }
        reader.endObject()

        if (pertanyaan.isBlank() || jawaban.isBlank()) return null

        return KisiEntry(
            kodeModul = kodeModul.ifBlank { "JSON-${rowNumber.toString().padStart(4, '0')}" },
            modulName = modulName.ifBlank { "Pencadangan JSON" },
            kategori = kategori.ifBlank { "Umum" },
            pertanyaan = pertanyaan,
            jawaban = jawaban,
            penjelasan = penjelasan,
            sumberFile = sourceFileName
        )
    }

    suspend fun exportStream(
        outputStream: OutputStream,
        fetchPage: suspend (limit: Int, offset: Int) -> List<KisiEntry>
    ): Int {
        var exported = 0
        JsonWriter(OutputStreamWriter(outputStream, Charsets.UTF_8)).use { writer ->
            writer.setIndent("  ")
            writer.beginObject()
            writer.name("app").value("KisiAI")
            writer.name("version").value("2.0")
            writer.name("exportedAt").value(System.currentTimeMillis())
            writer.name("entries")
            writer.beginArray()

            var offset = 0
            val pageSize = 500
            while (true) {
                val page = fetchPage(pageSize, offset)
                if (page.isEmpty()) break
                for (item in page) {
                    writer.beginObject()
                    writer.name("kodeModul").value(item.kodeModul)
                    writer.name("modulName").value(item.modulName)
                    writer.name("kategori").value(item.kategori)
                    writer.name("pertanyaan").value(item.pertanyaan)
                    writer.name("jawaban").value(item.jawaban)
                    writer.name("penjelasan").value(item.penjelasan)
                    writer.name("sumberFile").value(item.sumberFile)
                    writer.endObject()
                    exported++
                }
                offset += page.size
                if (page.size < pageSize) break
            }

            writer.endArray()
            writer.endObject()
            writer.flush()
        }
        return exported
    }
}
