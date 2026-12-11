# GitHub APK updates

## One-time GitHub Actions setup

Every push to `main` runs tests and lint, builds a debug APK artifact, then creates a signed release APK and GitHub Release. Keep `app/release.keystore`, `app/google-services.json`, and all passwords out of Git.

- `SMARTEXPENSE_KEYSTORE_BASE64`: base64 encoding of the existing `app/release.keystore`
- `SMARTEXPENSE_GOOGLE_SERVICES_JSON_BASE64`: base64 encoding of `app/google-services.json`
- `SMARTEXPENSE_KEYSTORE_PASS`
- `SMARTEXPENSE_KEY_ALIAS` (currently `smartexpense`)
- `SMARTEXPENSE_KEY_PASS`

On Linux, create each encoded value locally with `base64 -w 0 app/release.keystore` and `base64 -w 0 app/google-services.json`, then paste them directly into the matching repository Actions secrets. Do not put the output in a tracked file or commit it.

Before configuring Actions, compare the SHA-256 certificate fingerprint from the existing keystore with the certificate used by the currently distributed APK. The keystore alias can be inspected with:

```sh
keytool -list -v -keystore app/release.keystore -alias smartexpense
```

## Release behavior

Every push to `main` produces a unique increasing `versionCode` and a `1.0.<run number>` version name. GitHub Actions publishes `SmartExpense.apk`, `update.json`, and `sha256.txt` as the latest GitHub Release assets. The APK is also available as a 90-day Actions artifact.

SmartExpense checks for updates when opened and uses a daily background check to notify users when a newer release is available. Tapping the notification opens SmartExpense, which downloads the APK and checks its SHA-256 digest before opening Android's installer. Android still requires the user to approve installation; on Android 8 and later, the user may need to allow installs from SmartExpense in system settings. Notifications require the user to grant notification permission.
