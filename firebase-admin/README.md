# Smart Expense — Firebase Admin & Email OTP Backend

This folder contains trusted server-side Node.js utilities using `firebase-admin` and `nodemailer` (100% free with Firebase Spark plan when run locally or on any free-tier Node host).

It powers:
1. **Email OTP Verification** for **Registration**, **Login**, and **Forgot Password** (`/api/auth/send-otp`, `/api/auth/verify-otp`, `/api/auth/register-with-otp`, `/api/auth/reset-password-with-otp`).
2. **Admin Custom Claims** (`set-admin-claim.js`) and **Admin Account Disable/Enable** (`/api/admin/user-status`).

## 1. Prerequisites
1. Go to **Firebase Console > Project Settings > Service Accounts**.
2. Click **Generate new private key** and save the file securely **outside** git (e.g. `~/secrets/smartexpense-service-account.json`).
3. Install dependencies:
   ```bash
   cd firebase-admin
   npm install
   ```

## 2. Configure Free Email SMTP (for 6-Digit OTP Emails)
Using a Gmail account with an App Password (free):
1. Enable 2-Step Verification on your Google Account.
2. Create an **App Password** under Google Account > Security > App passwords.
3. Export the SMTP variables before starting the server:
   ```bash
   export GOOGLE_APPLICATION_CREDENTIALS="$HOME/secrets/smartexpense-service-account.json"
   export PORT=3000
   export SMTP_HOST="smtp.gmail.com"
   export SMTP_PORT=587
   export SMTP_USER="your-email@gmail.com"
   export SMTP_PASS="your-16-char-app-password"
   export SMTP_FROM="Smart Expense <your-email@gmail.com>"
   npm start
   ```
   On Android Emulator, the app uses `http://10.0.2.2:3000` by default. On a physical phone over Wi-Fi, tap **Backend Server URL** on the Login screen and enter `http://<YOUR_PC_LAN_IP>:3000` (for debug builds) or your HTTPS URL.

## 3. Configure the First Admin Account
1. In Firebase Console (**Authentication > Users**), create a user with Email/Password (e.g., `admin@smartexpense.com`) or register normally in the app.
2. Assign the `admin: true` Firebase Custom Claim using the trusted script:
   ```bash
   export GOOGLE_APPLICATION_CREDENTIALS="$HOME/secrets/smartexpense-service-account.json"
   node set-admin-claim.js admin@smartexpense.com
   ```
3. Now sign in on the Android app via **Admin Portal** using `admin@smartexpense.com`.
