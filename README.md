# Kasir Universal

**Offline Android Point of Sale (POS)** berbasis Kotlin dan SQLite untuk mengelola produk, stok, transaksi, dan laporan penjualan.

## Fitur Utama

- Registrasi dan login akun lokal.
- Manajemen produk, kategori, satuan, dan stok.
- Transaksi penjualan, diskon, retur, dan riwayat.
- Hari operasional dan arsip laporan.
- Ekspor laporan PDF, DOCX, dan PNG.
- Backup dan restore database.
- Scan barcode dengan Google ML Kit Code Scanner.
- Cetak melalui printer thermal Bluetooth 58mm dan 80mm.
- Bahasa Indonesia dan Inggris.
- Tema terang dan Forest.

## Teknologi

| Komponen | Teknologi |
|---|---|
| Platform | Android |
| Bahasa | Kotlin |
| Database | SQLite |
| Application ID | com.alfian.kasir |
| Minimum Android | Android 6.0 (API 23) |
| Compile SDK | 34 |
| Target SDK | 34 |
| Android Gradle Plugin | 8.7.3 |
| Kotlin Plugin | 2.0.21 |
| Unit Test | JUnit 4 |

## Persyaratan Build

- JDK 17
- Android SDK Platform 34
- Koneksi internet saat Gradle perlu mengunduh dependency.

## Build Debug APK

Clone repository:

    git clone https://github.com/Aniichan/Kasir-Universal.git
    cd Kasir-Universal

Jalankan build:

    chmod +x gradlew
    ./gradlew clean :app:assembleDebug

APK tersedia di:

    app/build/outputs/apk/debug/app-debug.apk

## Menjalankan Unit Test

    ./gradlew :app:testDebugUnitTest

## Keamanan dan Privasi

- Database operasional disimpan secara lokal menggunakan SQLite.
- Password akun lokal diverifikasi menggunakan PBKDF2 dengan salt.
- Backup database menggunakan Storage Access Framework.
- File backup database saat ini belum terenkripsi dan dapat berisi data penjualan. Simpan di lokasi yang aman.
- Jangan commit database asli, file backup, keystore, token, API key, atau credential ke repository publik.

## Status Proyek

Versi sumber: **1.0.1**

Build dan pengujian otomatis telah dilakukan pada lingkungan pengembangan. Pengujian langsung pada berbagai perangkat Android masih diperlukan sebelum menyatakan aplikasi siap untuk rilis produksi.

## Lisensi

Lisensi proyek belum ditetapkan oleh pemilik repository. Hak penggunaan, modifikasi, dan distribusi belum diberikan melalui lisensi open-source.

## Repository

https://github.com/Aniichan/Kasir-Universal

---

**Kasir Universal — Simple, Local, and Practical Point of Sale.**
