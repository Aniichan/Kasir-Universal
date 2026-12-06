# TEST HP — Kasir Universal (APK remaining-issues 2026-12-06)

Status sebelum test: BUILD PASS, runtime HP **BELUM DITES** (T06–T10, T12 BLOCKED di TEST_REPORT.md).
APK: `~/workspace/your_files/Kasir-Universal-debug.apk` (5,171,900 bytes, package `com.alfian.kasir`)
SHA-256: `d03bf1487a77c925d18b93a86bc329bbd33c39ca964b7ceb477fd21bb17483a5`

PENTING: pakai data dummy saja. Backup sekarang memakai SAF dan file backup adalah SQLite tidak terenkripsi; simpan backup test di folder pribadi, jangan masukkan data penjualan asli.

## Urutan test (dari paling aman)

1. **Install** (T12) — install APK debug. Lulus: terinstall tanpa error, ikon muncul, tidak ada permintaan izin akses semua file.
2. **Registrasi + login persisten** (T06) — buat akun dummy, masuk, force close app, buka lagi. Lulus: langsung masuk Kasir tanpa isi username/password lagi; catatan akun TIDAK menulis password (fix KASIR-002). Lalu logout, buka lagi: harus kembali meminta login.
3. **Produk** — tambah 2–3 produk dummy (nama, harga, stok), edit 1, hapus 1. Lulus: perubahan tersimpan.
4. **Checkout** (T07) — semantik dari Alvvy: diskon ditulis manual sebagai nominal; uang diterima kosong = bayar pas setelah diskon; bayar lebih = kembalian dihitung dari total setelah diskon; bayar kurang dari total akhir = checkout gagal. Skenario: (a) tanpa diskon, bayar pas, (b) bayar lebih → cek kembalian, (c) input bayar kosong → harus tercatat bayar pas (fix KASIR-003), (d) diskon manual nominal + bayar kosong → total berkurang sebesar diskon dan tercatat bayar pas setelah diskon, (e) diskon + bayar lebih → kembalian dari total setelah diskon, (f) bayar kurang → harus ditolak. Lulus: total, kembalian, dan stok berkurang benar.
5. **Retur** (T07) — retur sebagian dari transaksi langkah 4. Lulus: stok kembali, total retur benar.
6. **Restart persistence** (T06/T07) — force close app, buka lagi. Lulus: akun, produk, riwayat transaksi, dan retur masih ada.
7. **Backup/restore SAF** — backup lewat pemilih lokasi Android, catat lokasi file, lalu restore file itu. Lulus: data kembali sama. Tambahan: batalkan pemilih backup sekali; app harus menampilkan backup dibatalkan dan tidak crash. Restore file bukan database sekali; app harus menolak dan data lama tetap aman.
8. **Ekspor laporan** — buat PDF/DOCX/PNG, simpan lewat pemilih lokasi, dan bagikan bila perlu. Lulus: file tersimpan dan tidak crash saat kembali ke app.
9. **Scanner barcode** (T08) — scan barcode produk asli/kemasan. Lulus: produk ketemu / barcode terbaca.
10. **Printer Bluetooth** (T09) — cetak struk 58mm dan/atau 80mm, termasuk transaksi bayar-kosong dari langkah 4c. Lulus: struk tercetak; transaksi bayar-kosong mencetak `PEMBAYARAN: TIDAK DIINPUT`, bukan BAYAR 0 (fix KASIR-004).
11. **Lifecycle** (T10) — rotate layar saat di tengah transaksi, background lalu foreground, dan background saat ekspor/backup sedang disiapkan. Lulus: tidak crash, isi keranjang tidak hilang, tidak ada dialog/toast aneh setelah app ditutup.

## Cara lapor

Balas per nomor: `1 lulus, 2 lulus, 4 gagal: ...` Screenshot boleh untuk yang gagal — tutupi password/token kalau kelihatan.
Satu alur lulus = **TEST LULUS 1x** untuk alur itu saja, bukan LOCKED.

## Setelah test (keputusan Alvvy)

- Pilih lisensi repo publik (KASIR-015) — rekomendasi ada di `audit/LICENSE_RECOMMENDATION.md`.
- Putuskan apakah backup terenkripsi perlu dibuat sebagai format baru.
- Tambah instrumented/Robolectric DB tests bila runtime HP menemukan masalah persistence/migrasi.
