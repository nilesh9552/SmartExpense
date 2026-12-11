# SmartExpense — Production Personal Expense Tracker & Financial Manager

SmartExpense is a complete, production-ready, offline-first personal financial management application for Android built strictly in **100% Java** with native Material Design 3 XML layouts.

Designed and engineered under a strict **₹0 operating and development budget**, SmartExpense leverages Android architecture components, Room persistence, WorkManager background processing, optional Firebase Cloud Firestore synchronization, and native Android home-screen widgets without relying on paid APIs, subscriptions, or proprietary third-party libraries.

---

## Key Highlights & Capabilities

- **100% Native Java & Material 3**: Built targeting Android SDK 34 (Android 14) with backward compatibility down to Android 8.0 (API level 26).
- **Strict ₹0 Budget**: Uses 100% free open-source tools and free-tier infrastructure. No paid third-party charts, no ad SDKs, no subscriptions.
- **Offline-First Room Persistence**: All operational data (Expenses, Incomes, Budgets, Categories, Payment Methods, Recurring Rules) persists in a local Room database (`AppDatabase` v2 with automated migration).
- **Dual Flow (Expenses & Incomes)**: Full tracking of incoming and outgoing financial flows with real-time Net Balance calculation.
- **Home-Screen App Widget**: `QuickExpenseWidgetProvider` displays Today's and Monthly spending directly on the user's home screen with an instant one-tap quick-add dialog (`QuickAddExpenseWidgetActivity`).
- **Recurring Transactions**: Automated scheduled recurring expenses and incomes managed by Android `WorkManager` (`RecurringTransactionWorker`).
- **Cloud Sync & Google Auth**: Optional cross-device synchronization with Firebase Firestore and Google Sign-In (`FirebaseSyncManager`, `CloudSyncWorker`), strictly isolated to `users/{userId}/...` paths with an offline queue.
- **Real-Data Visual Analytics**: Hardware-accelerated custom Canvas charts (`DonutPieChartView`, `BarChartView`) with zero external chart library overhead.
- **Data Export & Reporting**:
  - Offline A4 PDF report generation (`PdfReportHelper`) rendered using native Android `PdfDocument`.
  - CSV Export & Import with RFC-4180 parsing, validation, and safe Room insertion (`CsvExportHelper`, `CsvImportHelper`).
  - Google Sheets CSV synchronization helper (`GoogleSheetsBackupHelper`).
- **Account & Data Lifecycle**: Complete account and cloud data deletion workflow directly in-app, adhering to Google Play Data Safety policies.

---

## Application Architecture

SmartExpense follows the recommended Android Architecture Guide (MVVM pattern):

```
┌─────────────────────────────────────────────────────────────┐
│                       UI / Presentation                     │
│  MainActivity | DashboardFragment | HistoryFragment         │
│  AnalyticsFragment | SettingsFragment | QuickAddWidget      │
└──────────────────────────────┬──────────────────────────────┘
                               │ Observes LiveData
┌──────────────────────────────▼──────────────────────────────┐
│                    ViewModel Layer                          │
│                   ExpenseViewModel                          │
└──────────────────────────────┬──────────────────────────────┘
                               │ Calls Repository
┌──────────────────────────────▼──────────────────────────────┐
│                   Repository Layer                          │
│                  ExpenseRepository                          │
└───────────────┬─────────────────────────────┬───────────────┘
                │                             │
┌───────────────▼──────────────┐  ┌───────────▼───────────────┐
│       Local Persistence      │  │    Cloud Synchronization   │
│   Room Database (v2)         │  │   FirebaseSyncManager     │
│   - ExpenseDao               │  │   - Firestore (`users/uid`)│
│   - IncomeDao                │  │   - Offline Sync Queue    │
│   - CategoryBudgetDao        │  │   - Google Auth Session   │
│   - RecurringTransactionDao  │  └───────────────────────────┘
│   - SyncQueueDao             │
└──────────────────────────────┘
```

---

## Project Structure

```
SmartExpense/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/smartexpense/
│   │   │   │   ├── activities/             # Activities (MainActivity, AddEditExpense, AddEditIncome, AuthActivity, etc.)
│   │   │   │   ├── adapters/               # RecyclerView adapters (ExpenseAdapter, CategoryBudgetAdapter, etc.)
│   │   │   │   ├── data/
│   │   │   │   │   ├── dao/                # Room DAOs (ExpenseDao, IncomeDao, CategoryDao, SyncQueueDao, etc.)
│   │   │   │   │   ├── database/           # AppDatabase.java (Room v2 + MIGRATION_1_2)
│   │   │   │   │   ├── entity/             # Room Entities (Expense, Income, CategoryBudget, SyncQueueItem, etc.)
│   │   │   │   │   ├── model/              # Domain models, summaries, enums
│   │   │   │   │   └── repository/         # ExpenseRepository.java
│   │   │   │   ├── sync/                   # FirebaseSyncManager.java
│   │   │   │   ├── ui/views/               # Custom chart views (DonutPieChartView, BarChartView)
│   │   │   │   ├── utils/                  # DateUtils, CurrencyHelper, CsvExportHelper, PdfReportHelper, etc.
│   │   │   │   ├── viewmodel/              # ExpenseViewModel.java
│   │   │   │   ├── widgets/                # QuickExpenseWidgetProvider.java
│   │   │   │   ├── worker/                 # RecurringTransactionWorker.java, CloudSyncWorker.java
│   │   │   │   └── SmartExpenseApp.java    # Application class
│   │   │   ├── res/                        # Layouts, drawables, values, XML configs
│   │   │   └── AndroidManifest.xml
│   │   └── test/java/com/smartexpense/     # Comprehensive JUnit 4 unit tests
│   ├── build.gradle                        # App Gradle build script
│   ├── proguard-rules.pro                  # R8 ProGuard optimization & keep rules
│   └── release.keystore                    # Release signing keystore
├── gradle/wrapper/                         # Gradle 8.6 wrapper
├── build.gradle                            # Root project build script
├── ARCHITECTURE.md                         # Detailed architectural specifications
├── DEPLOYMENT.md                           # Build, signing, and release instructions
├── FIREBASE_SETUP.md                       # Firebase Auth and Firestore configuration guide
├── GOOGLE_SHEETS_SETUP.md                  # Google Sheets CSV backup guide
├── RELEASE_CHECKLIST.md                    # Pre-flight checklist for Google Play publishing
├── PRIVACY_POLICY.md                       # Data safety and privacy policy
├── TERMS_OF_USE.md                         # Application terms of service
└── CHANGELOG.md                            # Version history and upgrade log
```

---

## Build & Test Instructions

### Prerequisites
- JDK 17
- Android SDK 34 (build-tools `34.0.0` or higher)
- Gradle 8.6 (included via wrapper)

### Running Unit Tests
```bash
./gradlew testDebugUnitTest
```
Runs 13 unit tests covering financial calculations, budget evaluations, recurring date projections, currency conversions, and CSV formatting/sanitization.

### Building Debug APK
```bash
./gradlew assembleDebug
```
Output artifact: `app/build/outputs/apk/debug/app-debug.apk`

### Building Release APK (R8 Minified & Signed)
```bash
./gradlew assembleRelease
```
Output artifact: `app/build/outputs/apk/release/app-release.apk`

### Building Android App Bundle (AAB for Google Play)
```bash
./gradlew bundleRelease
```
Output artifact: `app/build/outputs/bundle/release/app-release.aab`

---

## Release Signing Configuration

By default, the release build signs with `app/release.keystore`. For CI/CD or production Play Store keys, customize via environment variables:

| Environment Variable | Description | Default |
|----------------------|-------------|---------|
| `SMARTEXPENSE_KEYSTORE_PATH` | Path to your `.keystore` or `.jks` file | `release.keystore` |
| `SMARTEXPENSE_KEYSTORE_PASS` | Keystore password | `smartexpense123` |
| `SMARTEXPENSE_KEY_ALIAS` | Key alias | `smartexpense` |
| `SMARTEXPENSE_KEY_PASS` | Key password | `smartexpense123` |

---

## Security & Privacy Highlights

- **User-Scoped Cloud Storage**: Firestore documents are strictly partitioned under `/users/{userId}/expenses/{id}` and `/users/{userId}/incomes/{id}`.
- **Zero External Tracking**: No third-party analytics or ad networks are bundled.
- **Local Control**: Complete local control with zero mandatory cloud registration.
- **Account Deletion**: Direct in-app option to purge all cloud records and local data in one step.

---

## License

This project is licensed under the Apache License, Version 2.0. See LICENSE for details.
