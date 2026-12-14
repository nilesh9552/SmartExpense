package com.smartexpense.utils;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.play.core.review.ReviewInfo;
import com.google.android.play.core.review.ReviewManager;
import com.google.android.play.core.review.ReviewManagerFactory;
import com.smartexpense.BuildConfig;
import com.smartexpense.R;

/**
 * Gently prompts satisfied users for a Play Store rating after 8+ saved transactions.
 */
public final class ReviewPromptHelper {

    private static final int MIN_TRANSACTIONS_FOR_REVIEW = 8;

    private ReviewPromptHelper() {
    }

    public static void maybePromptForReview(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        if (BuildConfig.ENABLE_SELF_UPDATE) {
            // Only show Play Store review flow on Play Store distribution builds
            return;
        }
        PreferenceManager prefs = new PreferenceManager(activity);
        if (prefs.hasPromptedReview() || prefs.getTransactionSavedCount() < MIN_TRANSACTIONS_FOR_REVIEW) {
            return;
        }
        prefs.setReviewPrompted(true);

        try {
            ReviewManager manager = ReviewManagerFactory.create(activity);
            manager.requestReviewFlow().addOnCompleteListener(task -> {
                if (task.isSuccessful() && !activity.isFinishing() && !activity.isDestroyed()) {
                    ReviewInfo reviewInfo = task.getResult();
                    manager.launchReviewFlow(activity, reviewInfo);
                } else {
                    showFallbackPlayPrompt(activity);
                }
            });
        } catch (Exception e) {
            showFallbackPlayPrompt(activity);
        }
    }

    private static void showFallbackPlayPrompt(Activity activity) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.rate_app_title)
                .setMessage(R.string.rate_app_message)
                .setPositiveButton(R.string.rate_now, (d, w) -> {
                    try {
                        activity.startActivity(new Intent(Intent.ACTION_VIEW,
                                Uri.parse("market://details?id=" + activity.getPackageName())));
                    } catch (Exception ex) {
                        try {
                            activity.startActivity(new Intent(Intent.ACTION_VIEW,
                                    Uri.parse("https://play.google.com/store/apps/details?id=" + activity.getPackageName())));
                        } catch (Exception ignored) {}
                    }
                })
                .setNegativeButton(R.string.update_later, null)
                .show();
    }
}
