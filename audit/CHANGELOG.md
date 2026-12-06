# CHANGELOG — Audit working copy

Base: `576c02a Initial commit: Kasir Universal Android project`
Branch: `audit/kasir-universal-20261206`

## Modified

- `gradle.properties`
  - Removed Termux-specific `android.aapt2FromMavenOverride` so the project builds outside Termux.

- `app/build.gradle`
  - Added `testImplementation 'junit:junit:4.13.2'` for JVM unit tests.

- `app/src/main/AndroidManifest.xml`
  - Removed literal `\n` before `MainActivity`.
  - Removed `MANAGE_EXTERNAL_STORAGE`.
  - Changed `android:allowBackup` from `true` to `false`.
  - Added `android:fullBackupContent="false"`.
  - Added `android:dataExtractionRules="@xml/data_extraction_rules"`.
  - Removed `android:roundIcon` so the square launcher PNG is not declared as a round icon.

- `app/src/main/java/com/alfian/kasir/MainActivity.kt`
  - Account note files no longer contain plaintext passwords and are stored in the app-specific folder instead of public Downloads.
  - Registration success dialog no longer displays the password.
  - Empty payment input now means exact payment (`totalAkhir`) matching the hint.
  - Bluetooth receipt prints `PEMBAYARAN: TIDAK DIINPUT` for unpaid/not-input transactions.
  - Replaced numeric typeface constants with `Typeface.BOLD/NORMAL`.
  - Added explicit Bluetooth connect permission guards in print threads and a safe printer label helper.
  - Replaced deprecated `BluetoothAdapter.getDefaultAdapter()` with `BluetoothManager` adapter lookup.
  - Replaced public `/sdcard/Kasir Universal` folders with app-specific storage folders.
  - Backup now creates a validated SQLite snapshot in the background, opens SAF `ACTION_CREATE_DOCUMENT`, writes the snapshot, and verifies SHA-256 by reading the result back.
  - Restore runs in the background, keeps database validation and rollback journal behavior, and stores the pre-restore safety snapshot in app-specific backup storage.
  - Report export, archive creation, SAF file copies, and PDF print preparation run in background threads with lifecycle-safe UI callbacks.
  - Operational-day start/end calculations delegate to `KasirCalculations`.

- `app/src/main/java/com/alfian/kasir/DatabaseHelper.kt`
  - Replaced API 31 `BigInteger.longValueExact()` with minSdk-compatible exact conversion through `KasirCalculations`.
  - Checkout discount/change validation delegates to `KasirCalculations`.
  - Retur discount allocation delegates to `KasirCalculations`.
  - Operational-day boundary calculations delegate to `KasirCalculations`.

- `app/src/main/java/com/alfian/kasir/AkunLokal.kt`
  - PBKDF2 hash creation delegates to `PasswordHash` while preserving algorithm selection and stored salt/hash format.

- `README.md`
  - Updated backup/storage security notes for SAF and app-specific folders.
  - License status remains undecided by the owner.

## Added

- `app/src/main/java/com/alfian/kasir/KasirCalculations.kt` — pure checkout, retur allocation, and operational-day calculations.
- `app/src/main/java/com/alfian/kasir/PasswordHash.kt` — PBKDF2 hash and constant-time comparison helper.
- `app/src/test/java/com/alfian/kasir/KasirCalculationsTest.kt` — 12 unit tests.
- `app/src/test/java/com/alfian/kasir/PasswordHashTest.kt` — 2 unit tests.
- `app/src/main/res/xml/data_extraction_rules.xml` — disables cloud backup/device transfer extraction for app data.
- `audit/regression-checks.sh` — static regression checks R01-R18.
- `audit/LICENSE_RECOMMENDATION.md` — license recommendation without adding a LICENSE file.
- `audit/*.md` — audit deliverables.
- `audit/backup-pre-remaining-20261206/` — pre-change backups for the remaining-issues mission.

## Removed

- No user-facing features removed.
- No database schema changes.
- Removed all-files storage access and direct public-folder backup/export writes.

## 2026-12-06 — Persistent login session

- Added `sesi_login_aktif` in private SharedPreferences. After successful registration/login, reopening the app enters Kasir directly without re-entering username/password; logout clears the session and returns to login.
- No password is stored for the session; only a boolean session flag is saved.
- Regression checks expanded with R17 for persistent-session code presence.
- Runtime phone test for persistent login remains BELUM DITES.

## 2026-12-06 — Forgot-password account reset

- Added login-screen `LUPA PASSWORD? RESET AKUN`. Reset clears only local account credentials (`akun_lokal`) and the persistent session flag; product, stock, transaction, and store-setting data remain in place.
- Password plaintext is still not written to the account note.
- Regression checks expanded with R18 for reset-account code presence.
- Runtime phone test for reset account remains BELUM DITES.

## 2026-12-06 — Version bump for reset visibility

- Bumped debug APK to versionCode 2 / versionName 1.0.1 after Alvvy reported the reset button was not visible, likely because the previous APKs all shared versionCode 1.
- Verified the reset string `LUPA PASSWORD? RESET AKUN` exists in the built APK dex.
