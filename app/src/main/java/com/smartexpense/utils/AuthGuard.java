package com.smartexpense.utils;

import android.app.Activity;
import android.content.Intent;
import com.smartexpense.activities.LoginActivity;
import com.smartexpense.sync.FirebaseSyncManager;

/**
 * Guards protected user screens against unauthenticated access.
 */
public final class AuthGuard {

    private AuthGuard() {
    }

    /**
     * Ensures the caller has an active authenticated Firebase session.
     * Redirects to LoginActivity and finishes the calling Activity if unauthenticated.
     *
     * @return true if authenticated, false if redirected.
     */
    public static boolean requireAuthenticatedUser(Activity activity) {
        FirebaseSyncManager syncManager = FirebaseSyncManager.getInstance(activity);
        PreferenceManager prefManager = new PreferenceManager(activity);
        String uid = syncManager.getCurrentUserId();
        if (!syncManager.isUserSignedIn() || !prefManager.isOtpVerifiedForUser(uid)) {
            Intent intent = new Intent(activity, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            activity.startActivity(intent);
            activity.finish();
            return false;
        }
        return true;
    }
}
