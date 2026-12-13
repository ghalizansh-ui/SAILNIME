# SAILNIME — Android starter

Tahap 1: fondasi aplikasi Android Java dan navigasi awal.

## Isi saat ini
- Package: `com.sailnime.app`
- Java, Android Gradle Plugin 8.7.3, compileSdk 35
- Halaman Home dengan tema gelap biru-kehijauan
- Navigasi Home, Jadwal, Riwayat, Cari, Profil
- Placeholder untuk fitur yang akan diimplementasikan berikutnya

## Build
Buka folder proyek di Android Studio, pastikan JDK 17 dan Android SDK 35 tersedia, lalu jalankan:

```bash
gradle assembleDebug
```

APK debug akan berada di `app/build/outputs/apk/debug/app-debug.apk`.

## Catatan
Ini adalah fondasi awal, bukan aplikasi streaming yang sudah selesai. Katalog, autentikasi, database, dan pemutar video belum dihubungkan. Streaming hanya akan memakai sumber konten yang berlisensi.
