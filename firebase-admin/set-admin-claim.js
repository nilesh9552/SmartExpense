/**
 * Trusted server-side script to assign or revoke Firebase Admin Custom Claims.
 *
 * Usage:
 *   export GOOGLE_APPLICATION_CREDENTIALS=/path/to/serviceAccountKey.json
 *   node set-admin-claim.js admin@example.com
 *   node set-admin-claim.js admin@example.com --revoke
 */

const { initializeApp, cert, applicationDefault } = require('firebase-admin/app');
const { getAuth } = require('firebase-admin/auth');
const { getFirestore } = require('firebase-admin/firestore');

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

async function main() {
  const email = process.argv[2];
  const revoke = process.argv.includes('--revoke');

  if (!email) {
    console.error('Usage: node set-admin-claim.js <user-email> [--revoke]');
    process.exit(1);
  }

  try {
    const user = await auth.getUserByEmail(email.trim());
    const claims = revoke ? { admin: false } : { admin: true };

    await auth.setCustomUserClaims(user.uid, claims);
    // Revoke refresh tokens so the new claim takes effect on next token refresh
    await auth.revokeRefreshTokens(user.uid);

    console.log(`Success: ${revoke ? 'Revoked' : 'Granted'} admin custom claim for ${user.email} (UID: ${user.uid}).`);
    process.exit(0);
  } catch (err) {
    console.error('Failed to update custom claim:', err.message);
    process.exit(1);
  }
}

main();
