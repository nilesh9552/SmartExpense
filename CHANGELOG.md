# SmartExpense Changelog

All notable changes to the **SmartExpense** project are documented in this file.

---

## [1.0.0] - 2026-11-26

### Architectural Transformation & Upgrades
- **Room Persistence Migration**:
  - Replaced legacy `SQLiteOpenHelper` with Android Jetpack Room Database (`AppDatabase` v2).
  - Implemented safe non-destructive migration `MIGRATION_1_2` preserving existing user data.
  - Added Room entities: `Expense`, `Income`, `CategoryBudget`, `Category`, `PaymentMethod`, `RecurringTransaction`, `SyncQueueItem`.
  - Added Room DAOs: `ExpenseDao`, `IncomeDao`, `CategoryBudgetDao`, `CategoryDao`, `PaymentMethodDao`, `RecurringTransactionDao`, `SyncQueueDao`.
  - Configured automatic default database seeding for categories and payment methods on first launch.
- **Repository & MVVM Integration**:
  - Engineered unified `ExpenseRepository` managing dual financial streams (expenses and incomes).
  - Enhanced `ExpenseViewModel` with asynchronous LiveData queries, category spending breakdowns, monthly metrics, and net balance calculations.
- **Background Task Layer (WorkManager)**:
  - Implemented `RecurringTransactionWorker` scheduled every 12 hours to process recurring subscriptions, bills, and scheduled salaries.
  - Implemented `CloudSyncWorker` constrained to active network connectivity to process queued Firestore operations.

### New Features & Enhancements
- **Income Tracking**:
  - Created `AddEditIncomeActivity` and layout for recording earnings and salaries.
  - Implemented real-time Net Balance calculation on Dashboard (`Net Balance = Income - Expenses`).
- **Android Home-Screen Widget**:
  - Created `QuickExpenseWidgetProvider` displaying today's spending and monthly expenditure directly on the home screen.
  - Developed `QuickAddExpenseWidgetActivity` dialog for instant, one-tap expense logging without opening the full application.
- **Recurring Transactions Management**:
  - Created `RecurringTransactionsActivity` and dialog to configure daily, weekly, monthly, and yearly recurring transactions.
- **Offline Cloud Sync & Google Authentication**:
  - Implemented `AuthActivity` with Google Sign-In and session management.
  - Added `FirebaseSyncManager` enforcing user isolation under Firestore `/users/{userId}/...`.
  - Added full Account and Cloud Data deletion workflow adhering to Google Play Data Safety standards.
- **Export, Backup & Reporting**:
  - Built offline PDF financial statement generator using native Android `PdfDocument` and `Canvas` (`PdfReportHelper`).
  - Added CSV Export & RFC-4180 Import with validation and rollback (`CsvExportHelper`, `CsvImportHelper`).
  - Added Google Sheets backup helper (`GoogleSheetsBackupHelper`).
- **UI/UX Refinement (Unslop Design Standard)**:
  - Eliminated boilerplate greeting cards, emoji labels, and noisy gradients.
  - Adopted structured graphite layout hierarchy with subtle borders, status pills, and emerald accent palette.
  - Added quick-action shortcuts for `+ Expense` and `+ Income` on Dashboard.
  - Defaulted currency to Indian Rupee (INR `₹`) with multi-currency selector.

### Build & Release Engineering
- **R8 / ProGuard Optimization**:
  - Added comprehensive `proguard-rules.pro` keeping Room, Firebase, WorkManager, and model classes.
  - Enabled code minification and resource shrinking for release builds (`minifyEnabled true`, `shrinkResources true`).
- **Keystore & Signing**:
  - Created release signing configuration supporting environment variable overrides and local release keystore fallback.
- **Build Artifacts Verified**:
  - Generated debug APK (`app-debug.apk`, 11.1 MB).
  - Generated minified, signed release APK (`app-release.apk`, 4.0 MB).
  - Generated production Android App Bundle (`app-release.aab`, 6.1 MB).
- **Unit Testing**:
  - Built comprehensive JUnit 4 test suite with 13 unit tests across calculation math, date utilities, currency conversions, recurring intervals, and CSV parsing (`testDebugUnitTest` passing 100%).
- **Documentation**:
  - Authored comprehensive `README.md`, `ARCHITECTURE.md`, `DEPLOYMENT.md`, `FIREBASE_SETUP.md`, `GOOGLE_SHEETS_SETUP.md`, `RELEASE_CHECKLIST.md`, `PRIVACY_POLICY.md`, and `TERMS_OF_USE.md`.
