# Google Play Store Launch Guide — Smart Expense

## 1. Play Store Build Artifacts
Smart Expense uses two distribution product flavors in `app/build.gradle`:
- **`playstore` flavor** (`bundlePlaystoreRelease` / `assemblePlaystoreRelease`):
  - **No `REQUEST_INSTALL_PACKAGES` permission** (strictly required by Google Play policy).
  - Self-update APK downloader (`UpdateManager` / `UpdateNotificationWorker`) is disabled (`BuildConfig.ENABLE_SELF_UPDATE = false`).
  - Targets Android 15 (`targetSdk 35`, `minSdk 26`).
- **`github` flavor** (`assembleGithubRelease`):
  - Used for GitHub Releases direct APK distribution with in-app updates.

Build the Play Store Android App Bundle locally:
```bash
./gradlew bundlePlaystoreRelease
```
Or download the CI-signed `.aab` artifact **`SmartExpense-playstore-aab-<run_number>`** from GitHub Actions after pushing to `main`.

## 2. Live URLs for Google Play Console
Enter these hosted HTTPS URLs in Play Console (**App content**):
- **Privacy Policy URL:**
  `https://smart-expense-backend-1085680823356.asia-south1.run.app/privacy-policy`
- **Account Deletion URL (Data Safety):**
  `https://smart-expense-backend-1085680823356.asia-south1.run.app/delete-account`
- **Terms of Service URL:**
  `https://smart-expense-backend-1085680823356.asia-south1.run.app/terms`
- **Developer Support Email:**
  `njagtap872@gmail.com`

## 3. Google Play Data Safety Form Answers
- **Does your app collect or share any of the required user data types?** Yes (Account info, financial entries, app analytics).
- **Is all user data collected encrypted in transit?** Yes (HTTPS/TLS).
- **Do you provide a way for users to request that their data be deleted?** Yes:
  - In-app: **Settings → Account & Cloud → Delete Account**
  - Web URL: `https://smart-expense-backend-1085680823356.asia-south1.run.app/delete-account`
- **Data types collected:**
  - Personal info: Name, Email address, Phone number (optional) — *App functionality, Account management*.
  - Financial info: User-entered expenses, incomes, budgets — *App functionality*.
  - App activity / App info & performance: Basic Firebase Analytics & diagnostics — *Analytics*.
- **Data sold or shared for ads:** No.

## 4. Important Firebase Console Step After Uploading AAB
When you enroll in **Google Play App Signing**:
1. Open **Play Console → Test and release / Setup → App integrity → App signing**.
2. Copy the **App signing key certificate SHA-1 and SHA-256**.
3. Open **Firebase Console → Project Settings → Android App (`com.smartexpense`) → Add fingerprint** and paste both fingerprints.
4. Give Play Console reviewers a test user email/password (or allow registering with email OTP) under **App content → App access**.
