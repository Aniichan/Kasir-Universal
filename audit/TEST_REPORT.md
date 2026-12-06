# TEST REPORT — Kasir Universal

Environment: Linux workspace, Temurin JDK 17, Android SDK platform 34/35 tools, Gradle wrapper 8.9, AGP 8.7.3, Kotlin 2.0.21.
Physical Android device, camera, and Bluetooth thermal printer: not available in this environment.

| Test ID | Feature | Scenario | Expected result | Actual result | Status | Evidence |
|---|---|---|---|---|---|---|
| T01 | Build | Clean debug build after remaining-issue fixes | APK generated | BUILD SUCCESSFUL | PASS | `/tmp/kasir-remaining-build2.log` |
| T02 | Unit tests | `:app:testDebugUnitTest` | Tests run and pass | 14 tests, 0 failures, 0 errors | PASS | `app/build/test-results/testDebugUnitTest/` |
| T03 | Lint | `:app:lintDebug` | No lint errors | 0 errors, 148 warnings | PASS | `app/build/reports/lint-results-debug.html` |
| T04 | Regression static checks | `bash audit/regression-checks.sh` | R01-R18 pass | R01-R18 PASS | PASS | Regression script output |
| T05 | APK packaging | aapt badging, apksigner, zipalign | Package/signature/alignment valid | com.alfian.kasir, v1/v2 true, ZIPALIGN_OK | PASS | Final APK inspection |
| T06 | Authentication runtime | Register/login/restart on device | Login works | No device available | BLOCKED | Code inspection + password unit tests |
| T07 | Database runtime | Checkout/retur/migration on device | Data persists correctly | No device/emulator available | BLOCKED | Calculation unit tests + code inspection |
| T08 | Barcode scanner | Camera scan CODE_128/ALL_FORMATS | Product found | No camera/device | BLOCKED | ML Kit code inspection |
| T09 | Bluetooth printer | Print 58mm/80mm receipt | Receipt printed | No printer/device | BLOCKED | Code inspection + lint guard |
| T10 | UI lifecycle | Rotation/background/foreground on device | No crash/state loss | No device available | BLOCKED | Lifecycle-safe UI callbacks added; device test still needed |
| T11 | Security secret scan | Current files + Git history | No committed secrets | No secret patterns/files found | PASS | Security scan output |
| T12 | Install APK | Install debug APK on Android device | Install succeeds | No device available | BLOCKED | APK packaging verified only |

## Unit test coverage added

- Checkout exact payment, overpayment change, not-input payment legacy behavior, underpayment rejection.
- Nominal discount calculation and discount-above-subtotal rejection.
- Retur discount allocation partial and full return.
- Operational-day boundaries before reset, at reset, end of day, and next reset.
- PBKDF2 password hash correct-password and wrong-password verification.

Database persistence, migrations, scanner, Bluetooth, SAF picker behavior, and backup/restore on a real Android storage provider remain device tests.

## Statistics

- PASS: 6
- FAIL: 0
- BLOCKED: 6

TESTS: PARTIAL
