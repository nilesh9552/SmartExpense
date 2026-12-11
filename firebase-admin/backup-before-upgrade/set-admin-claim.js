/**
 * Trusted server-side script to assign or revoke Firebase Admin Custom Claims.
 *
 * Usage:
 *   export GOOGLE_APPLICATION_CREDENTIALS=/path/to/serviceAccountKey.json
 *   node set-admin-claim.js admin@example.com
 *   node set-admin-claim.js admin@example.com --revoke
 */

const admin = require('firebase-admin');

if (process.env.FIREBASE_SERVICE_ACCOUNT_JSON) {
  const serviceAccount = JSON.parse(process.env.FIREBASE_SERVICE_ACCOUNT_JSON);
  admin.initializeApp({
    credential: admin.credential.cert(serviceAccount)
  });
} else if (process.env.GOOGLE_APPLICATION_CREDENTIALS) {
  admin.initializeApp({
    credential: admin.credential.applicationDefault()
  });
} else {
  console.error('Error: Set FIREBASE_SERVICE_ACCOUNT_JSON or GOOGLE_APPLICATION_CREDENTIALS.');
  process.exit(1);
}

async function main() {
  const email = process.argv[2];
  const revoke = process.argv.includes('--revoke');

  if (!email) {
    console.error('Usage: node set-admin-claim.js <user-email> [--revoke]');
    process.exit(1);
  }

  try {
    const user = await admin.auth().getUserByEmail(email.trim());
    const claims = revoke ? { admin: false } : { admin: true };

    await admin.auth().setCustomUserClaims(user.uid, claims);
    // Revoke refresh tokens so the new claim takes effect on next token refresh
    await admin.auth().revokeRefreshTokens(user.uid);

    console.log(`Success: ${revoke ? 'Revoked' : 'Granted'} admin custom claim for ${user.email} (UID: ${user.uid}).`);
    process.exit(0);
  } catch (err) {
    console.error('Failed to update custom claim:', err.message);
    process.exit(1);
  }
}

main();
