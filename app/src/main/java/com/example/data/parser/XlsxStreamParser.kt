package com.example.data.parser

import com.example.data.local.KisiEntry
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.InputStream
import java.util.Locale
import java.util.zip.ZipFile

data class XlsxParseSummary(
    val totalRowsImported: Int,
    val sheetsProcessed: Int,
    val skippedRows: Int
)

private data class ColumnMapping(
    val questionIdx: Int = 0,
    val answerIdx: Int = 1,
    val moduleIdx: Int = -1,
    val codeIdx: Int = -1,
    val categoryIdx: Int = -1,
    val explanationIdx: Int = -1,
    val hasHeader: Boolean = false
)

object XlsxStreamParser {

    private const val BATCH_SIZE = 500

    suspend fun parseToBatches(
        inputStream: InputStream,
        sourceFileName: String,
        cacheDir: File,
        onProgress: (processedRows: Int) -> Unit = {},
        onBatch: suspend (List<KisiEntry>) -> Unit
    ): XlsxParseSummary {
        val tempFile = File.createTempFile("kisiai_import_", ".xlsx", cacheDir)
        try {
            tempFile.outputStream().use { out ->
                inputStream.copyTo(out, bufferSize = 64 * 1024)
            }

            ZipFile(tempFile).use { zip ->
                val sharedStrings = readSharedStrings(zip)
                val sheetEntries = zip.entries().asSequence()
                    .filter { entry ->
                        !entry.isDirectory &&
                            entry.name.startsWith("xl/worksheets/sheet") &&
                            entry.name.endsWith(".xml")
                    }
                    .sortedBy { it.name }
                    .toList()

                if (sheetEntries.isEmpty()) {
                    throw IllegalArgumentException("File .xlsx tidak memiliki lembar kerja (worksheet) yang valid.")
                }

                var totalImported = 0
                var totalSkipped = 0
                var sheetsDone = 0

                for (sheetEntry in sheetEntries) {
                    val defaultModule = sheetEntry.name
                        .substringAfterLast('/')
                        .substringBeforeLast('.')
                        .replaceFirstChar { it.uppercase(Locale.getDefault()) }

                    zip.getInputStream(sheetEntry).use { sheetStream ->
                        val (imported, skipped) = parseWorksheet(
                            sheetStream = sheetStream,
                            sharedStrings = sharedStrings,
                            sourceFileName = sourceFileName,
                            fallbackModule = defaultModule,
                            onRowCount = { count -> onProgress(totalImported + count) },
                            onBatch = onBatch
                        )
                        totalImported += imported
                        totalSkipped += skipped
                    }
                    sheetsDone++
                }

                return XlsxParseSummary(
                    totalRowsImported = totalImported,
                    sheetsProcessed = sheetsDone,
                    skippedRows = totalSkipped
                )
            }
        } finally {
            tempFile.delete()
        }
    }

    private fun readSharedStrings(zip: ZipFile): List<String> {
        val entry = zip.getEntry("xl/sharedStrings.xml") ?: return emptyList()
        val strings = ArrayList<String>(1024)
        zip.getInputStream(entry).use { stream ->
            val factory = XmlPullParserFactory.newInstance()
            factory.isNamespaceAware = false
            val parser = factory.newPullParser()
            parser.setInput(stream, "UTF-8")

            var inSi = false
            var inT = false
            val currentString = StringBuilder()

            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        when (localTag(parser.name)) {
                            "si" -> {
                                inSi = true
                                currentString.setLength(0)
                            }
                            "t" -> if (inSi) inT = true
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (inSi && inT) {
                            currentString.append(parser.text.orEmpty())
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        when (localTag(parser.name)) {
                            "t" -> inT = false
                            "si" -> {
                                strings.add(currentString.toString())
                                inSi = false
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        }
        return strings
    }

    private suspend fun parseWorksheet(
        sheetStream: InputStream,
        sharedStrings: List<String>,
        sourceFileName: String,
        fallbackModule: String,
        onRowCount: (Int) -> Unit,
        onBatch: suspend (List<KisiEntry>) -> Unit
    ): Pair<Int, Int> {
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = false
        val parser = factory.newPullParser()
        parser.setInput(sheetStream, "UTF-8")

        val batch = ArrayList<KisiEntry>(BATCH_SIZE)
        var mapping: ColumnMapping? = null
        var imported = 0
        var skipped = 0

        var inRow = false
        var currentRowCells = ArrayList<String>()
        var cellType = ""
        var cellColIndex = 0
        var inCellValue = false
        var inInlineStr = false
        var inInlineText = false
        val cellBuffer = StringBuilder()

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (localTag(parser.name)) {
                        "row" -> {
                            inRow = true
                            currentRowCells = ArrayList(8)
                        }
                        "c" -> if (inRow) {
                            cellType = parser.getAttributeValue(null, "t").orEmpty()
                            val ref = parser.getAttributeValue(null, "r").orEmpty()
                            cellColIndex = parseColumnIndex(ref, currentRowCells.size)
                            cellBuffer.setLength(0)
                        }
                        "v" -> if (inRow) inCellValue = true
                        "is" -> if (inRow) inInlineStr = true
                        "t" -> if (inRow && inInlineStr) inInlineText = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inRow && (inCellValue || (inInlineStr && inInlineText))) {
                        cellBuffer.append(parser.text.orEmpty())
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (localTag(parser.name)) {
                        "v" -> inCellValue = false
                        "t" -> inInlineText = false
                        "is" -> inInlineStr = false
                        "c" -> if (inRow) {
                            val raw = cellBuffer.toString().trim()
                            val resolved = when (cellType) {
                                "s" -> {
                                    val idx = raw.toIntOrNull()
                                    if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else ""
                                }
                                else -> raw
                            }
                            while (currentRowCells.size <= cellColIndex) {
                                currentRowCells.add("")
                            }
                            currentRowCells[cellColIndex] = resolved.trim()
                        }
                        "row" -> if (inRow) {
                            inRow = false
                            if (currentRowCells.any { it.isNotBlank() }) {
                                if (mapping == null) {
                                    mapping = detectColumns(currentRowCells)
                                    if (!mapping.hasHeader) {
                                        val entry = mapRowToEntry(
                                            cells = currentRowCells,
                                            mapping = mapping,
                                            sourceFileName = sourceFileName,
                                            fallbackModule = fallbackModule,
                                            rowNumber = imported + skipped + 1
                                        )
                                        if (entry != null) {
                                            batch.add(entry)
                                            imported++
                                        } else {
                                            skipped++
                                        }
                                    }
                                } else {
                                    val entry = mapRowToEntry(
                                        cells = currentRowCells,
                                        mapping = mapping,
                                        sourceFileName = sourceFileName,
                                        fallbackModule = fallbackModule,
                                        rowNumber = imported + skipped + 1
                                    )
                                    if (entry != null) {
                                        batch.add(entry)
                                        imported++
                                        if (batch.size >= BATCH_SIZE) {
                                            onBatch(batch.toList())
                                            batch.clear()
                                            onRowCount(imported)
                                        }
                                    } else {
                                        skipped++
                                    }
                                }
                            }
                        }
                    }
                }
            }
            eventType = parser.next()
        }

        if (batch.isNotEmpty()) {
            onBatch(batch.toList())
            batch.clear()
            onRowCount(imported)
        }

        return imported to skipped
    }

    private fun detectColumns(firstRow: List<String>): ColumnMapping {
        val lower = firstRow.map { it.trim().lowercase(Locale.getDefault()) }

        fun findCol(vararg keywords: String): Int {
            return lower.indexOfFirst { cell ->
                keywords.any { kw -> cell == kw || cell.contains(kw) }
            }
        }

        val qIdx = findCol("pertanyaan", "soal", "kisi", "indikator", "question", "tanya")
        val aIdx = findCol("jawaban", "kunci", "answer", "jawab", "solusi")
        val mIdx = findCol("modul", "module", "materi", "bab", "topik", "judul")
        val cIdx = findCol("kode", "code", "id_modul", "kode_modul")
        val catIdx = findCol("kategori", "category", "divisi", "bagian", "departemen")
        val expIdx = findCol("penjelasan", "pembahasan", "keterangan", "catatan", "referensi", "explanation", "note")

        val looksLikeHeader = qIdx >= 0 || aIdx >= 0 || mIdx >= 0
        return if (looksLikeHeader) {
            ColumnMapping(
                questionIdx = if (qIdx >= 0) qIdx else 0,
                answerIdx = if (aIdx >= 0) aIdx else 1,
                moduleIdx = mIdx,
                codeIdx = cIdx,
                categoryIdx = catIdx,
                explanationIdx = expIdx,
                hasHeader = true
            )
        } else {
            ColumnMapping(
                questionIdx = 0,
                answerIdx = 1,
                moduleIdx = if (firstRow.size > 2) 2 else -1,
                codeIdx = if (firstRow.size > 3) 3 else -1,
                categoryIdx = if (firstRow.size > 4) 4 else -1,
                explanationIdx = if (firstRow.size > 5) 5 else -1,
                hasHeader = false
            )
        }
    }

    private fun mapRowToEntry(
        cells: List<String>,
        mapping: ColumnMapping,
        sourceFileName: String,
        fallbackModule: String,
        rowNumber: Int
    ): KisiEntry? {
        fun get(idx: Int): String = if (idx in cells.indices) cells[idx].trim() else ""

        val question = get(mapping.questionIdx)
        val answer = get(mapping.answerIdx)
        if (question.isBlank() || answer.isBlank()) return null

        val moduleName = get(mapping.moduleIdx).ifBlank { fallbackModule }
        val moduleCode = get(mapping.codeIdx).ifBlank {
            "XLSX-${rowNumber.toString().padStart(4, '0')}"
        }
        val category = get(mapping.categoryIdx).ifBlank { "Umum" }
        val explanation = get(mapping.explanationIdx)

        return KisiEntry(
            kodeModul = moduleCode,
            modulName = moduleName,
            kategori = category,
            pertanyaan = question,
            jawaban = answer,
            penjelasan = explanation,
            sumberFile = sourceFileName
        )
    }

    private fun parseColumnIndex(cellRef: String, fallbackIndex: Int): Int {
        if (cellRef.isBlank()) return fallbackIndex
        var col = 0
        var hasLetters = false
        for (ch in cellRef) {
            if (ch in 'A'..'Z') {
                hasLetters = true
                col = col * 26 + (ch - 'A' + 1)
            } else if (ch in 'a'..'z') {
                hasLetters = true
                col = col * 26 + (ch - 'a' + 1)
            } else {
                break
            }
        }
        return if (hasLetters && col > 0) col - 1 else fallbackIndex
    }

    private fun localTag(rawName: String?): String {
        val name = rawName.orEmpty()
        val colon = name.indexOf(':')
        return if (colon >= 0) name.substring(colon + 1) else name
    }
}
