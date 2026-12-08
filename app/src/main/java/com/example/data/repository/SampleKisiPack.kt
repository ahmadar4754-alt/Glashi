package com.example.data.repository

import com.example.data.local.KisiEntry

object SampleKisiPack {
    fun retailTrainingEntries(): List<KisiEntry> = listOf(
        KisiEntry(
            kodeModul = "SOP-POS-01",
            modulName = "Prosedur Pembukaan & Penutupan Kasir",
            kategori = "Kasir & POS",
            pertanyaan = "Berapa jumlah modal awal standar (petty cash) laci kasir saat shift pagi dibuka?",
            jawaban = "Modal awal standar laci kasir adalah Rp500.000 dengan rincian pecahan kecil untuk kembalian.",
            penjelasan = "Kasir wajib menghitung fisik modal bersama supervisor shift sebelum login aplikasi POS.",
            sumberFile = "Paket Contoh Ritel"
        ),
        KisiEntry(
            kodeModul = "SOP-POS-04",
            modulName = "Penanganan Retur & Penukaran Barang",
            kategori = "Kasir & POS",
            pertanyaan = "Apa syarat utama pelanggan dapat melakukan retur atau penukaran produk di toko?",
            jawaban = "Pelanggan wajib membawa struk belanja asli maksimal 7 hari sejak tanggal transaksi dengan kemasan serta segel produk masih utuh.",
            penjelasan = "Produk kategori makanan segar, voucher digital, dan barang diskon cuci gudang tidak dapat diretur.",
            sumberFile = "Paket Contoh Ritel"
        ),
        KisiEntry(
            kodeModul = "SOP-POS-07",
            modulName = "Pembayaran QRIS & Kartu Debit",
            kategori = "Kasir & POS",
            pertanyaan = "Apa langkah kasir jika status pembayaran QRIS pelanggan terpotong namun struk POS belum tercetak?",
            jawaban = "Periksa mutasi masuk pada dashboard merchant QRIS terlebih dahulu, catat ID referensi transaksi, dan jangan membebankan pembayaran ganda kepada pelanggan.",
            penjelasan = "Jika transaksi tercatat sukses di portal merchant, lakukan cetak ulang bukti transaksi atau konfirmasi ke kepala toko.",
            sumberFile = "Paket Contoh Ritel"
        ),
        KisiEntry(
            kodeModul = "INV-FIFO-01",
            modulName = "Manajemen Stok FIFO & FEFO",
            kategori = "Gudang & Stok",
            pertanyaan = "Apa perbedaan utama metode FIFO dan FEFO dalam penataan produk di rak toko?",
            jawaban = "FIFO (First In First Out) mengeluarkan barang yang lebih dulu masuk gudang, sedangkan FEFO (First Expired First Out) mendahulukan barang dengan tanggal kedaluwarsa terdekat.",
            penjelasan = "Produk pangan, minuman, dan farmasi ritel wajib memprioritaskan metode FEFO saat display.",
            sumberFile = "Paket Contoh Ritel"
        ),
        KisiEntry(
            kodeModul = "INV-SO-03",
            modulName = "Audit & Stock Opname Harian",
            kategori = "Gudang & Stok",
            pertanyaan = "Berapa batas toleransi selisih stok (shrinkage) yang wajib dilaporkan investigasi ke area manager?",
            jawaban = "Selisih stok melebihi 0,5% dari total nilai penjualan bulanan atau selisih item bernilai tinggi wajib dibuatkan Berita Acara Investigasi.",
            penjelasan = "Stock opname parsial dilakukan setiap hari pada kategori barang fast-moving dan rawan hilang.",
            sumberFile = "Paket Contoh Ritel"
        ),
        KisiEntry(
            kodeModul = "SVC-3S-01",
            modulName = "Standar Layanan Pelanggan 3S",
            kategori = "Layanan Pelanggan",
            pertanyaan = "Bagaimana standar sapaan 3S kepada pelanggan saat memasuki area toko?",
            jawaban = "Senyum, Salam, dan Sapa dengan kontak mata ramah dalam waktu maksimal 5 detik sejak pelanggan melewati pintu masuk.",
            penjelasan = "Gunakan ucapan standar pagi/siang/sore dan tawarkan bantuan tanpa membuntuti pelanggan secara berlebihan.",
            sumberFile = "Paket Contoh Ritel"
        ),
        KisiEntry(
            kodeModul = "SVC-CMP-02",
            modulName = "Eskalasi Komplain Pelanggan",
            kategori = "Layanan Pelanggan",
            pertanyaan = "Apa prinsip LAST dalam menangani keluhan pelanggan di toko?",
            jawaban = "Listen (Dengarkan penuh empati), Apologize (Minta maaf dengan tulus), Solve (Berikan solusi sesuai SOP), dan Thank (Ucapkan terima kasih atas masukannya).",
            penjelasan = "Jika solusi memerlukan otorisasi pengembalian dana tunai di atas Rp250.000, segera panggil supervisor jaga.",
            sumberFile = "Paket Contoh Ritel"
        ),
        KisiEntry(
            kodeModul = "K3-HSE-01",
            modulName = "Keselamatan Kerja & Penanganan APAR",
            kategori = "Kepatuhan & K3",
            pertanyaan = "Bagaimana urutan langkah penggunaan APAR dengan metode PASS saat terjadi api kecil?",
            jawaban = "Pull (Tarik pin pengaman), Aim (Arahkan nozzle ke pangkal api), Squeeze (Tekan tuas), dan Sweep (Sapukan ke kanan dan kiri secara merata).",
            penjelasan = "Pastikan posisi berdiri membelakangi arah angin dan jaga jarak aman 2–3 meter dari titik api.",
            sumberFile = "Paket Contoh Ritel"
        ),
        KisiEntry(
            kodeModul = "K3-HSE-03",
            modulName = "Keamanan Area Gudang & Tangga",
            kategori = "Kepatuhan & K3",
            pertanyaan = "Berapa tinggi maksimal tumpukan karton barang di gudang agar tetap aman dan tidak menghalangi sprinkler?",
            jawaban = "Tinggi tumpukan maksimal adalah 2 meter dengan jarak bebas minimal 50 cm dari plafon atau kepala sprinkler pemadam.",
            penjelasan = "Jalur evakuasi darurat dan akses menuju panel listrik wajib selalu bersih tanpa penghalang.",
            sumberFile = "Paket Contoh Ritel"
        ),
        KisiEntry(
            kodeModul = "MKT-PRM-02",
            modulName = "Label Harga & Promo Berjalan",
            kategori = "Merchandising",
            pertanyaan = "Apa yang berlaku jika terdapat perbedaan harga antara label rak (price tag) dan sistem kasir POS?",
            jawaban = "Pelanggan berhak mendapatkan harga terendah yang tertera pada label rak selama periode promo belum berakhir, lalu staf wajib segera memperbarui label rak.",
            penjelasan = "Pengecekan sinkronisasi price tag dilakukan setiap pergantian periode katalog mingguan.",
            sumberFile = "Paket Contoh Ritel"
        ),
        KisiEntry(
            kodeModul = "HR-DIS-01",
            modulName = "Kedisiplinan & Ketidakhadiran Shift",
            kategori = "SDM & Operasional",
            pertanyaan = "Kapan maksimal karyawan wajib memberi tahu supervisor apabila berhalangan hadir karena sakit?",
            jawaban = "Minimal 2 jam sebelum jadwal shift dimulai dengan melampirkan bukti surat keterangan dokter pada hari yang sama atau maksimal hari kerja berikutnya.",
            penjelasan = "Pemberitahuan mendadak tanpa konfirmasi tertulis dicatat sebagai pelanggaran prosedur penjadwalan.",
            sumberFile = "Paket Contoh Ritel"
        ),
        KisiEntry(
            kodeModul = "SEC-FRD-05",
            modulName = "Pencegahan Kebocoran Data & Phishing",
            kategori = "Kepatuhan & K3",
            pertanyaan = "Apa tindakan yang harus dilakukan staf jika menerima pesan WhatsApp mengatasnamakan manajemen yang meminta kode OTP POS?",
            jawaban = "Tolak permintaan tersebut, jangan pernah membagikan OTP atau kata sandi kepada siapa pun, lalu laporkan nomor pengirim ke tim IT Security internal.",
            penjelasan = "Manajemen resmi maupun tim IT tidak pernah meminta kredensial login atau kode OTP karyawan.",
            sumberFile = "Paket Contoh Ritel"
        )
    )
}
