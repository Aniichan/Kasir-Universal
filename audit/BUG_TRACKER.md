# BUG TRACKER — Kasir Universal

Total tracked issues: 15
Fixed: 12
Partial: 2
Remaining: 1

| ID | Severity | File | Root cause | Fix implemented | Verification |
|---|---|---|---|---|---|
| KASIR-001 | Critical | `gradle.properties` | `android.aapt2FromMavenOverride=/data/data/com.termux/files/usr/bin/aapt2` membuat build gagal di luar Termux | Hapus override AAPT2 dari `gradle.properties` | PASS: clean build sukses |
| KASIR-002 | High | `MainActivity.kt` | Catatan akun menulis `Password: $password` plaintext ke Downloads | Catatan akun hanya menulis username; password tidak ditulis/ditampilkan | PASS: regression R05 + lint/build |
| KASIR-003 | Medium | `MainActivity.kt` | Input bayar kosong berarti pembayaran pas menurut hint, tetapi kode lama mengisi `bayar=0` sehingga tercatat tidak diinput | Input kosong memakai `totalAkhir` | PASS: regression R06 |
| KASIR-004 | Medium | `MainActivity.kt` | Struk Bluetooth selalu mencetak BAYAR 0/KEMBALIAN 0 untuk pembayaran tidak diinput | Cetak `PEMBAYARAN: TIDAK DIINPUT` bila `bayar=0 && total>0` | PASS: build/lint; printer runtime BLOCKED |
| KASIR-005 | Medium | `DatabaseHelper.kt` | `BigInteger.longValueExact()` butuh API 31, minSdk 23 | Ganti dengan cek `bitLength() > 63` + `toLong()` melalui `KasirCalculations` | PASS: regression R07 + unit test retur |
| KASIR-006 | Low | `MainActivity.kt` | `setTypeface(null, 1/0)` memicu WrongConstant lint | Ganti ke `Typeface.BOLD/NORMAL` | PASS: lint errors hilang |
| KASIR-007 | Medium | `MainActivity.kt` | Socket Bluetooth dibuat tanpa guard permission yang dikenali lint | Tambah guard eksplisit `BLUETOOTH_CONNECT` di thread cetak dan helper label printer | PASS: lint MissingPermission hilang; hardware BLOCKED |
| KASIR-008 | Low | `AndroidManifest.xml` | Ada literal `\n` sebelum `<activity>` | Hapus literal `\n` | PASS: regression R02 |
| KASIR-009 | Medium | `AndroidManifest.xml`, `res/xml/data_extraction_rules.xml` | `allowBackup=true` untuk app berisi DB penjualan dan hash akun | `allowBackup=false`, `fullBackupContent=false`, dan data extraction rules exclude all | PASS: regression R03/R04/R14 |
| KASIR-010 | Low | `README.md` | Repo publik tidak punya README build/run | Tambah README | PASS: file tersedia |
| KASIR-011 | High | `AndroidManifest.xml`, `MainActivity.kt` | `MANAGE_EXTERNAL_STORAGE` dan backup/arsip folder publik | Hapus `MANAGE_EXTERNAL_STORAGE`; backup memakai SAF `ACTION_CREATE_DOCUMENT` + SHA-256 verify; restore tetap SAF `ACTION_OPEN_DOCUMENT` + validasi DB; arsip/catatan akun pindah ke folder khusus aplikasi | PASS: regression R11-R13 + build/lint; runtime SAF BLOCKED |
| KASIR-012 | Medium | `app/src/test`, `app/src/androidTest` | Tidak ada automated unit/instrumented tests | Tambah JUnit tests untuk checkout, diskon, kembalian, retur allocation, hari operasional, dan password hash; regression script diperluas R01-R18 | PARTIAL: 14 unit tests PASS; DB/instrumented device tests BLOCKED |
| KASIR-013 | Medium | `MainActivity.kt`, `DatabaseHelper.kt`, `KasirCalculations.kt`, `PasswordHash.kt` | UI/DB monolith, banyak operasi file/DB di main thread | Ekstrak kalkulasi dan password hash; backup snapshot/SAF copy, restore, ekspor, arsip, dan cetak PDF dipindah ke background thread dengan callback UI aman lifecycle | PARTIAL: risiko file I/O utama turun; MainActivity masih besar dan sebagian query UI tetap sinkron |
| KASIR-014 | Low | Gradle/lint | targetSdk 34, SetTextI18n 145, ScopedStorage, IconLauncherShape, GradleDependency, DataExtractionRules warnings | ScopedStorage dan DataExtractionRules diperbaiki; Bluetooth deprecated diganti BluetoothManager; warning tersisa diklasifikasi | PASS: lint 0 errors, 148 warnings terklasifikasi |
| KASIR-015 | Low | Repository root | Lisensi belum ditentukan | Rekomendasi lisensi dibuat di `audit/LICENSE_RECOMMENDATION.md`; file LICENSE tidak ditambah tanpa approval owner | REMAINING: keputusan owner |
