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
const VALID_PURPOSES = new Set(['register', 'login', 'forgot_password']);
const VALID_OCCUPATIONS = new Set(['Salaried / Job', 'Business', 'Student', 'Self Employed', 'Other']);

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

async function sendOtpEmail(email, otp, purpose) {
  if (!mailer) {
    throw new Error('SMTP is not configured on the backend server. Set SMTP_HOST, SMTP_PORT, SMTP_USER, and SMTP_PASS.');
  }

  let subject = 'Smart Expense Verification Code';
  let actionLabel = 'complete your verification';
  if (purpose === 'register') {
    subject = 'Verify your Smart Expense account';
    actionLabel = 'complete your registration';
  } else if (purpose === 'login') {
    subject = 'Smart Expense Sign-In Verification Code';
    actionLabel = 'complete your sign in';
  } else if (purpose === 'forgot_password') {
    subject = 'Smart Expense Password Reset Code';
    actionLabel = 'reset your password';
  }

  const from = process.env.SMTP_FROM || `Smart Expense <${process.env.SMTP_USER}>`;
  const text = [
    `Your Smart Expense verification code to ${actionLabel} is: ${otp}`,
    '',
    'This code expires in 5 minutes. Never share this code with anyone.',
    '',
    'Smart Expense'
  ].join('\n');

  const html = `
    <div style="font-family: Arial, sans-serif; max-width: 480px; margin: 0 auto; padding: 24px; border: 1px solid #E2E8F0; border-radius: 12px;">
      <h2 style="color: #00875A; margin-top: 0;">Smart Expense</h2>
      <p style="color: #0F172A; font-size: 14px;">Use the verification code below to ${actionLabel}:</p>
      <div style="background: #F1F5F9; padding: 16px; text-align: center; border-radius: 8px; margin: 20px 0;">
        <span style="font-size: 28px; font-weight: bold; letter-spacing: 6px; color: #0F172A;">${otp}</span>
      </div>
      <p style="color: #64748B; font-size: 12px; margin-bottom: 0;">This code expires in 5 minutes. If you did not request this, you can safely ignore this email.</p>
    </div>
  `;

  await mailer.sendMail({ from, to: email, subject, text, html });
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
    if ((purpose === 'login' || purpose === 'forgot_password') && !existingUser) {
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

app.get('/health', (_req, res) => res.json({ status: 'ok', smtpConfigured: Boolean(mailer) }));

const port = process.env.PORT || 3000;
app.listen(port, () => {
  console.log(`Smart Expense Backend listening on port ${port} (SMTP: ${mailer ? 'configured' : 'not configured'})`);
});
