# BUILD REPORT — Kasir Universal

## Environment

- JDK: Temurin 17 (`~/workspace/tools/jdk-17`)
- Android SDK: `~/workspace/tools/android-sdk`
- Gradle wrapper: 8.9
- Android Gradle Plugin: 8.7.3
- Kotlin Android plugin: 2.0.21
- compileSdk: 34
- minSdk: 23
- targetSdk: 34
- Java/Kotlin target: 17

## Initial build failure from first audit

Command: `./gradlew :app:assembleDebug`

Failure root cause:

```text
Specified AAPT2 executable does not exist: /data/data/com.termux/files/usr/bin/aapt2
```

Cause: `gradle.properties` contained `android.aapt2FromMavenOverride=/data/data/com.termux/files/usr/bin/aapt2`.

Fix: removed the Termux-specific override.

## Remaining-issues final build

Command:

```bash
JAVA_HOME=$HOME/workspace/tools/jdk-17 \
ANDROID_HOME=$HOME/workspace/tools/android-sdk \
JAVA_TOOL_OPTIONS=-Djava.net.preferIPv4Stack=true \
GRADLE_OPTS=-Djava.net.preferIPv4Stack=true \
./gradlew clean :app:assembleDebug :app:testDebugUnitTest :app:lintDebug --no-daemon
```

Result: BUILD SUCCESSFUL.

Unit tests: 14 tests, 0 failures, 0 errors.

Regression checks:

```bash
bash audit/regression-checks.sh
```

Result: R01-R18 PASS.

## APK

- Path: `~/workspace/projects/Kasir-Universal-review/app/build/outputs/apk/debug/app-debug.apk`
- Copy: `~/workspace/your_files/Kasir-Universal-debug.apk`
- Size: 5,171,900 bytes
- SHA-256: `d03bf1487a77c925d18b93a86bc329bbd33c39ca964b7ceb477fd21bb17483a5`
- Package: `com.alfian.kasir`
- versionCode: 1
- versionName: 1.0
- minSdk: 23
- targetSdk: 34
- Signature: v1 true, v2 true, v3 false (debug signing)
- Zipalign: OK

## Lint classification

Lint result: 0 errors, 148 warnings.

| Warning | Count | Classification | Decision |
|---|---:|---|---|
| SetTextI18n | 144 | Maintainability / i18n | Remaining. UI is programmatic with manual ID/EN translation; full string-resource migration is a separate large change and was not forced in this hardening pass. |
| OldTargetApi | 1 | Compatibility | Remaining. compileSdk/targetSdk stay at 34 because AGP 8.7.3 + Kotlin 2.0.21 are stable there and targetSdk 35 behavior changes need physical-device testing. |
| IconLauncherShape | 1 | Resource / visual | Remaining low. Launcher PNG fills its square region; fixing requires icon asset redesign/padding and visual approval. |
| GradleDependency | 1 | Dependency freshness | Remaining. AndroidX Core KTX stays at 1.13.1 for compileSdk 34 compatibility; lint reports 1.19.1 as newer. |

Fixed in this pass: ScopedStorage, DataExtractionRules, and deprecated BluetoothAdapter warnings.

BUILD: PASS
