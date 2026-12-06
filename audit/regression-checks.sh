#!/usr/bin/env bash
set -u
cd "$(dirname "$0")/.."
fail=0
check() {
  local id="$1" desc="$2" cmd="$3"
  if eval "$cmd" >/dev/null 2>&1; then
    echo "PASS $id $desc"
  else
    echo "FAIL $id $desc"
    fail=1
  fi
}
check R01 "gradle.properties tidak memaksa aapt2 Termux" "! grep -q 'aapt2FromMavenOverride=/data/data/com.termux' gradle.properties"
check R02 "manifest tidak punya literal \\n" "! grep -Fq '\\n        <activity' app/src/main/AndroidManifest.xml"
check R03 "allowBackup false" "grep -q 'android:allowBackup=\"false\"' app/src/main/AndroidManifest.xml"
check R04 "dataExtractionRules terpasang" "grep -q 'android:dataExtractionRules=\"@xml/data_extraction_rules\"' app/src/main/AndroidManifest.xml && test -f app/src/main/res/xml/data_extraction_rules.xml"
check R05 "catatan akun tidak menulis password plaintext" "! grep -q 'Password: \$password' app/src/main/java/com/alfian/kasir/MainActivity.kt"
check R06 "bayar kosong memakai totalAkhir" "grep -A2 'val bayar = if (teksBayar.isEmpty())' app/src/main/java/com/alfian/kasir/MainActivity.kt | grep -q 'totalAkhir'"
check R07 "tidak memakai BigInteger.longValueExact API31" "! grep -q 'longValueExact' app/src/main/java/com/alfian/kasir/DatabaseHelper.kt"
check R08 "tidak ada setTypeface numeric 1/0" "! grep -q 'setTypeface(null, 1)' app/src/main/java/com/alfian/kasir/MainActivity.kt && ! grep -q 'setTypeface(null, 0)' app/src/main/java/com/alfian/kasir/MainActivity.kt && grep -q 'Typeface.BOLD else android.graphics.Typeface.NORMAL' app/src/main/java/com/alfian/kasir/MainActivity.kt"
check R09 "guard BLUETOOTH_CONNECT eksplisit di thread cetak" "test \$(grep -c 'checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)' app/src/main/java/com/alfian/kasir/MainActivity.kt) -ge 2"
check R10 "tidak ada file secret ter-track" "test -z \"\$(git ls-files | grep -Ei '(^|/)(\\.env|.*\\.jks|.*\\.keystore|google-services\\.json|local\\.properties)$' || true)\""
check R11 "MANAGE_EXTERNAL_STORAGE dihapus" "! grep -q 'MANAGE_EXTERNAL_STORAGE' app/src/main/AndroidManifest.xml"
check R12 "tidak ada akses folder publik langsung" "! grep -q 'getExternalStorageDirectory\\|MediaStore.Downloads\\|ACTION_MANAGE' app/src/main/java/com/alfian/kasir/MainActivity.kt"
check R13 "backup/restore memakai SAF" "grep -q 'ACTION_CREATE_DOCUMENT' app/src/main/java/com/alfian/kasir/MainActivity.kt && grep -q 'ACTION_OPEN_DOCUMENT' app/src/main/java/com/alfian/kasir/MainActivity.kt && grep -q 'sha256Stream' app/src/main/java/com/alfian/kasir/MainActivity.kt"
check R14 "fullBackupContent false untuk Android lama" "grep -q 'android:fullBackupContent=\"false\"' app/src/main/AndroidManifest.xml"
check R15 "unit test kalkulasi dan password tersedia" "test -f app/src/test/java/com/alfian/kasir/KasirCalculationsTest.kt && test -f app/src/test/java/com/alfian/kasir/PasswordHashTest.kt"
check R16 "BluetoothAdapter deprecated diganti BluetoothManager" "! grep -q 'BluetoothAdapter.getDefaultAdapter' app/src/main/java/com/alfian/kasir/MainActivity.kt && grep -q 'BluetoothManager' app/src/main/java/com/alfian/kasir/MainActivity.kt"
check R17 "sesi login persisten tanpa menyimpan password" "grep -q 'sesi_login_aktif' app/src/main/java/com/alfian/kasir/MainActivity.kt && grep -q 'simpanSesiLogin(true)' app/src/main/java/com/alfian/kasir/MainActivity.kt && grep -q 'simpanSesiLogin(false)' app/src/main/java/com/alfian/kasir/MainActivity.kt"
check R18 "reset akun lupa password hanya menghapus kredensial" "grep -q 'fun resetAkun' app/src/main/java/com/alfian/kasir/AkunLokal.kt && grep -q 'LUPA PASSWORD? RESET AKUN' app/src/main/java/com/alfian/kasir/MainActivity.kt && grep -q 'akunLokal.resetAkun()' app/src/main/java/com/alfian/kasir/MainActivity.kt"
exit $fail
