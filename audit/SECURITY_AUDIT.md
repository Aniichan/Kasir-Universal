# SECURITY AUDIT — Kasir Universal

Scope: current working tree and Git history (1 commit: `576c02a`).

## Hasil scan secret

- Tidak ditemukan file ter-track `.env`, `.jks`, `.keystore`, `google-services.json`, `local.properties`, file database berisi, atau file secret/credential.
- Pattern scan untuk AWS key, GitHub token, OpenAI-style key, Google API key, dan private key header: tidak ada temuan di file saat ini maupun Git history.
- `.gitignore` sudah mengabaikan `local.properties`, keystore, `.env`, backup, dan snapshot lama.

## Temuan keamanan

### SEC-001 — Password plaintext ke Downloads (FIXED)
Kode lama menulis username dan password plaintext ke `Info-Akun-Kasir-Universal.txt` di Downloads. Perbaikan awal: file catatan hanya berisi username dan peringatan bahwa password tidak disimpan. Perbaikan lanjutan: catatan username kini disimpan di folder khusus aplikasi, bukan Downloads publik.

### SEC-002 — Android backup (FIXED)
Manifest lama memakai `android:allowBackup="true"`. Perbaikan: `android:allowBackup="false"`, `android:fullBackupContent="false"`, dan `android:dataExtractionRules="@xml/data_extraction_rules"` dengan exclude root/file/database/sharedpref/external untuk cloud backup dan device transfer.

### SEC-003 — MANAGE_EXTERNAL_STORAGE dan backup publik (FIXED)
App tidak lagi meminta `MANAGE_EXTERNAL_STORAGE` dan tidak lagi menulis backup/arsip ke `/sdcard/Kasir Universal`. Backup database memakai Storage Access Framework `ACTION_CREATE_DOCUMENT`, restore memakai `ACTION_OPEN_DOCUMENT`, arsip ekspor dan snapshot pengaman restore memakai folder khusus aplikasi, dan catatan akun tidak lagi memakai MediaStore Downloads.

Backup menulis snapshot SQLite melalui `VACUUM INTO`, memvalidasi snapshot, menghitung SHA-256, menulis ke lokasi pilihan pengguna, lalu membaca ulang file hasil untuk membandingkan checksum. Restore tetap memvalidasi integritas, versi, tabel/kolom/index, membuat snapshot pengaman, memakai jurnal rollback, dan hanya mengganti database aktif setelah file kandidat valid.

### SEC-004 — Exported components
`MainActivity` exported=true karena launcher activity; ini normal. `FileProvider` exported=false dan `grantUriPermissions=true`; ini sesuai pola berbagi file.

### SEC-005 — Akun lokal
Password diverifikasi dengan PBKDF2 + salt 16 byte dan `MessageDigest.isEqual`. Logika hash diekstrak ke `PasswordHash` dan diuji unit test. UI registrasi/ganti password mewajibkan minimal 6 karakter. Tidak ada password plaintext yang disimpan oleh `AkunLokal`.

### SEC-006 — Backup database tidak terenkripsi (FINDING, low)
File backup hasil SAF tetap berupa database SQLite yang tidak terenkripsi agar kompatibel dengan format restore lama. Enkripsi backup tidak diimplementasikan pada misi ini karena format terenkripsi baru akan tidak kompatibel dengan restore lama dan membutuhkan keputusan UX pemulihan password/kunci. Batasan ini didokumentasikan: pengguna harus memilih lokasi backup pribadi dan melindungi file backup seperti data penjualan asli.

## Kesimpulan

SECURITY: FINDINGS

Tidak ada secret ter-commit yang ditemukan. Temuan kritis password plaintext dan risiko storage publik/all-files access sudah diperbaiki. Risiko tersisa adalah file backup SQLite tidak terenkripsi pada lokasi pilihan pengguna.
