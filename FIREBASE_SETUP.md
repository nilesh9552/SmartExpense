# Firebase Setup & Cloud Configuration (Spark Plan - ₹0)

SmartExpense integrates **Firebase Authentication** (Email/Password + optional Google Sign-In), **Cloud Firestore**, **Firestore Security Rules**, and **Firebase Custom Claims** for Admin access. Everything runs on Firebase's free **Spark plan** without billing activation.

---

## 1. Firebase Project Creation

1. Open the [Firebase Console](https://console.firebase.google.com/).
2. Click **Add project** and name it (e.g., `smartexpense-app`).
3. Click **Create project**.

---

## 2. Register Android Application

1. In **Project Overview**, click the Android icon to add an app.
2. Enter the exact Android package name: `com.smartexpense`
3. Enter App nickname: `SmartExpense`.
4. (Optional for Google Sign-In) Extract SHA-1 from the release/debug keystore:
   ```bash
   keytool -list -v -keystore app/release.keystore -alias smartexpense -storepass smartexpense123
   ```
5. Download `google-services.json` and place it at:
   ```
   SmartExpense/app/google-services.json
   ```
   > Never commit `google-services.json` or service account keys to public repositories.

---

## 3. Enable Sign-In Providers in Firebase Authentication

1. Go to **Build > Authentication > Sign-in method**.
2. Enable **Email/Password** (Required for User Registration, Login, Forgot Password, and Admin Login).
3. (Optional) Enable **Google** if you also want Google Sign-In in Account & Cloud Sync.

---

## 4. Setup Cloud Firestore & Production Security Rules

1. Go to **Build > Firestore Database > Create database**.
2. Choose a location (e.g., `asia-south1`) and start in **Production mode**.
3. Open the **Rules** tab and paste the complete rules from [`firestore.rules`](./firestore.rules), then click **Publish**.
4. For the Admin Dashboard's `collectionGroup("expenses")` total aggregation query:
   - Firestore supports single collection-group reads out of the box when authorized by `match /{path=**}/expenses/{expenseId} { allow read: if isAdmin(); }`. If Firebase Console logs an index link on first admin query, click it once to auto-create the index (free on Spark plan).

---

## 5. Configure the First Admin Account (Secure Custom Claims)

Admin privileges are **never** controlled by a client-editable Firestore field. You must assign the `admin: true` Firebase Custom Claim using the Firebase Admin SDK:

1. In Firebase Console, go to **Authentication > Users** and create (or locate) your admin user email (e.g., `admin@smartexpense.com`).
2. Go to **Project Settings > Service Accounts > Generate new private key** and save the JSON key securely outside the repo.
3. Run the provided script:
   ```bash
   cd firebase-admin
   npm install
   export GOOGLE_APPLICATION_CREDENTIALS="/path/to/serviceAccountKey.json"
   node set-admin-claim.js admin@smartexpense.com
   ```
4. To enable Auth-level account disabling/enabling from the Admin Dashboard, run:
   ```bash
   node admin-backend-server.js
   ```
   and configure its URL in **Admin Dashboard > Backend URL** (e.g., `http://10.0.2.2:3000` on emulator).
