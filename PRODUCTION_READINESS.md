# SmartExpense production readiness

## Current verification

The repository builds a debug APK, the local unit test task passes, and Android lint completes with zero errors. The current lint report still contains 259 warnings. No Firebase-connected device test or signed release build was run.

## Implemented in this pass

- All-Time analytics now uses Room aggregate queries and monthly chart buckets for ranges over 62 days, avoiding a full transaction list and a per-day in-memory timeline.
- Expense and income sync queue entries remain pending until Firestore acknowledges their writes or deletes. Sync also imports remote expense and income records, preferring the row with the newer `updatedAt` timestamp.
- Account deletion waits for the known user subcollections to be cleared before deleting the account.
- Google sign-in requests the Firebase web client ID generated from `google-services.json`; Firebase's Gradle plugin is applied only when that file exists.
- Release signing no longer has a built-in password. Local keystores and Firebase configuration are ignored by Git.
- CI runs unit tests and lint before building and uploading a debug APK artifact.

## Release blockers

1. **Firebase setup is missing.** Add the correct `app/google-services.json`, enable Google authentication, deploy restrictive Firestore security rules, and test sign-in, upload, pull, conflict handling, offline retries, and account deletion using a real Firebase project. The app currently does not propagate remote deletions to other devices and does not synchronize category, payment-method, or budget data in both directions.
2. **Account isolation needs a product decision and implementation.** The local ledger and sync queue are not partitioned by Firebase user. Signing in on a shared device can associate locally queued records with the currently signed-in account. Do not enable cloud sync for multiple accounts on one installation until ownership and migration behavior are enforced.
3. **Release signing credentials are missing.** Supply a private keystore and `SMARTEXPENSE_KEYSTORE_PATH`, `SMARTEXPENSE_KEYSTORE_PASS`, `SMARTEXPENSE_KEY_ALIAS`, and `SMARTEXPENSE_KEY_PASS` through a secure release environment. The ignored `app/release.keystore` file is retained locally and is not tracked; verify its provenance and rotate it if its password has ever been shared.
4. **Functional coverage is incomplete.** Income history, fully dynamic category/payment-method selection, the category-budget empty state, recurring transaction catch-up, and CSV/PDF edge cases need implementation review and automated or device tests. INR and other currency formatting also need locale/device verification.
5. **Release validation remains outstanding.** Run release lint/build with the production configuration, inspect the signed artifact, verify database upgrades from real prior-version databases, test on supported Android versions and small-memory devices, and address the existing lint warnings.

Until these items are resolved and tested, this code is not certified production-ready.
