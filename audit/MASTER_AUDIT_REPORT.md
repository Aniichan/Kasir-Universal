# MASTER AUDIT REPORT — Kasir Universal

Repository: https://github.com/Aniichan/Kasir-Universal
Working copy: `~/workspace/projects/Kasir-Universal-review`
Branch: `audit/kasir-universal-20261206`
Base commit: `576c02a Initial commit: Kasir Universal Android project`

## Ringkasan arsitektur

- Single-module Android app (`:app`), package `com.alfian.kasir`.
- Kotlin native Android, UI programmatic di `MainActivity.kt`.
- SQLite lokal via `DatabaseHelper.kt`, database `kasir.db`, `DATABASE_VERSION = 10`.
- Akun lokal via `AkunLokal.kt`, SharedPreferences privat, hash PBKDF2 + salt melalui `PasswordHash`.
- Kalkulasi checkout/retur/hari operasional diekstrak ke `KasirCalculations` dan diuji unit test.
- Dependensi runtime: AndroidX Core KTX 1.13.1, ZXing Core 3.5.3, Google Play Services Code Scanner 16.1.0. Dependensi test: JUnit 4.13.2.
- Fitur terverifikasi dari kode: produk/satuan/stok, transaksi, diskon, retur, mutasi stok, hari operasional, riwayat/detail struk, laporan PDF/DOCX/PNG, backup/restore DB via SAF, barcode scanner, printer Bluetooth 58/80mm, bahasa ID/EN manual, tema terang/Forest.

## Temuan utama dan status perbaikan

1. Build awal gagal di Linux/Android Studio biasa karena `gradle.properties` memaksa path AAPT2 Termux. Sudah diperbaiki.
2. Aplikasi menulis password plaintext ke file Downloads setelah registrasi/ganti password. Sudah diperbaiki; catatan username kini tidak memuat password dan disimpan di folder khusus aplikasi.
3. Checkout: hint “Kosongkan untuk pembayaran pas” tidak cocok dengan perilaku lama. Sudah diperbaiki.
4. Struk Bluetooth tidak konsisten untuk pembayaran tidak diinput. Sudah diperbaiki.
5. Retur memakai `BigInteger.longValueExact()` yang membutuhkan API 31, padahal minSdk 23. Sudah diganti konversi kompatibel dan diuji.
6. `MANAGE_EXTERNAL_STORAGE` dan backup/arsip folder publik sudah dihapus. Backup memakai SAF dengan validasi snapshot dan SHA-256; restore memakai SAF dengan validasi DB dan rollback.
7. Automated tests kini tersedia: 14 unit tests PASS untuk kalkulasi checkout/retur/hari operasional dan password hash. Regression checks diperluas menjadi R01-R18 PASS.
8. Operasi file berat utama (backup snapshot/SAF copy, restore, ekspor, arsip, cetak PDF) dipindah ke background thread dengan callback UI yang memeriksa lifecycle activity.
9. Lint akhir: 0 errors, 148 warnings. ScopedStorage dan DataExtractionRules sudah hilang. Warning tersisa terklasifikasi: SetTextI18n 145, OldTargetApi 1, IconLauncherShape 1, GradleDependency 1.
10. Lisensi belum dipilih oleh owner. Rekomendasi Apache-2.0 disiapkan di `audit/LICENSE_RECOMMENDATION.md`, tetapi file LICENSE tidak ditambah.

## Penilaian kualitas

Fondasi POS cukup kuat: transaksi memakai SQLite transaction, `Math.*Exact`, validasi diskon/stok, guarded stock update, snapshot harga/modal, retur dan mutasi stok. Hardening lanjutan mengurangi risiko storage publik, menambah test kalkulasi penting, dan memindahkan file I/O berat dari main thread. Kelemahan tersisa adalah MainActivity yang masih monolith, belum ada device/instrumented test untuk DB persistence/SAF/scanner/printer, backup SQLite belum terenkripsi, dan lisensi belum diputuskan.

Status akhir:
- BUILD: PASS
- TESTS: PARTIAL
- SECURITY: FINDINGS
- FUNCTIONALITY: PARTIALLY VERIFIED
- RELEASE READINESS: NOT READY
