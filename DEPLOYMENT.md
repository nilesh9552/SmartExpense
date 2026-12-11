# SmartExpense Deployment & Build Guide

This document outlines the end-to-end instructions for building, signing, verifying, and publishing **SmartExpense**.

---

## 1. System Requirements

- **Operating System**: Linux, macOS, or Windows
- **JDK**: Java Development Kit 17 (OpenJDK 17 recommended)
- **Android SDK**: API Level 34 (`Android 14.0`)
- **Build Tools**: `34.0.0`
- **Gradle**: 8.6 (provided via `./gradlew`)
- **Android Gradle Plugin (AGP)**: 8.4.2

---

## 2. Environment Setup

Ensure `JAVA_HOME` points to JDK 17:
```bash
export JAVA_HOME=/path/to/jdk-17
export PATH=$JAVA_HOME/bin:$PATH
```

---

## 3. Build Commands

### 3.1 Run Unit Tests
```bash
./gradlew testDebugUnitTest
```
Runs the full suite of unit tests verifying financial math, currency formatting, CSV import/export, date projection, and budget logic.

### 3.2 Build Debug APK
```bash
./gradlew assembleDebug
```
- **Output Artifact**: `app/build/outputs/apk/debug/app-debug.apk`
- **Use Case**: Internal testing, rapid local iteration, emulator debugging.

### 3.3 Build Production Release APK (Signed & Minified)
```bash
./gradlew assembleRelease
```
- **Output Artifact**: `app/build/outputs/apk/release/app-release.apk`
- **Use Case**: Direct sideloading, Firebase App Distribution, QA verification on physical devices.

### 3.4 Build Production Android App Bundle (AAB)
```bash
./gradlew bundleRelease
```
- **Output Artifact**: `app/build/outputs/bundle/release/app-release.aab`
- **Use Case**: Upload to Google Play Console for Production or Internal Testing track.

---

## 4. Keystore & Signing Configuration

SmartExpense includes a local release keystore at `app/release.keystore` allowing zero-configuration release builds out of the box.

### Generating a New Production Keystore
To generate your own custom production key pair:
```bash
keytool -genkey -v \
  -keystore app/my-release.keystore \
  -alias my-key-alias \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

### Passing Keystore Credentials via Environment Variables
In your local environment or CI/CD workflow, set the following environment variables:

```bash
export SMARTEXPENSE_KEYSTORE_PATH="/path/to/my-release.keystore"
export SMARTEXPENSE_KEYSTORE_PASS="your_store_password"
export SMARTEXPENSE_KEY_ALIAS="my-key-alias"
export SMARTEXPENSE_KEY_PASS="your_key_password"
```

The `app/build.gradle` script automatically detects these variables and signs release artifacts accordingly.

---

## 5. Installing the Application via ADB

To install the built release APK on a connected Android device:
```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

To install the debug APK:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## 6. ProGuard / R8 Optimization Verification

The release build configuration has R8 minification and resource shrinking enabled:
- `minifyEnabled true`
- `shrinkResources true`

To inspect R8 mappings and optimization outputs after building:
- **Mapping file**: `app/build/outputs/mapping/release/mapping.txt`
- **Seeds file**: `app/build/outputs/mapping/release/seeds.txt`
- **Usage file**: `app/build/outputs/mapping/release/usage.txt`

Always retain `mapping.txt` for each published Google Play release to de-obfuscate crash stack traces in the Google Play Console.

---

## 7. Versioning Strategy

Update application versioning in `app/build.gradle`:
```groovy
defaultConfig {
    versionCode 1       // Monotonically increasing integer for each Play Store release
    versionName "1.0.0" // Semantic versioning (MAJOR.MINOR.PATCH)
}
```
