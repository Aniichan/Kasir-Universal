# Laporan Audit, Debug, dan Rebuild Aplikasi Kasir Universal

Hasil pemeriksaan menyeluruh atas kode sumber, keamanan, dan proses pembangunan ulang aplikasi Point of Sale (POS) Android Kasir Universal, beserta perbaikan yang diterapkan dan bukti pengujian yang menyertainya.

| Keterangan | Nilai |
| --- | --- |
| Aplikasi | Kasir Universal — POS Android offline |
| Package | com.alfian.kasir |
| Repository | github.com/Aniichan/Kasir-Universal |
| Tanggal laporan | 6 Desember 2026 |
| Versi hasil rebuild | 1.0.1 (versionCode 2), build debug |
| Pemilik proyek | Alfian Nasrulloh (Alvvy) |

| Hasil | Status |
| --- | --- |
| Build | PASS |
| Unit test | 14 test — PASS, 0 gagal |
| Regression | R01–R18 — PASS |
| Kesiapan rilis | NOT READY — menunggu uji runtime di perangkat |

Laporan ini merangkum pekerjaan audit dan rebuild pada working copy proyek di branch `audit/kasir-universal-20261206`, dari commit awal `576c02a`. Status pengujian dibedakan secara tegas antara yang lulus di lingkungan build, yang terverifikasi dari kode, dan yang masih menunggu pengujian di ponsel Android nyata.

## Ringkasan eksekutif

Kasir Universal adalah aplikasi kasir Android yang bekerja sepenuhnya offline, dibangun dengan Kotlin dan database SQLite lokal. Audit menemukan bahwa fondasi transaksinya kuat — perhitungan memakai transaksi database, validasi stok dan diskon, serta pencatatan harga dan modal pada saat transaksi — tetapi proyek dalam kondisi awal tidak dapat dibangun di luar lingkungan Termux, menulis password pengguna dalam bentuk teks biasa ke folder publik, dan meminta izin akses ke semua file perangkat. Ketiga hal tersebut berisiko langsung bagi pengguna dan menjadi prioritas perbaikan.

Seluruh pekerjaan dibagi dalam dua tahap. Tahap pertama memperbaiki pemblokir build, kebocoran password, ketidakkonsistenan pembayaran dan struk, risiko crash pada Android versi lama, serta menghilangkan error lint. Tahap kedua menyelesaikan lima isu sisa: pencabutan izin akses semua file, pemindahan backup ke Storage Access Framework (SAF) dengan verifikasi checksum, penambahan automated test, pemindahan operasi file berat keluar dari main thread, dan klasifikasi seluruh peringatan lint beserta rekomendasi lisensi.

Setelah kedua tahap, aplikasi berhasil dibangun ulang secara bersih. Sebanyak 15 isu terlacak ditangani: 12 selesai diperbaiki, 2 selesai sebagian, dan 1 menunggu keputusan pemilik proyek, yaitu pemilihan lisensi repository. Tidak ada fitur pengguna yang dihapus dan tidak ada perubahan skema database.

> **Kesimpulan:** dari sisi kode dan build, aplikasi dinyatakan lulus. Dari sisi rilis, aplikasi dinyatakan belum siap (NOT READY) semata-mata karena pengujian runtime di ponsel nyata — instalasi, backup dan restore melalui pemilih file Android, pemindaian barcode, pencetakan Bluetooth, dan perilaku rotasi layar — belum dilaksanakan pada saat laporan ini disusun.

## Objek, ruang lingkup, dan metode

Audit mencakup seluruh kode sumber aplikasi, file konfigurasi build dan manifest Android, riwayat Git (satu commit awal), serta dependensi yang digunakan. Metode yang dipakai adalah peninjauan kode baris per baris, pemindaian pola secret pada file aktif dan riwayat Git, pembangunan ulang dari kondisi bersih, unit test pada logika perhitungan dan hash password, pemeriksaan statis regression, dan analisis lint Android.

- **Di dalam ruang lingkup:** build, keamanan penyimpanan dan akun lokal, logika checkout dan retur, backup dan restore, ekspor laporan, scanner barcode, printer Bluetooth, dan kualitas kode.
- **Di luar ruang lingkup:** pengujian pada perangkat fisik, perubahan fitur baru di luar perbaikan, dan keputusan lisensi — yang merupakan hak pemilik proyek.

## Arsitektur aplikasi dan kondisi awal

Aplikasi tersusun sebagai satu modul Android (`:app`) dengan antarmuka yang dibangun secara programatis di dalam satu file utama, `MainActivity.kt`. Data tersimpan lokal pada database SQLite `kasir.db` versi 10 melalui `DatabaseHelper.kt`, dan akun pengguna dikelola secara lokal oleh `AkunLokal.kt` dengan hash password PBKDF2 dan salt. Fitur yang terverifikasi dari kode meliputi pengelolaan produk, kategori, satuan, dan stok; transaksi penjualan dan retur; mutasi stok; hari operasional; riwayat dan detail struk; laporan dan ekspor PDF, DOCX, dan PNG; backup dan restore database; pemindaian barcode; pencetakan ke printer thermal Bluetooth 58 mm dan 80 mm; serta pilihan bahasa Indonesia dan Inggris dan tema terang dan Forest.

### Kegagalan build awal

Pembangunan pertama dengan perintah standar `./gradlew :app:assembleDebug` gagal total. Penyebabnya adalah baris pada `gradle.properties` yang memaksa penggunaan executable AAPT2 dari path Termux, `/data/data/com.termux/files/usr/bin/aapt2`, yang tidak ada di komputer atau Android Studio biasa. Baris tersebut dihapus, dan sejak itu proyek dapat dibangun di lingkungan Linux standar.

### Risiko utama pada kondisi awal

- Password pengguna ditulis sebagai teks biasa ke file catatan di folder Downloads publik.
- Aplikasi meminta izin `MANAGE_EXTERNAL_STORAGE` dan menulis backup serta arsip ke folder publik, sehingga data penjualan dapat diakses aplikasi lain.
- Pengaturan backup Android aktif untuk aplikasi yang menyimpan database penjualan dan hash akun.
- Fungsi retur memakai API yang baru tersedia di Android 12 (API 31), padahal aplikasi mendukung mulai Android 6 (API 23), sehingga berisiko crash pada perangkat lama.
- Tidak ada automated test sama sekali, sehingga setiap perubahan berisiko merusak perhitungan kasir tanpa terdeteksi.

## Temuan audit: 12 dari 15 isu selesai diperbaiki

Setiap temuan dicatat dengan tingkat keparahan, akar penyebab, perbaikan yang diterapkan, dan cara verifikasinya. Rincian per isu adalah sebagai berikut.

| ID | Tingkat | Temuan dan perbaikan | Status |
| --- | --- | --- | --- |
| KASIR-001 | Kritis | Build gagal di luar Termux akibat override path AAPT2. Override dihapus dari `gradle.properties`. | Fixed |
| KASIR-002 | Tinggi | Password plaintext ditulis ke Downloads. Catatan akun kini hanya memuat username, tanpa password, dan disimpan di folder khusus aplikasi. | Fixed |
| KASIR-003 | Sedang | Input bayar kosong seharusnya berarti bayar pas, tetapi tercatat sebagai tidak diinput. Input kosong kini memakai total akhir sebagai nilai bayar. | Fixed |
| KASIR-004 | Sedang | Struk Bluetooth mencetak BAYAR 0 untuk transaksi tanpa input pembayaran. Kini mencetak keterangan PEMBAYARAN: TIDAK DIINPUT. | Fixed |
| KASIR-005 | Sedang | Retur memakai fungsi yang membutuhkan API 31. Diganti konversi eksak yang kompatibel dengan minSdk 23. | Fixed |
| KASIR-006 | Rendah | Konstanta typeface numerik memicu error lint. Diganti konstanta `Typeface.BOLD` dan `NORMAL`. | Fixed |
| KASIR-007 | Sedang | Koneksi Bluetooth tanpa penjagaan izin yang dikenali pemeriksa. Ditambah guard izin eksplisit pada jalur cetak. | Fixed |
| KASIR-008 | Rendah | Literal karakter baris baru yang salah tempat di dalam manifest. Dihapus. | Fixed |
| KASIR-009 | Sedang | Backup Android aktif untuk data penjualan. Dimatikan, dan aturan ekstraksi data mengecualikan seluruh data aplikasi dari backup cloud dan transfer perangkat. | Fixed |
| KASIR-010 | Rendah | Repository publik tanpa README cara build dan menjalankan. README ditambahkan. | Fixed |

### Isu sisa: tuntas sebagian dan satu keputusan pemilik

| ID | Tingkat | Temuan dan perbaikan | Status |
| --- | --- | --- | --- |
| KASIR-011 | Tinggi | Izin akses semua file dan penulisan backup ke folder publik. Izin dicabut; backup memakai SAF dengan snapshot tervalidasi dan verifikasi SHA-256, restore memakai SAF dengan validasi database dan rollback, dan arsip serta catatan akun pindah ke folder khusus aplikasi. | Fixed |
| KASIR-012 | Sedang | Tidak ada automated test. Ditambah 14 unit test untuk checkout, diskon, kembalian, alokasi retur, batas hari operasional, dan hash password, serta regression R01–R18. | Partial |
| KASIR-013 | Sedang | Kode monolit dan operasi file berat di main thread. Perhitungan dan hash password diekstrak ke modul tersendiri, dan backup, restore, ekspor, arsip, serta persiapan cetak PDF dipindah ke background thread. File utama tetap besar. | Partial |
| KASIR-014 | Rendah | Peringatan lint menumpuk tanpa klasifikasi. Peringatan ScopedStorage, DataExtractionRules, dan Bluetooth usang diperbaiki; 148 peringatan tersisa terklasifikasi (145 SetTextI18n, 1 OldTargetApi, 1 IconLauncherShape, 1 GradleDependency). | Fixed |
| KASIR-015 | Rendah | Lisensi repository belum ditentukan. Rekomendasi Apache-2.0 disiapkan sebagai dokumen tersendiri; file LICENSE tidak ditambahkan karena keputusan berada di tangan pemilik. | Remaining |

## Audit keamanan: temuan kritis tertutup

Pemindaian secret pada file aktif dan seluruh riwayat Git tidak menemukan file `.env`, keystore, file kredensial, database berisi data, maupun pola kunci AWS, token GitHub, kunci API Google, atau private key. Pengaturan pengabaian Git untuk file sensitif tersebut sudah benar.

Tiga temuan keamanan utama telah diperbaiki, yaitu penulisan password plaintext (SEC-001), backup Android yang aktif (SEC-002), dan izin akses semua file beserta penulisan ke folder publik (SEC-003). Verifikasi password memakai PBKDF2 dengan salt 16 byte dan perbandingan waktu-konstan, password minimum enam karakter, dan tidak ada password plaintext yang disimpan aplikasi. Hanya activity launcher yang terekspos ke aplikasi lain, dan FileProvider tidak diekspor.

> **Catatan:** satu temuan keamanan tersisa (SEC-006, tingkat rendah): file backup hasil SAF tetap berupa database SQLite yang tidak terenkripsi, agar kompatibel dengan format restore yang ada. Pengguna wajib menyimpan file backup di lokasi pribadi dan memperlakukannya seperti data penjualan asli.

## Debug dan rebuild: APK dibangun ulang dari bersih

Proses debug mengikuti alur yang sama pada setiap temuan: mereproduksi kegagalan, menemukan akar penyebab di file dan baris terkait, menerapkan perbaikan, lalu membuktikan perbaikan tersebut melalui build, test, atau pemeriksaan regression. Perbaikan ditulis sebagai perubahan kode nyata pada working copy proyek, dengan salinan cadangan file penting disimpan sebelum perubahan tahap kedua dilakukan.

### Lingkungan build

| Komponen | Versi / keterangan |
| --- | --- |
| JDK | Temurin 17 |
| Gradle / Android Gradle Plugin | 8.9 / 8.7.3 |
| Kotlin | 2.0.21 (plugin Android) |
| compileSdk / targetSdk / minSdk | 34 / 34 / 23 (Android 6 ke atas) |
| Dependensi runtime utama | AndroidX Core KTX 1.13.1, ZXing Core 3.5.3, Google Play Services Code Scanner 16.1.0 |
| Dependensi test | JUnit 4.13.2 |

### Hasil rebuild

Perintah pembangunan bersih yang mencakup perakitan APK, unit test, dan lint berakhir dengan status BUILD SUCCESSFUL. File hasil rebuild terverifikasi identitas dan integritasnya sebagai berikut.

| Atribut APK | Nilai |
| --- | --- |
| Package | com.alfian.kasir |
| Versi | 1.0.1 (versionCode 2) |
| Ukuran | 5.171.900 byte (sekitar 5,0 MB) |
| SHA-256 | d03bf1487a77c925d18b93a86bc329bbd33c39ca964b7ceb477fd21bb17483a5 |
| Tanda tangan | Debug signing, skema v1 dan v2 terverifikasi; zipalign OK |
| Distribusi | Diperbarui ke file Google Drive yang sama dengan distribusi sebelumnya |

Kenaikan versi ke 1.0.1 (versionCode 2) dilakukan khusus agar pembaruan terbaca jelas oleh perangkat. Pada satu perangkat uji, pembaruan dari versi lama gagal terpasang dengan pesan bahwa aplikasi tidak terpasang, karena perbedaan tanda tangan dengan build lama; pemilik mengonfirmasi data lama masih kosong, sehingga pemasangan bersih dilakukan dan aplikasi berjalan.

## Pengujian: yang lulus terukur, yang belum diuji dinyatakan terbuka

| Pengujian | Hasil | Status |
| --- | --- | --- |
| Build bersih (assemble debug) | APK dihasilkan, BUILD SUCCESSFUL | PASS |
| Unit test (14 test) | 0 kegagalan, 0 error | PASS |
| Pemeriksaan regression statis | R01 sampai R18 seluruhnya lulus | PASS |
| Lint Android | 0 error, 148 warning terklasifikasi | PASS |
| Pengemasan APK | Package, tanda tangan, dan zipalign valid | PASS |
| Pemindaian secret | Tidak ada secret pada file aktif maupun riwayat Git | PASS |
| Runtime di perangkat: login, checkout, retur, persistensi | Tidak ada perangkat pada lingkungan audit | BLOCKED |
| Runtime: backup dan restore melalui pemilih file (SAF) | Memerlukan perangkat dan penyedia penyimpanan nyata | BLOCKED |
| Runtime: scanner barcode dan printer Bluetooth | Memerlukan kamera dan printer fisik | BLOCKED |
| Runtime: rotasi dan siklus background/foreground | Memerlukan perangkat nyata | BLOCKED |

Unit test yang ditambahkan mencakup pembayaran pas, kembalian dari pembayaran lebih, penolakan pembayaran kurang, perhitungan diskon nominal dan penolakan diskon melebihi subtotal, alokasi diskon pada retur sebagian dan penuh, batas-batas hari operasional, serta verifikasi hash password untuk password yang benar dan yang salah. Cakupan ini disengaja pada logika uang dan akun, yaitu bagian yang kerusakannya paling merugikan pengguna kasir.

### Semantik checkout yang dikonfirmasi pemilik

Perilaku pembayaran yang diuji dan dipertahankan mengikuti aturan pemilik aplikasi: diskon ditulis manual sebagai nilai nominal; kolom uang diterima yang dikosongkan berarti pembayaran pas setelah diskon; pembayaran lebih menghasilkan kembalian yang dihitung dari total setelah diskon; dan pembayaran kurang dari total akhir membuat checkout gagal. Kode scanner versi awal tidak diubah: pemindaian pada jalur kasir membaca barcode untuk memasukkan produk ke keranjang, dan pemindaian pada jalur stok membaca barcode untuk menambah atau menemukan produk di database.

## Pengembangan lanjutan setelah audit inti

Atas permintaan pemilik setelah APK hasil audit dibagikan, dua perbaikan pengalaman penggunaan ditambahkan dan dibangun ulang ke dalam versi 1.0.1, tanpa mengubah keputusan keamanan dari audit.

### Sesi login persisten

Setelah login atau registrasi berhasil, aplikasi kini mengingat sesi aktif sehingga membuka kembali aplikasi langsung masuk ke layar Kasir, tanpa mengisi ulang username dan password, menyerupai perilaku aplikasi media sosial. Yang disimpan hanya penanda sesi berupa nilai boolean pada penyimpanan privat aplikasi; tidak ada password yang disimpan untuk keperluan ini. Keluar (logout) menghapus sesi dan mengembalikan aplikasi ke layar login. Penambahan ini tercatat sebagai pemeriksaan regression R17.

### Reset akun saat lupa password

Layar login kini menyediakan pilihan LUPA PASSWORD? RESET AKUN. Reset hanya menghapus kredensial akun lokal dan penanda sesi, lalu pengguna mendaftar ulang dengan akun baru. Data produk, stok, transaksi, dan pengaturan toko tidak ikut terhapus. Usulan alternatif untuk menulis password asli ke file catatan ditolak, karena file teks biasa tetap dapat dibaca siapa pun yang membuka pengelola file atau file backup, meskipun aplikasi bekerja offline. Penambahan ini tercatat sebagai pemeriksaan regression R18.

> Kedua penambahan tersebut lulus build, 14 unit test, dan regression R01–R18 pada saat dibangun. Pengujian runtime keduanya di ponsel dinyatakan belum dites pada catatan pembangunan, terpisah dari status lulus build.

## Keterbatasan dan status kesiapan rilis

Status akhir pekerjaan adalah BUILD: PASS, TESTS: PARTIAL, SECURITY: FINDINGS, FUNCTIONALITY: PARTIALLY VERIFIED, RELEASE READINESS: NOT READY. Status belum siap rilis disebabkan oleh lima hal berikut, yang seluruhnya berada di luar jangkauan lingkungan build.

1. Belum ada pengujian runtime pada ponsel Android nyata untuk instalasi, login, checkout, retur, persistensi setelah aplikasi ditutup paksa, backup dan restore SAF, scanner, printer, rotasi, dan siklus background/foreground.
2. Persistensi dan migrasi database baru teruji pada tingkat unit test perhitungan; pengujian database terinstrumentasi di perangkat belum tersedia.
3. File backup berupa SQLite tidak terenkripsi, sehingga keamanannya bergantung pada lokasi penyimpanan pilihan pengguna.
4. File utama aplikasi masih berukuran besar (monolit), meskipun perhitungan, hash password, dan operasi file utama sudah dipisahkan atau dipindah ke background.
5. Lisensi repository belum dipilih oleh pemilik; rekomendasi yang disiapkan adalah Apache-2.0.

## Rekomendasi dan daftar uji di perangkat

Langkah penutup yang direkomendasikan adalah pengujian APK 1.0.1 pada satu ponsel Android dengan data dummy, mengikuti urutan berikut. Satu alur yang lulus dicatat sebagai lulus satu kali untuk alur tersebut, bukan sebagai pengesahan keseluruhan aplikasi.

1. **Instalasi** — aplikasi terpasang, ikon muncul, dan tidak ada permintaan izin akses semua file.
2. **Registrasi dan sesi** — buat akun dummy, masuk, tutup paksa aplikasi, lalu buka lagi dan pastikan langsung masuk Kasir; setelah logout, pastikan login diminta kembali.
3. **Reset akun** — gunakan LUPA PASSWORD? RESET AKUN, daftar ulang, dan pastikan data produk dan transaksi tetap ada.
4. **Produk** — tambah dua sampai tiga produk, ubah satu, dan hapus satu.
5. **Checkout** — uji bayar pas, bayar lebih, bayar kosong, diskon manual, kombinasi diskon dengan bayar kosong dan bayar lebih, serta bayar kurang yang harus ditolak.
6. **Retur** — retur sebagian, lalu periksa stok yang kembali dan total pengembalian.
7. **Persistensi** — tutup paksa dan buka lagi; akun, produk, riwayat, dan retur harus tetap ada.
8. **Backup dan restore SAF** — backup ke lokasi pilihan, restore file tersebut, batalkan pemilih file satu kali, dan pastikan file bukan database ditolak saat restore.
9. **Ekspor** — simpan laporan sebagai PDF, DOCX, dan PNG.
10. **Scanner** — pindai barcode pada jalur kasir hingga produk masuk keranjang, dan pada jalur stok hingga produk terbaca.
11. **Printer dan lifecycle** — bila printer tersedia, cetak struk 58 mm dan 80 mm termasuk transaksi bayar kosong; putar layar dan pindah ke background di tengah transaksi tanpa kehilangan keranjang.

### Keputusan lanjutan untuk pemilik

- Memilih lisensi repository, dengan rekomendasi tertulis Apache-2.0.
- Memutuskan apakah backup terenkripsi layak dibuat sebagai format baru yang tidak kompatibel dengan format lama.
- Menambah pengujian database terinstrumentasi apabila uji perangkat menemukan masalah persistensi atau migrasi.

## Dokumen pendukung

Laporan ini diringkas dari dokumen audit proyek: Master Audit Report, Security Audit, Build Report, Test Report, Bug Tracker (15 isu), Changelog, Final Summary, rekomendasi lisensi, dan daftar uji perangkat. Keseluruhan dokumen tersebut tersimpan bersama working copy proyek pada folder audit, branch `audit/kasir-universal-20261206`.

---

Demikian laporan audit, debug, dan rebuild aplikasi Kasir Universal ini disusun berdasarkan hasil pemeriksaan kode, pembangunan ulang, dan pengujian otomatis yang dilaksanakan pada 6 Desember 2026.
