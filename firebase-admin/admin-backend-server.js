/**
 * Trusted Backend Server for Smart Expense.
 *
 * Provides:
 * 1. Email OTP Verification for Registration, Login, and Forgot Password
 *    (cryptographic 6-digit OTPs, salted SHA-256 hashes in Firestore, Nodemailer SMTP).
 * 2. Admin User Status Management (enable/disable accounts via Firebase Admin SDK).
 *
 * Environment Variables:
 *   GOOGLE_APPLICATION_CREDENTIALS=/path/to/serviceAccountKey.json
 *   PORT=3000
 *   SMTP_HOST=smtp.gmail.com
 *   SMTP_PORT=587
 *   SMTP_USER=your-email@gmail.com
 *   SMTP_PASS=your-16-char-app-password
 *   SMTP_FROM="Smart Expense <your-email@gmail.com>"
 */
require('dotenv').config();
const crypto = require('crypto');
const express = require('express');
const { initializeApp, cert, applicationDefault } = require('firebase-admin/app');
const { getAuth } = require('firebase-admin/auth');
const { getFirestore } = require('firebase-admin/firestore');
const nodemailer = require('nodemailer');

if (process.env.FIREBASE_SERVICE_ACCOUNT_JSON) {
  const serviceAccount = JSON.parse(process.env.FIREBASE_SERVICE_ACCOUNT_JSON);
  initializeApp({
    credential: cert(serviceAccount)
  });
} else if (process.env.GOOGLE_APPLICATION_CREDENTIALS) {
  initializeApp({
    credential: applicationDefault()
  });
} else {
  // Cloud Run uses its attached service account through ADC.
  initializeApp({ credential: applicationDefault() });
}

const auth = getAuth();
const firestore = getFirestore();
const app = express();
app.use(express.json());

const OTP_COLLECTION = 'otp_verifications';
const OTP_EXPIRY_MS = 5 * 60 * 1000; // 5 minutes
const OTP_COOLDOWN_MS = 30 * 1000;   // 30 seconds
const MAX_OTP_ATTEMPTS = 5;
const VALID_PURPOSES = new Set(['register', 'login', 'forgot_password', 'delete_account']);
const VALID_OCCUPATIONS = new Set(['Salaried / Job', 'Business', 'Student', 'Self Employed', 'Other']);
const SUPPORT_EMAIL = process.env.SUPPORT_EMAIL || 'njagtap872@gmail.com';

function createMailer() {
  const host = process.env.SMTP_HOST;
  const port = Number(process.env.SMTP_PORT || 587);
  const user = process.env.SMTP_USER;
  const pass = process.env.SMTP_PASS;

  if (!host || !user || !pass) {
    return null;
  }

  return nodemailer.createTransport({
    host,
    port,
    secure: port === 465,
    requireTLS: port === 587,
    auth: { user, pass }
  });
}

const mailer = createMailer();

function normalizeEmail(email) {
  return String(email || '').trim().toLowerCase();
}

function isValidEmail(email) {
  return /^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/.test(email);
}

function otpDocId(email, purpose) {
  return crypto.createHash('sha256').update(`${purpose}:${email}`).digest('hex');
}

function hashOtp(otp, salt, email, purpose) {
  return crypto.createHash('sha256').update(`${salt}:${purpose}:${email}:${otp}`).digest('hex');
}

function timingSafeEqualHex(a, b) {
  const bufA = Buffer.from(String(a), 'hex');
  const bufB = Buffer.from(String(b), 'hex');
  if (bufA.length !== bufB.length) return false;
  return crypto.timingSafeEqual(bufA, bufB);
}

function resolveSenderIdentity() {
  const smtpUser = String(process.env.SMTP_USER || '').trim();
  const rawFrom = String(process.env.SMTP_FROM || '').trim();
  if (!rawFrom) {
    return { from: { name: 'Smart Expense', address: smtpUser }, email: smtpUser };
  }
  const bracketMatch = rawFrom.match(/<([^>]+)>/);
  if (bracketMatch) {
    return { from: rawFrom, email: bracketMatch[1].trim() };
  }
  return { from: { name: 'Smart Expense', address: rawFrom }, email: rawFrom };
}

async function sendOtpEmail(email, otp, purpose) {
  if (!mailer) {
    throw new Error('SMTP is not configured on the backend server. Set SMTP_HOST, SMTP_PORT, SMTP_USER, and SMTP_PASS.');
  }

  let subject = 'Smart Expense: One-time confirmation code';
  let heading = 'Email Confirmation';
  let actionLabel = 'complete your request';
  if (purpose === 'register') {
    subject = 'Smart Expense: Confirm your email address';
    heading = 'Welcome to Smart Expense';
    actionLabel = 'finish creating your account';
  } else if (purpose === 'login') {
    subject = 'Smart Expense: Sign-in confirmation code';
    heading = 'Sign-In Confirmation';
    actionLabel = 'confirm your sign in';
  } else if (purpose === 'forgot_password') {
    subject = 'Smart Expense: Password reset code';
    heading = 'Password Reset Request';
    actionLabel = 'reset your password';
  } else if (purpose === 'delete_account') {
    subject = 'Smart Expense: Account deletion confirmation code';
    heading = 'Account Deletion Request';
    actionLabel = 'permanently delete your Smart Expense account and cloud data';
  }

  const sender = resolveSenderIdentity();
  const smtpUser = String(process.env.SMTP_USER || '').trim();

  const text = [
    'Hello,',
    '',
    `Please use the following 6-digit code to ${actionLabel} on Smart Expense:`,
    '',
    `Code: ${otp}`,
    '',
    'This code is valid for 5 minutes. If you did not ask for this code, please ignore this message and your account will remain unchanged.',
    '',
    'Regards,',
    'Smart Expense Support'
  ].join('\n');

  const html = [
    '<!DOCTYPE html>',
    '<html lang="en">',
    '<head>',
    '<meta charset="UTF-8">',
    '<meta name="viewport" content="width=device-width, initial-scale=1.0">',
    `<title>${subject}</title>`,
    '</head>',
    '<body style="margin:0;padding:24px;background-color:#F8FAFC;font-family:-apple-system,BlinkMacSystemFont,Segoe UI,Roboto,Arial,sans-serif;color:#0F172A;">',
    '<table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="max-width:520px;margin:0 auto;background-color:#FFFFFF;border:1px solid #E2E8F0;border-radius:10px;">',
    '<tr><td style="padding:28px 28px 20px 28px;">',
    `<p style="margin:0 0 6px 0;font-size:13px;font-weight:600;color:#00875A;">Smart Expense</p>`,
    `<h1 style="margin:0 0 14px 0;font-size:20px;line-height:1.3;color:#0F172A;">${heading}</h1>`,
    '<p style="margin:0 0 12px 0;font-size:14px;line-height:1.6;color:#334155;">Hello,</p>',
    `<p style="margin:0 0 18px 0;font-size:14px;line-height:1.6;color:#334155;">Please enter the following 6-digit one-time code in the Smart Expense app to ${actionLabel}:</p>`,
    `<div style="margin:18px 0;padding:14px 18px;background-color:#F1F5F9;border-radius:8px;text-align:center;">`,
    `<span style="font-size:26px;font-weight:700;letter-spacing:4px;color:#0F172A;font-family:monospace;">${otp}</span>`,
    '</div>',
    '<p style="margin:0 0 10px 0;font-size:13px;line-height:1.6;color:#475569;">This code stays valid for 5 minutes.</p>',
    '<p style="margin:0 0 18px 0;font-size:13px;line-height:1.6;color:#64748B;">If you did not request this email, no further action is needed and you can safely disregard this message.</p>',
    '<hr style="border:none;border-top:1px solid #E2E8F0;margin:18px 0;">',
    '<p style="margin:0;font-size:12px;color:#64748B;">Regards,<br>Smart Expense App</p>',
    '</td></tr>',
    '</table>',
    '</body>',
    '</html>'
  ].join('\n');

  await mailer.sendMail({
    from: sender.from,
    to: email,
    replyTo: sender.email || smtpUser,
    envelope: smtpUser ? { from: smtpUser, to: email } : undefined,
    headers: {
      'X-Auto-Response-Suppress': 'OOF, AutoReply'
    },
    subject,
    text,
    html
  });
}

async function verifyStoredOtp(email, otp, purpose) {
  const docRef = firestore.collection(OTP_COLLECTION).doc(otpDocId(email, purpose));
  const snapshot = await docRef.get();

  if (!snapshot.exists) {
    return { ok: false, status: 400, error: 'No active verification code found. Request a new OTP.' };
  }

  const data = snapshot.data();
  const now = Date.now();

  if (now > Number(data.expiresAt || 0)) {
    await docRef.delete();
    return { ok: false, status: 400, error: 'Verification code has expired. Request a new OTP.' };
  }

  const attempts = Number(data.attempts || 0);
  if (attempts >= MAX_OTP_ATTEMPTS) {
    await docRef.delete();
    return { ok: false, status: 429, error: 'Too many invalid attempts. Request a new OTP.' };
  }

  const expectedHash = hashOtp(otp, data.salt, email, purpose);
  if (!timingSafeEqualHex(expectedHash, data.otpHash)) {
    await docRef.update({ attempts: attempts + 1 });
    return { ok: false, status: 400, error: 'Invalid verification code.' };
  }

  await docRef.delete();
  return { ok: true };
}

// ==================== EMAIL OTP AUTH ENDPOINTS ====================

app.post('/api/auth/send-otp', async (req, res) => {
  const email = normalizeEmail(req.body?.email);
  const purpose = String(req.body?.purpose || '').trim();

  if (!isValidEmail(email)) {
    return res.status(400).json({ error: 'Enter a valid email address.' });
  }
  if (!VALID_PURPOSES.has(purpose)) {
    return res.status(400).json({ error: 'Invalid OTP purpose.' });
  }

  try {
    // Purpose-specific Firebase Auth validation
    let existingUser = null;
    try {
      existingUser = await auth.getUserByEmail(email);
    } catch (err) {
      if (err.code !== 'auth/user-not-found') {
        throw err;
      }
    }

    if (purpose === 'register' && existingUser) {
      return res.status(409).json({ error: 'An account with this email address already exists.' });
    }
    if ((purpose === 'login' || purpose === 'forgot_password' || purpose === 'delete_account') && !existingUser) {
      return res.status(404).json({ error: 'No account found with this email address.' });
    }
    if (existingUser && existingUser.disabled && purpose === 'login') {
      return res.status(403).json({ error: 'This account has been disabled by an administrator.' });
    }

    const docRef = firestore.collection(OTP_COLLECTION).doc(otpDocId(email, purpose));
    const existingOtp = await docRef.get();
    const now = Date.now();
    if (existingOtp.exists) {
      const lastSent = Number(existingOtp.data().sentAt || 0);
      if (now - lastSent < OTP_COOLDOWN_MS) {
        const waitSec = Math.ceil((OTP_COOLDOWN_MS - (now - lastSent)) / 1000);
        return res.status(429).json({ error: `Please wait ${waitSec}s before requesting another OTP.` });
      }
    }

    const otp = String(crypto.randomInt(100000, 1000000));
    const salt = crypto.randomBytes(16).toString('hex');
    const otpHash = hashOtp(otp, salt, email, purpose);

    await docRef.set({
      email,
      purpose,
      salt,
      otpHash,
      sentAt: now,
      expiresAt: now + OTP_EXPIRY_MS,
      attempts: 0
    });

    try {
      await sendOtpEmail(email, otp, purpose);
    } catch (mailErr) {
      await docRef.delete();
      return res.status(500).json({ error: 'Failed to send OTP email: ' + mailErr.message });
    }

    return res.json({ success: true, message: `Verification code sent to ${email}` });
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

app.post('/api/auth/verify-otp', async (req, res) => {
  const email = normalizeEmail(req.body?.email);
  const otp = String(req.body?.otp || '').trim();
  const purpose = String(req.body?.purpose || '').trim();

  if (!isValidEmail(email) || !/^\d{6}$/.test(otp) || !VALID_PURPOSES.has(purpose)) {
    return res.status(400).json({ error: 'Valid email, 6-digit OTP, and purpose are required.' });
  }

  try {
    const check = await verifyStoredOtp(email, otp, purpose);
    if (!check.ok) {
      return res.status(check.status).json({ error: check.error });
    }

    if (purpose === 'login') {
      const user = await auth.getUserByEmail(email);
      if (!user.emailVerified) {
        await auth.updateUser(user.uid, { emailVerified: true });
      }
    }

    return res.json({ success: true, verified: true });
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

app.post('/api/auth/register-with-otp', async (req, res) => {
  const email = normalizeEmail(req.body?.email);
  const otp = String(req.body?.otp || '').trim();
  const password = String(req.body?.password || '');
  const fullName = String(req.body?.fullName || '').trim();
  const mobileNumber = String(req.body?.mobileNumber || '').trim();
  const occupation = String(req.body?.occupation || 'Other').trim();
  const monthlyIncome = Number(req.body?.monthlyIncome);
  const monthlyBudget = Number(req.body?.monthlyBudget);

  if (!isValidEmail(email) || !/^\d{6}$/.test(otp)) {
    return res.status(400).json({ error: 'Valid email and 6-digit OTP are required.' });
  }
  if (fullName.length < 2) {
    return res.status(400).json({ error: 'Full name must be at least 2 characters.' });
  }
  if (password.length < 6) {
    return res.status(400).json({ error: 'Password must be at least 6 characters.' });
  }
  if (!Number.isFinite(monthlyIncome) || monthlyIncome < 0 || !Number.isFinite(monthlyBudget) || monthlyBudget < 0) {
    return res.status(400).json({ error: 'Monthly income and budget must be non-negative numbers.' });
  }
  const safeOccupation = VALID_OCCUPATIONS.has(occupation) ? occupation : 'Other';

  try {
    const check = await verifyStoredOtp(email, otp, 'register');
    if (!check.ok) {
      return res.status(check.status).json({ error: check.error });
    }

    const userRecord = await auth.createUser({
      email,
      password,
      displayName: fullName,
      emailVerified: true
    });

    const now = Date.now();
    const profile = {
      uid: userRecord.uid,
      fullName,
      email,
      mobileNumber,
      monthlyIncome,
      monthlyBudget,
      occupation: safeOccupation,
      role: 'user',
      accountStatus: 'active',
      emailVerified: true,
      createdAt: now,
      updatedAt: now,
      lastActiveAt: now
    };

    await firestore.collection('users').doc(userRecord.uid).set(profile);

    return res.json({ success: true, uid: userRecord.uid, profile });
  } catch (err) {
    if (err.code === 'auth/email-already-exists') {
      return res.status(409).json({ error: 'An account with this email address already exists.' });
    }
    return res.status(500).json({ error: err.message });
  }
});

app.post('/api/auth/reset-password-with-otp', async (req, res) => {
  const email = normalizeEmail(req.body?.email);
  const otp = String(req.body?.otp || '').trim();
  const newPassword = String(req.body?.newPassword || '');

  if (!isValidEmail(email) || !/^\d{6}$/.test(otp)) {
    return res.status(400).json({ error: 'Valid email and 6-digit OTP are required.' });
  }
  if (newPassword.length < 6) {
    return res.status(400).json({ error: 'New password must be at least 6 characters.' });
  }

  try {
    const check = await verifyStoredOtp(email, otp, 'forgot_password');
    if (!check.ok) {
      return res.status(check.status).json({ error: check.error });
    }

    const userRecord = await auth.getUserByEmail(email);
    await auth.updateUser(userRecord.uid, {
      password: newPassword,
      emailVerified: true
    });
    await auth.revokeRefreshTokens(userRecord.uid);

    return res.json({ success: true, message: 'Password updated successfully.' });
  } catch (err) {
    if (err.code === 'auth/user-not-found') {
      return res.status(404).json({ error: 'No account found with this email address.' });
    }
    return res.status(500).json({ error: err.message });
  }
});

// ==================== ADMIN ENDPOINTS ====================

async function requireAdminAuth(req, res, next) {
  const authHeader = req.headers.authorization || '';
  if (!authHeader.startsWith('Bearer ')) {
    return res.status(401).json({ error: 'Missing Bearer token' });
  }
  const idToken = authHeader.substring('Bearer '.length).trim();
  try {
    const decoded = await auth.verifyIdToken(idToken, true);
    if (decoded.admin !== true) {
      return res.status(403).json({ error: 'Forbidden: admin custom claim required' });
    }
    req.adminUser = decoded;
    return next();
  } catch (err) {
    return res.status(401).json({ error: 'Invalid or expired token: ' + err.message });
  }
}

app.post('/api/admin/user-status', requireAdminAuth, async (req, res) => {
  const { uid, disabled } = req.body || {};
  if (!uid || typeof uid !== 'string' || typeof disabled !== 'boolean') {
    return res.status(400).json({ error: 'Body must contain { uid: string, disabled: boolean }' });
  }

  if (uid === req.adminUser.uid && disabled) {
    return res.status(400).json({ error: 'Admins cannot disable their own account' });
  }

  try {
    await auth.updateUser(uid, { disabled });
    if (disabled) {
      await auth.revokeRefreshTokens(uid);
    }

    await firestore.collection('users').doc(uid).set(
      {
        accountStatus: disabled ? 'disabled' : 'active',
        updatedAt: Date.now()
      },
      { merge: true }
    );

    return res.json({
      success: true,
      uid,
      accountStatus: disabled ? 'disabled' : 'active'
    });
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

async function permanentlyDeleteUserAccount(uid) {
  const userDoc = firestore.collection('users').doc(uid);
  await firestore.recursiveDelete(userDoc);
  await auth.deleteUser(uid);
}

app.post('/api/auth/delete-account-with-otp', async (req, res) => {
  const email = normalizeEmail(req.body?.email);
  const otp = String(req.body?.otp || '').trim();

  if (!isValidEmail(email) || !/^\d{6}$/.test(otp)) {
    return res.status(400).json({ error: 'Valid email and 6-digit OTP are required.' });
  }

  try {
    const check = await verifyStoredOtp(email, otp, 'delete_account');
    if (!check.ok) {
      return res.status(check.status).json({ error: check.error });
    }

    const userRecord = await auth.getUserByEmail(email);
    await permanentlyDeleteUserAccount(userRecord.uid);
    return res.json({ success: true, message: 'Your Smart Expense account and all cloud data have been permanently deleted.' });
  } catch (err) {
    if (err.code === 'auth/user-not-found') {
      return res.status(404).json({ error: 'No account found with this email address.' });
    }
    return res.status(500).json({ error: err.message });
  }
});

app.post('/api/auth/delete-self', async (req, res) => {
  const authHeader = req.headers.authorization || '';
  if (!authHeader.startsWith('Bearer ')) {
    return res.status(401).json({ error: 'Missing Bearer token' });
  }
  const idToken = authHeader.substring('Bearer '.length).trim();
  try {
    const decoded = await auth.verifyIdToken(idToken, true);
    await permanentlyDeleteUserAccount(decoded.uid);
    return res.json({ success: true, message: 'Account and all cloud data deleted.' });
  } catch (err) {
    return res.status(401).json({ error: 'Unable to verify session: ' + err.message });
  }
});

function renderLegalPage(title, subtitle, bodyHtml) {
  return `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>${title} - Smart Expense</title>
  <style>
    body { margin: 0; padding: 24px 16px; background: #F8FAFC; color: #0F172A; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Arial, sans-serif; line-height: 1.65; }
    .wrap { max-width: 760px; margin: 0 auto; background: #FFFFFF; border: 1px solid #E2E8F0; border-radius: 16px; padding: 28px; box-shadow: 0 1px 4px rgba(15,23,42,0.04); }
    .brand { color: #00875A; font-weight: 700; font-size: 14px; margin: 0 0 6px 0; }
    h1 { margin: 0 0 6px 0; font-size: 26px; }
    .sub { color: #64748B; font-size: 13px; margin: 0 0 24px 0; }
    h2 { font-size: 17px; margin: 22px 0 8px 0; color: #0F172A; }
    p, li { font-size: 14px; color: #334155; }
    ul { padding-left: 20px; }
    .nav { margin-top: 28px; padding-top: 16px; border-top: 1px solid #E2E8F0; font-size: 13px; color: #64748B; }
    .nav a { color: #00875A; text-decoration: none; margin-right: 16px; font-weight: 600; }
    .card { background: #F1F5F9; border-radius: 10px; padding: 16px; margin: 16px 0; }
    input { width: 100%; box-sizing: border-box; padding: 11px 12px; border: 1px solid #CBD5E1; border-radius: 8px; font-size: 14px; margin: 6px 0 12px 0; }
    button { background: #00875A; color: #fff; border: 0; border-radius: 8px; padding: 11px 18px; font-size: 14px; font-weight: 600; cursor: pointer; }
    button.danger { background: #DC2626; }
    button:disabled { opacity: 0.6; cursor: not-allowed; }
    .msg { margin-top: 12px; font-size: 14px; font-weight: 500; }
  </style>
</head>
<body>
  <div class="wrap">
    <p class="brand">Smart Expense &bull; Personal Finance Manager</p>
    <h1>${title}</h1>
    <p class="sub">${subtitle}</p>
    ${bodyHtml}
    <div class="nav">
      <a href="/privacy-policy">Privacy Policy</a>
      <a href="/terms">Terms of Service</a>
      <a href="/delete-account">Delete Account</a>
      <span>Contact: ${SUPPORT_EMAIL}</span>
    </div>
  </div>
</body>
</html>`;
}

app.get('/privacy-policy', (_req, res) => {
  res.type('html').send(renderLegalPage(
    'Privacy Policy',
    'Last updated: December 14, 2026 &bull; Developer: Nilesh Jagtap',
    `
    <p>Smart Expense ("we", "our", or "the App") respects your privacy and is committed to protecting your personal and financial records. This Privacy Policy explains what information is collected, how it is used, and how you can delete your data at any time.</p>
    <h2>1. Information We Collect</h2>
    <ul>
      <li><strong>Account Information:</strong> Full name, email address, optional mobile number, occupation category, monthly income, and monthly budget entered during registration or profile updates.</li>
      <li><strong>Financial Records You Enter:</strong> Expense entries, income entries, category budgets, payment method labels, dates, and optional notes created by you inside the App.</li>
      <li><strong>Diagnostics &amp; App Performance:</strong> Basic app analytics and authentication/sync diagnostics processed via Google Firebase (Firebase Authentication, Cloud Firestore, and Firebase Analytics).</li>
    </ul>
    <h2>2. How We Store &amp; Use Your Data</h2>
    <ul>
      <li>Your financial ledger works offline-first using local on-device storage (SQLite / Room) and synchronizes securely over HTTPS/TLS to your isolated Google Cloud Firestore path (<code>users/{uid}</code>).</li>
      <li>Your data is used solely to display your personal budgets, history, analytics, CSV/PDF exports, and account security (such as Email OTP verification during registration and password resets).</li>
      <li>We do <strong>not</strong> sell your personal or financial data, and we do <strong>not</strong> run third-party advertising SDKs.</li>
    </ul>
    <h2>3. Data Security</h2>
    <p>All network communication uses HTTPS encryption in transit. Access to cloud records is strictly enforced server-side through Firebase Authentication and Firestore Security Rules so users can only access their own data.</p>
    <h2>4. Data Retention &amp; Account Deletion</h2>
    <p>We retain your account data only while your account remains active. You can permanently delete your account and all cloud records at any time directly inside the App (<strong>Settings &rarr; Account &amp; Cloud &rarr; Delete Account &amp; Data</strong>) or via our <a href="/delete-account">Web Account Deletion page</a>.</p>
    <h2>5. Children's Privacy</h2>
    <p>Smart Expense is not directed to children under the age of 13, and we do not knowingly collect personal information from children under 13.</p>
    <h2>6. Contact Us</h2>
    <p>For privacy questions or support requests, contact Nilesh Jagtap at <a href="mailto:${SUPPORT_EMAIL}">${SUPPORT_EMAIL}</a>.</p>
    `
  ));
});

app.get('/terms', (_req, res) => {
  res.type('html').send(renderLegalPage(
    'Terms of Service',
    'Last updated: December 14, 2026 &bull; Developer: Nilesh Jagtap',
    `
    <p>By downloading or using Smart Expense, you agree to these Terms of Service.</p>
    <h2>1. Intended Use</h2>
    <p>Smart Expense is a personal expense and income tracking utility intended for informational and personal budgeting purposes only. It does not provide financial, tax, investment, or legal advice.</p>
    <h2>2. User Accounts &amp; Responsibility</h2>
    <p>You are responsible for maintaining the confidentiality of your login credentials and for verifying the accuracy of financial records, budgets, and exported reports.</p>
    <h2>3. Availability &amp; Backups</h2>
    <p>You may export your data anytime in CSV or PDF format from Settings. While we strive for reliable cloud synchronization through Firebase, you are encouraged to keep periodic exports of important records.</p>
    <h2>4. Account Termination</h2>
    <p>You may stop using the App and delete your account at any time from Settings or at <a href="/delete-account">/delete-account</a>. Accounts suspected of abuse or unauthorized access attempts may be disabled by an administrator.</p>
    <h2>5. Contact</h2>
    <p>Support inquiries: <a href="mailto:${SUPPORT_EMAIL}">${SUPPORT_EMAIL}</a>.</p>
    `
  ));
});

app.get('/delete-account', (_req, res) => {
  res.type('html').send(renderLegalPage(
    'Delete Account & Data',
    'Google Play Data Safety &bull; Smart Expense',
    `
    <p>You can permanently delete your Smart Expense account and all associated cloud data (profile, expenses, incomes, and category budgets) using either option below.</p>
    <div class="card">
      <strong>Option 1: Delete Inside the App</strong>
      <p style="margin-bottom:0;">Open <strong>Smart Expense</strong> &rarr; go to <strong>Settings</strong> &rarr; tap <strong>Delete Account &amp; Data</strong> &rarr; confirm deletion.</p>
    </div>
    <div class="card">
      <strong>Option 2: Request Web Deletion via Email OTP</strong>
      <p>If you uninstalled the app, enter your registered email address below. We will send a 6-digit confirmation code before permanently deleting your account and cloud records.</p>
      <label for="email">Registered Email Address</label>
      <input id="email" type="email" placeholder="you@example.com" />
      <button id="sendBtn" type="button">Send Deletion OTP</button>
      <div id="otpStep" style="display:none;margin-top:16px;">
        <label for="otp">6-Digit OTP Code</label>
        <input id="otp" type="text" maxlength="6" placeholder="123456" />
        <button id="deleteBtn" class="danger" type="button">Permanently Delete Account &amp; Data</button>
      </div>
      <div id="statusMsg" class="msg"></div>
    </div>
    <p><strong>What gets deleted immediately:</strong> Your Firebase Authentication account, user profile, all synced expenses, incomes, and category budgets in Cloud Firestore. Local data stored only on an uninstalled device is already removed when you uninstall the app.</p>
    <script>
      const sendBtn = document.getElementById('sendBtn');
      const deleteBtn = document.getElementById('deleteBtn');
      const otpStep = document.getElementById('otpStep');
      const statusMsg = document.getElementById('statusMsg');
      const emailEl = document.getElementById('email');
      const otpEl = document.getElementById('otp');

      function setMsg(text, isErr) {
        statusMsg.textContent = text;
        statusMsg.style.color = isErr ? '#DC2626' : '#00875A';
      }

      sendBtn.addEventListener('click', async () => {
        const email = emailEl.value.trim();
        if (!email) return setMsg('Please enter your registered email address.', true);
        sendBtn.disabled = true;
        setMsg('Sending verification code...', false);
        try {
          const r = await fetch('/api/auth/send-otp', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ email, purpose: 'delete_account' })
          });
          const data = await r.json();
          if (!r.ok) throw new Error(data.error || 'Failed to send OTP');
          otpStep.style.display = 'block';
          setMsg('Verification code sent to ' + email + '. Check your inbox.', false);
        } catch (e) {
          setMsg(e.message, true);
        } finally {
          sendBtn.disabled = false;
        }
      });

      deleteBtn.addEventListener('click', async () => {
        const email = emailEl.value.trim();
        const otp = otpEl.value.trim();
        if (!/^\\d{6}$/.test(otp)) return setMsg('Enter the 6-digit OTP code.', true);
        if (!confirm('This will permanently delete your Smart Expense account and all cloud records. Continue?')) return;
        deleteBtn.disabled = true;
        setMsg('Deleting account and cloud data...', false);
        try {
          const r = await fetch('/api/auth/delete-account-with-otp', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ email, otp })
          });
          const data = await r.json();
          if (!r.ok) throw new Error(data.error || 'Account deletion failed');
          otpStep.style.display = 'none';
          setMsg(data.message || 'Account permanently deleted.', false);
        } catch (e) {
          setMsg(e.message, true);
        } finally {
          deleteBtn.disabled = false;
        }
      });
    </script>
    `
  ));
});

app.get('/', (_req, res) => res.redirect('/privacy-policy'));

app.get('/health', (_req, res) => res.json({ status: 'ok', smtpConfigured: Boolean(mailer) }));

const port = process.env.PORT || 3000;
app.listen(port, () => {
  console.log(`Smart Expense Backend listening on port ${port} (SMTP: ${mailer ? 'configured' : 'not configured'})`);
});
