package com.example.data.parser

import com.example.data.local.KisiEntry
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object XlsxTemplateWriter {

    fun writeEntriesToXlsx(outputStream: OutputStream, entries: List<KisiEntry>) {
        val rows = if (entries.isNotEmpty()) {
            entries
        } else {
            listOf(
                KisiEntry(
                    kodeModul = "SOP-KASIR-01",
                    modulName = "Standar Retur Barang Pelanggan",
                    kategori = "Ritel & Kasir",
                    pertanyaan = "Berapa batas maksimal hari pengajuan retur barang dengan struk asli?",
                    jawaban = "Maksimal 7 hari kalender sejak tanggal pembelian dengan kondisi segel utuh.",
                    penjelasan = "Mengacu pada Modul SOP Kasir Bab 4 tentang Layanan Purnajual.",
                    sumberFile = "Template KisiAI"
                ),
                KisiEntry(
                    kodeModul = "PROD-GUDANG-02",
                    modulName = "Manajemen Stok FIFO",
                    kategori = "Operasional Gudang",
                    pertanyaan = "Apa kepanjangan dan tujuan utama metode penyimpanan FIFO di rak toko?",
                    jawaban = "First In First Out — barang yang lebih dulu masuk wajib dijual/dikeluarkan lebih dulu untuk mencegah kedaluwarsa.",
                    penjelasan = "Wajib diterapkan pada seluruh produk konsumsi dan perawatan harian.",
                    sumberFile = "Template KisiAI"
                )
            )
        }

        ZipOutputStream(outputStream).use { zip ->
            writeZipEntry(
                zip,
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""
            )

            writeZipEntry(
                zip,
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )

            writeZipEntry(
                zip,
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="BankKisiKisi" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""
            )

            writeZipEntry(
                zip,
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
</Relationships>"""
            )

            zip.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
            val writer = zip.bufferedWriter(Charsets.UTF_8)
            writer.write("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            writer.write("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")

            writeRow(
                writer,
                1,
                listOf("Pertanyaan", "Jawaban", "Modul", "Kode Modul", "Kategori", "Penjelasan")
            )

            rows.forEachIndexed { index, item ->
                writeRow(
                    writer,
                    index + 2,
                    listOf(
                        item.pertanyaan,
                        item.jawaban,
                        item.modulName,
                        item.kodeModul,
                        item.kategori,
                        item.penjelasan
                    )
                )
            }

            writer.write("</sheetData></worksheet>")
            writer.flush()
            zip.closeEntry()
        }
    }

    private fun writeZipEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun writeRow(writer: java.io.BufferedWriter, rowNumber: Int, cells: List<String>) {
        writer.write("""<row r="$rowNumber">""")
        cells.forEachIndexed { colIdx, value ->
            val colLetter = ('A' + colIdx)
            writer.write("""<c r="$colLetter$rowNumber" t="inlineStr"><is><t>${escapeXml(value)}</t></is></c>""")
        }
        writer.write("</row>")
    }

    private fun escapeXml(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> if (ch.code >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') {
                    sb.append(ch)
                }
            }
        }
        return sb.toString()
    }
}
