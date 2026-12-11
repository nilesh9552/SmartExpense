# Privacy Policy for SmartExpense

**Effective Date**: November 26, 2026  
**Last Updated**: November 26, 2026

SmartExpense ("we", "our", or "the application") is committed to protecting your privacy. This Privacy Policy describes how SmartExpense collects, uses, stores, and protects your information when you use our Android application.

---

## 1. Zero-Advertising & Strict ₹0 Business Model

SmartExpense does not contain advertisements, third-party trackers, commercial profiling tools, or marketing SDKs. We do not monetize your personal or financial data. We never sell, rent, or trade your financial transaction details to advertisers, data brokers, or credit reporting agencies.

---

## 2. Information We Collect and Process

### 2.1 Financial & Transaction Records (User-Provided)
When using the application, you may record:
- Expense and income titles, transaction amounts, timestamps, and dates.
- Category designations (e.g., Food, Transport, Salary).
- Payment method names (e.g., UPI, Cash, Card).
- Optional notes or text remarks.
- Monthly budget limits and category targets.

**Storage**: All financial transaction records are stored **locally on your device** in a private, sandboxed SQLite database using the Room Persistence Library.

### 2.2 Account Information (Optional Cloud Sync)
If you choose to enable cloud backup by signing in with Google:
- We receive your Google account identifier (UID), display name, and email address via Firebase Authentication.
- This information is strictly used to authenticate your session and partition your cloud synchronization partition.

---

## 3. How We Use Your Information

We process your data solely to provide and operate application functionality:
- Calculating daily, weekly, and monthly spending totals, net balances, and budget progress.
- Generating offline analytics charts and reports.
- Rendering home-screen app widgets.
- Triggering recurring transactions scheduled by you.
- Backing up and restoring records across your devices when cloud sync is explicitly enabled.

---

## 4. Cloud Synchronization & Data Security

- **Local-First**: The application is fully functional offline without signing in or enabling cloud sync.
- **Data in Transit**: When cloud sync is active, data transferred between your device and Google Cloud Firestore is encrypted in transit using industry-standard TLS/HTTPS protocols.
- **Data Isolation**: Cloud records are isolated to `/users/{userId}/...` subcollections. Firebase security rules restrict database access exclusively to your authenticated UID.

---

## 5. Android Permissions

SmartExpense requests only the minimum permissions necessary:
- `android.permission.INTERNET`: Used exclusively for Google Sign-In and Firestore synchronization when enabled.
- `android.permission.ACCESS_NETWORK_STATE`: Used by WorkManager to detect when an active network connection exists before synchronizing queued changes.
- `android.permission.POST_NOTIFICATIONS`: Used on Android 13+ to display budget warning alerts when monthly spending exceeds your designated threshold.

We do NOT request access to your contacts, SMS messages, precise location, camera, or external storage.

---

## 6. Data Retention & Deletion Rights

You retain 100% ownership of your data at all times.

### 6.1 In-App Account & Data Deletion
You can permanently delete your account and all associated records at any time:
1. Open **Settings > Account & Sync**.
2. Tap **Delete Account & Data**.
3. Confirm the deletion prompt.

Upon confirmation:
- All documents in your cloud Firestore partition are immediately erased.
- Your Firebase Authentication user account is deleted.
- All local database tables and preferences on your device are wiped clean.

### 6.2 Manual Data Clearing
You can clear all local application data at any time via your device's **Settings > Apps > SmartExpense > Storage > Clear Data**.

---

## 7. Children's Privacy

SmartExpense is a general-audience financial tracking utility and does not knowingly collect personal information from children under the age of 13.

---

## 8. Updates to this Policy

We may update this Privacy Policy periodically. Significant changes will be reflected in the application's changelog and release notes.

---

## 9. Contact Us

If you have questions or concerns regarding this Privacy Policy or your data privacy, contact the developer:
- **Project**: SmartExpense Open-Source Project
- **Support**: support@smartexpense.app
