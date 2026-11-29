# Building the APK

This environment has no Android SDK, so no APK was produced here. This is the exact procedure on a
machine that has one, including the two fixes that are already known to be needed.

## Requirements

| Tool | Version | Note |
| --- | --- | --- |
| JDK | 17 or newer | The modules target JVM 17. |
| Android SDK | Platform 37, Build-Tools 37.x | `compileSdk = 37` (Android 17). |
| Gradle | 9.x (see step 2) | AGP 9.3.3 requires Gradle 9. |
| Kotlin | 2.4.21 | Supplied by the version catalogue. |

## Steps

### 1. Unwrap Gradle

`gradle/wrapper/gradle-wrapper.properties` is pinned to 8.14.3 with its SHA-256, but `gradlew` and
`gradle-wrapper.jar` are not in the repository (release downloads were blocked in the authoring
environment). With a local Gradle 9.9.2:

```bash
gradle wrapper --gradle-version 9.9.2 --distribution-type bin
./gradlew --version
```

Then update `gradle-wrapper.properties` to 9.9.2 **and replace the checksum** with the published
`gradle-9.9.2-bin.zip.sha256` from <https://services.gradle.org/distributions/>. Do not keep the 8.14.3
checksum with a 9.9.2 distribution URL.

### 2. Point at the SDK

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"
sdkmanager "platforms;android-37" "build-tools;37.0.0" "platform-tools"
```

If Build-Tools 37.0.0 is not published yet, install the highest available and set
`buildToolsVersion` in `app/build.gradle.kts` accordingly; AGP warns loudly if the platform is missing
rather than silently substituting one.

### 3. Compile and test

```bash
./gradlew :core:domain:test :core:i18n:test :core:data:test
./gradlew qualityGate          # ktlint + detekt + JVM tests + scripts/verify
```

Expect the first run to surface integration errors in the Android modules (they have never been
compiled). They are ordinary import/API mismatches; TRUTH.md lists the categories to look at first:
Glance APIs in `widgets/`, Room/KSP annotations in `core:data`, and Compose Material icons.

### 4. Assemble

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### 5. Release build

Create `keystore.properties` in the repository root (it is git-ignored):

```properties
storeFile=/absolute/path/dayflow-release.jks
storePassword=…
keyAlias=dayflow
keyPassword=…
```

Then add a signing config to `app/build.gradle.kts` reading those properties, and:

```bash
./gradlew :app:assembleRelease
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

No signing key is in this repository, and none should be.

### 6. Verify on a device

Run through `docs/QA_MATRIX.md`. The alarm, widget and tile behaviours cannot be verified without a
device; they are the reason that document exists.

## Common failures

| Symptom | Cause | Fix |
| --- | --- | --- |
| `Unsupported class file major version` | JDK older than 17 | Use JDK 17+. |
| `Plugin … requires Gradle 9` | Wrapper still 8.14.3 | Step 1. |
| `Failed to find target with hash string android-37` | Platform not installed | Step 2. |
| `Cannot find symbol` in `widgets/` | Glance API drift | Check the Glance version in the BOM against the calls in `WidgetCanvas.kt`. |
| KSP errors about `@Entity` | Room compiler version | Room version is pinned in `libs.versions.toml`; keep it aligned with Kotlin. |
