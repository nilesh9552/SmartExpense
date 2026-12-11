# SmartExpense Release Pre-Flight Checklist

Before publishing any release to the Google Play Store or distributing artifacts to users, complete every item in this checklist.

---

## 1. Codebase & Compilation
- [x] **Zero Compilation Errors**: Project compiles cleanly with Java 17 and AGP 8.4.2.
- [x] **No Mock Data in Production**: All activities and fragments observe real database data via `ExpenseViewModel` and `ExpenseRepository`.
- [x] **Target SDK Compliance**: `targetSdk = 34` and `compileSdk = 34` satisfying current Google Play requirements.
- [x] **Minimum SDK**: `minSdk = 26` (Android 8.0 Oreo), covering 95%+ of active Android devices worldwide.

---

## 2. Testing & Quality Assurance
- [x] **Unit Test Suite**: All 13 unit tests pass without failure:
  ```bash
  ./gradlew testDebugUnitTest
  ```
- [x] **Calculations Verified**:
  - Net Balance = Total Income - Total Expense
  - Daily Average spending accurately computes active elapsed days
  - Budget progress bar clamps correctly between 0% and 100%+
- [x] **Database Migration**: `MIGRATION_1_2` safely preserves existing user tables and creates new tables without data destruction.

---

## 3. Security & Privacy
- [x] **No Hardcoded Credentials**: Keystore passwords and sensitive secrets are not hardcoded in source control.
- [x] **Firestore Security Rules**: User subcollections strictly guarded by `request.auth.uid == userId`.
- [x] **Account & Data Deletion**: Full deletion workflow available in `AuthActivity` with remote and local wipe.
- [x] **Safe File Sharing**: All exports (PDF, CSV, Sheets) use `FileProvider` with scoped cache paths (`file_paths.xml`).
- [x] **Permissions Minimal**: Only `INTERNET`, `ACCESS_NETWORK_STATE`, and `POST_NOTIFICATIONS` requested. No dangerous storage or location permissions.

---

## 4. Build Artifacts & Optimization
- [x] **R8 / ProGuard Enabled**: Minification and dead-code stripping enabled (`minifyEnabled true`, `shrinkResources true`).
- [x] **Release APK Generated**:
  - Path: `app/build/outputs/apk/release/app-release.apk`
  - Size: ~4.0 MB
- [x] **Release AAB Generated**:
  - Path: `app/build/outputs/bundle/release/app-release.aab`
  - Size: ~6.1 MB
- [x] **Retain Mapping File**: Archive `app/build/outputs/mapping/release/mapping.txt` with your release tag to decode Play Console crash reports.

---

## 5. Google Play Console Setup
- [x] **App Name**: SmartExpense: Expense Tracker
- [x] **Category**: Finance
- [x] **Content Rating**: Everyone / 3+ (PEGI 3)
- [x] **Data Safety Form**:
  - Data collected: Financial info (user-entered expenses/incomes), User ID (if using Google Sign-in).
  - Data usage: App functionality and backup.
  - Ephemeral / Optional: User can use the app 100% offline without signing in.
  - Data deletion: App provides in-app account deletion.
- [x] **Privacy Policy URL**: Point to hosted copy of `PRIVACY_POLICY.md`.
