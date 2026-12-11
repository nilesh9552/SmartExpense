# SmartExpense Architecture Specification

This document details the architectural design, persistence models, data flows, and design principles of **SmartExpense**.

---

## 1. Architectural Philosophy

SmartExpense is designed around three fundamental principles:
1. **Offline-First Resilience**: All financial transactions, budgets, and user settings reside locally in a Room SQLite database. The application provides 100% of its feature set without requiring network access.
2. **Strict ₹0 Operating Budget**: The application uses only zero-cost, open-source, or free-tier infrastructure. Native Android APIs (`Canvas`, `PdfDocument`, `WorkManager`, `AppWidgetProvider`) are leveraged instead of heavy or paid third-party SDKs.
3. **Clean MVVM Separation**: Clear boundaries exist between UI Presentation, State Management (ViewModel), Domain Repository, Local Database (Room), and Cloud Sync (Firestore).

---

## 2. Layered Architecture Overview

```
┌─────────────────────────────────────────────────────────────┐
│                      Presentation Layer                     │
│  - MainActivity, AddEditExpenseActivity, AuthActivity       │
│  - AddEditIncomeActivity, RecurringTransactionsActivity     │
│  - DashboardFragment, HistoryFragment, AnalyticsFragment    │
│  - QuickExpenseWidgetProvider, QuickAddExpenseWidgetActivity│
└──────────────────────────────┬──────────────────────────────┘
                               │ Observes LiveData
┌──────────────────────────────▼──────────────────────────────┐
│                    ViewModel Layer                          │
│  - ExpenseViewModel                                         │
│    Exposes observable LiveData states for dashboard metrics,│
│    filtered lists, budget summaries, and category data.     │
└──────────────────────────────┬──────────────────────────────┘
                               │ Invokes business operations
┌──────────────────────────────▼──────────────────────────────┐
│                   Repository Layer                          │
│  - ExpenseRepository                                        │
│    Single source of truth aggregating Room DAOs and         │
│    enqueuing offline mutation actions for Firestore.        │
└───────────────┬─────────────────────────────┬───────────────┘
                │                             │
┌───────────────▼──────────────┐  ┌───────────▼───────────────┐
│     Local Data Layer (Room)  │  │  Sync & Background Layer  │
│  - AppDatabase (v2)          │  │  - FirebaseSyncManager    │
│  - ExpenseDao, IncomeDao     │  │  - CloudSyncWorker        │
│  - CategoryBudgetDao         │  │  - RecurringTransWorker   │
│  - CategoryDao, PayMethodDao │  │  - WorkManager Scheduler  │
│  - RecurringTransactionDao   │  └───────────────────────────┘
│  - SyncQueueDao              │
└──────────────────────────────┘
```

---

## 3. Data Storage & Schema Design

### 3.1 Room Database (`AppDatabase.java`)
The local database is version 2 and includes safe backward compatibility from raw SQLite v1 via `MIGRATION_1_2`.

#### Entities
1. **`Expense` (`expenses`)**:
   - `id` (INTEGER, Primary Key, Auto-increment)
   - `title` (TEXT, Not Null, Indexed)
   - `amount` (REAL, Not Null)
   - `category` (TEXT, Not Null, Indexed)
   - `paymentMethod` (TEXT, Not Null)
   - `date` (INTEGER, Not Null, Indexed)
   - `notes` (TEXT)
   - `createdAt` (INTEGER, Not Null)
   - `updatedAt` (INTEGER, Not Null)

2. **`Income` (`incomes`)**:
   - `id` (INTEGER, Primary Key, Auto-increment)
   - `title` (TEXT, Not Null, Indexed)
   - `amount` (REAL, Not Null)
   - `category` (TEXT, Not Null, Indexed)
   - `paymentMethod` (TEXT, Not Null)
   - `date` (INTEGER, Not Null, Indexed)
   - `notes` (TEXT)
   - `createdAt` (INTEGER, Not Null)
   - `updatedAt` (INTEGER, Not Null)

3. **`CategoryBudget` (`category_budgets`)**:
   - `id` (INTEGER, Primary Key, Auto-increment)
   - `category` (TEXT, Not Null, Unique Index)
   - `budgetLimit` (REAL, Not Null)
   - `monthYear` (TEXT, Not Null)

4. **`Category` (`categories`)**:
   - `id` (INTEGER, Primary Key, Auto-increment)
   - `name` (TEXT, Not Null, Unique Index)
   - `type` (TEXT, Not Null: "EXPENSE" or "INCOME")
   - `iconResName` (TEXT)
   - `colorHex` (TEXT)
   - `isCustom` (INTEGER)

5. **`PaymentMethod` (`payment_methods`)**:
   - `id` (INTEGER, Primary Key, Auto-increment)
   - `name` (TEXT, Not Null, Unique Index)
   - `iconResName` (TEXT)
   - `isCustom` (INTEGER)

6. **`RecurringTransaction` (`recurring_transactions`)**:
   - `id` (INTEGER, Primary Key, Auto-increment)
   - `title` (TEXT, Not Null)
   - `amount` (REAL, Not Null)
   - `category` (TEXT, Not Null)
   - `paymentMethod` (TEXT, Not Null)
   - `type` (TEXT, Not Null: "EXPENSE" or "INCOME")
   - `frequency` (TEXT, Not Null: "DAILY", "WEEKLY", "MONTHLY", "YEARLY")
   - `startDate` (INTEGER, Not Null)
   - `nextExecutionDate` (INTEGER, Not Null, Indexed)
   - `isActive` (INTEGER, Not Null)

7. **`SyncQueueItem` (`sync_queue`)**:
   - `id` (INTEGER, Primary Key, Auto-increment)
   - `entityType` (TEXT, Not Null: "EXPENSE", "INCOME")
   - `operation` (TEXT, Not Null: "UPSERT", "DELETE")
   - `entityId` (INTEGER, Not Null)
   - `payloadJson` (TEXT, Not Null)
   - `timestamp` (INTEGER, Not Null)
   - `retryCount` (INTEGER, Not Null)

---

## 4. SQLite to Room Migration (`MIGRATION_1_2`)

To ensure existing users do not lose their stored data, `MIGRATION_1_2` executes in SQLite:
1. Retains existing `expenses` and `category_budgets` columns unchanged.
2. Creates new tables (`incomes`, `categories`, `payment_methods`, `recurring_transactions`, `sync_queue`).
3. Creates required database indices (`index_expenses_date`, `index_expenses_category`, `index_incomes_date`, etc.).
4. Runs Room database integrity validation.

---

## 5. Background Task Architecture (WorkManager)

All scheduled and asynchronous background operations use Android Jetpack `WorkManager`:

### 5.1 Recurring Transactions (`RecurringTransactionWorker.java`)
- **Cadence**: Periodic work scheduled every 12 hours via `WorkManager`.
- **Execution Logic**:
  - Queries `recurring_transactions` where `isActive = 1` and `nextExecutionDate <= System.currentTimeMillis()`.
  - For each due rule, inserts a new `Expense` or `Income` record.
  - Updates `nextExecutionDate` according to the rule frequency (Daily +1d, Weekly +7d, Monthly +1m, Yearly +1y).
  - Enqueues the generated transaction into `sync_queue`.

### 5.2 Offline Cloud Sync Worker (`CloudSyncWorker.java`)
- **Constraints**: Requires `NetworkType.CONNECTED`.
- **Execution Logic**:
  - Checks if user is authenticated with Firebase Auth.
  - Reads pending items in `sync_queue`.
  - Transmits updates to Firestore under user-scoped paths.
  - Deletes processed items upon confirmed Firestore commit.

---

## 6. Cloud Synchronization & Privacy Isolation

- **Firebase Authentication**: Google Sign-In with credential linking.
- **Firestore Path Hierarchy**:
  ```
  firestore/
  └── users/
      └── {userId}/
          ├── expenses/
          │   └── {expenseId}
          └── incomes/
              └── {incomeId}
  ```
- **Security Rule Enforcement**: Users can strictly read, write, update, and delete only their own document subtree (`request.auth.uid == userId`).
- **Account Deletion Protocol**: When the user requests account deletion in `AuthActivity`:
  1. All cloud records in `/users/{userId}/...` are purged in batch.
  2. The Firebase Auth user profile is deleted via `user.delete()`.
  3. The local `AppDatabase` tables and SharedPreferences are completely wiped.

---

## 7. App Widget Architecture

SmartExpense features a native Android home-screen widget:
- **`QuickExpenseWidgetProvider`**: Subclasses `AppWidgetProvider`. Updates widget RemoteViews with current day and month spending metrics from `ExpenseRepository`.
- **`QuickAddExpenseWidgetActivity`**: A lightweight dialog-styled Activity (`Theme.MaterialComponents.DayNight.Dialog`) launched immediately when the user taps `+ Add Expense` on the widget. Enables instant expense entry without loading the main application UI.

---

## 8. Export & Reporting Architecture

- **PDF Generation (`PdfReportHelper.java`)**:
  - Uses native Android `android.graphics.pdf.PdfDocument` and `android.graphics.Canvas`.
  - Computes A4 dimensions (595 x 842 points at 72 DPI).
  - Renders document header, financial summary cards, categorized totals, and recent transaction tables with pagination.
  - Outputs file to app cache and provides access via `FileProvider`.
- **CSV Handling (`CsvExportHelper.java`, `CsvImportHelper.java`)**:
  - Strict RFC-4180 escaping and quoting.
  - Safe transactional import into Room with error rollback.
- **Google Sheets Integration (`GoogleSheetsBackupHelper.java`)**:
  - Generates structured CSV with stable IDs and standard columns.
  - Fires an Intent to open directly in Google Sheets or cloud storage.
