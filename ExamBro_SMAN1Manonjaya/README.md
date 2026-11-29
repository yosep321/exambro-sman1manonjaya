# ExamBro SMAN 1 Manonjaya

Aplikasi Android Exam Browser khusus untuk Moodle `https://e-learning.sman1manonjaya.sch.id/`.

## Fitur Utama
- **Splash Screen & Ikon Aplikasi** khusus ExamBro SMAN 1 Manonjaya.
- **URL Lock:** Hanya mengizinkan domain `e-learning.sman1manonjaya.sch.id`.
- **Deteksi Keluar & Alarm Curang:** Membunyikan alarm + getar jika siswa keluar aplikasi.
- **Indikator Baterai Real-time** di bilah atas.
- **Scan QR Code Terfilter** untuk membuka tautan kuis Moodle secara cepat.
- **PIN Pengawas Default:** `SMAN1MNJ` (bisa diubah di `MainActivity.kt`).

## Cara Build APK Otomatis via GitHub Actions
1. Buat repository baru di GitHub (boleh Private).
2. Ekstrak file ZIP ini, lalu upload seluruh isi foldernya ke repository tersebut.
3. Buka tab **Actions** di GitHub → tunggu proses **Build ExamBro APK** selesai (±2 menit).
4. Klik workflow yang selesai → unduh **ExamBro-SMAN1Manonjaya-APK** di bagian **Artifacts**.
