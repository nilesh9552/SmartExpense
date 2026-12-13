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
