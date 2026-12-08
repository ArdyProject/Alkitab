# Alkitab Offline (TB · TL · Batak Toba)

**Package:** `com.alkitab.ardy`  
**Version:** `vkristen.1`  
**Stack:** Kotlin · Jetpack Compose · Room SQLite · AlarmManager

## Fitur Lengkap
- **Full Offline 3 Terjemahan Utama:** Indonesia Terjemahan Baru (TB), Terjemahan Lama (TL), dan Bahasa Batak Toba (BTO) tersimpan di Room SQLite lokal.
- **Unduh Bahasa Lainnya dari Aplikasi:** Tambah bahasa Inggris (KJV), Jawa, Sunda, Batak Karo, atau impor file JSON Alkitab langsung di aplikasi.
- **Gestur 2 Jari (Pinch-to-Zoom):** Cubit layar pembaca dengan 2 jari untuk memperbesar atau memperkecil ukuran teks ayat (12sp–38sp) tanpa mengganggu gulir 1 jari.
- **Tema Kustom Penuh:** Ubah warna latar belakang, warna teks utama, dan warna teks/garis penanda secara bebas.
- **Garis Bawah & Catatan Ingatan:** Ketuk ayat untuk memberi garis bawah, catatan renungan pribadi, dan menyimpannya ke daftar ayat diingat.
- **History & Auto-Resume Aktivitas Terakhir:** Saat dibuka kembali setelah 0,2 detik splash screen, aplikasi langsung membuka layar, kitab, pasal, dan terjemahan terakhir yang dibaca.
- **Ikon Alkitab Bersalib + Tutorial Pertama Kali:** Dilengkapi ikon salib khusus serta panduan interaktif tiap bagian UI saat pertama kali dibuka.
- **Pengingat Baca Alkitab:** Atur jadwal pengingat harian lengkap dengan notifikasi dan auto-reschedule setelah HP restart.

## Cara Build APK di GitHub Actions
1. Ekstrak file `.zip` ini.
2. Push seluruh isi folder (termasuk `.github/workflows/android-build.yml`) ke repository GitHub Anda.
3. Buka tab **Actions** dan tunggu workflow **Build Alkitab APK** selesai (~2 menit).
4. Unduh file APK di bagian **Artifacts**.
