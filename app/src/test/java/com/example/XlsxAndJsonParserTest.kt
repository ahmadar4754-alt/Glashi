package com.example

import com.example.data.local.KisiEntry
import com.example.data.parser.JsonBackupCodec
import com.example.data.parser.XlsxStreamParser
import com.example.data.parser.XlsxTemplateWriter
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class XlsxAndJsonParserTest {

    @Test
    fun xlsxWriteAndStreamParseRoundTrip() = runTest {
        val sampleEntries = listOf(
            KisiEntry(
                kodeModul = "SOP-01",
                modulName = "Kasir",
                kategori = "Ritel",
                pertanyaan = "Berapa hari batas retur?",
                jawaban = "Maksimal 7 hari dengan struk asli",
                penjelasan = "Sesuai SOP Kasir Bab 4"
            ),
            KisiEntry(
                kodeModul = "INV-02",
                modulName = "Stok",
                kategori = "Gudang",
                pertanyaan = "Apa arti metode FEFO?",
                jawaban = "First Expired First Out",
                penjelasan = "Prioritaskan produk kedaluwarsa terdekat"
            )
        )

        val bytesOut = ByteArrayOutputStream()
        XlsxTemplateWriter.writeEntriesToXlsx(bytesOut, sampleEntries)
        val xlsxBytes = bytesOut.toByteArray()
        assertTrue(xlsxBytes.isNotEmpty())

        val tempDir = Files.createTempDirectory("kisiai_test").toFile()
        try {
            val parsed = mutableListOf<KisiEntry>()
            val summary = XlsxStreamParser.parseToBatches(
                inputStream = ByteArrayInputStream(xlsxBytes),
                sourceFileName = "test.xlsx",
                cacheDir = tempDir
            ) { batch ->
                parsed.addAll(batch)
            }

            assertEquals(2, summary.totalRowsImported)
            assertEquals(2, parsed.size)
            assertEquals("SOP-01", parsed[0].kodeModul)
            assertEquals("Berapa hari batas retur?", parsed[0].pertanyaan)
            assertEquals("First Expired First Out", parsed[1].jawaban)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun jsonExportAndImportRoundTrip() = runTest {
        val sampleEntries = listOf(
            KisiEntry(
                kodeModul = "K3-01",
                modulName = "APAR",
                kategori = "Keselamatan",
                pertanyaan = "Apa kepanjangan PASS?",
                jawaban = "Pull, Aim, Squeeze, Sweep",
                penjelasan = "Prosedur standar pemadaman awal"
            )
        )

        val bytesOut = ByteArrayOutputStream()
        val exported = JsonBackupCodec.exportStream(bytesOut) { _, offset ->
            if (offset == 0) sampleEntries else emptyList()
        }
        assertEquals(1, exported)

        val parsed = mutableListOf<KisiEntry>()
        val imported = JsonBackupCodec.importStream(
            inputStream = ByteArrayInputStream(bytesOut.toByteArray()),
            sourceFileName = "backup.json"
        ) { batch ->
            parsed.addAll(batch)
        }

        assertEquals(1, imported)
        assertEquals("K3-01", parsed[0].kodeModul)
        assertEquals("Pull, Aim, Squeeze, Sweep", parsed[0].jawaban)
    }
}
