package com.smartexpense.utils;

import android.app.Activity;
import android.content.Intent;
import android.text.InputType;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.smartexpense.R;
import com.smartexpense.activities.LoginActivity;
import com.smartexpense.repositories.ExpenseRepository;
import com.smartexpense.sync.FirebaseSyncManager;

/**
 * Shared confirmation, password re-authentication fallback, and cleanup flow for account deletion.
 */
public final class AccountDeletionHelper {

    private AccountDeletionHelper() {
    }

    public static void confirmAndDelete(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;

        FirebaseSyncManager syncManager = FirebaseSyncManager.getInstance(activity);
        if (!syncManager.isUserSignedIn()) {
            Toast.makeText(activity, "Please sign in first to delete your cloud account.", Toast.LENGTH_SHORT).show();
            return;
        }

        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.delete_account_title)
                .setMessage(R.string.delete_account_confirm)
                .setPositiveButton(R.string.action_delete_everything, (dialog, which) -> executeDeletion(activity))
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    private static void executeDeletion(Activity activity) {
        if (activity.isFinishing() || activity.isDestroyed()) return;

        ProgressBar progressBar = new ProgressBar(activity);
        int pad = (int) (24 * activity.getResources().getDisplayMetrics().density);
        progressBar.setPadding(pad, pad, pad, pad);

        AlertDialog progressDialog = new MaterialAlertDialogBuilder(activity)
                .setTitle("Deleting Account")
                .setMessage("Removing your cloud records and account…")
                .setView(progressBar)
                .setCancelable(false)
                .show();

        FirebaseSyncManager syncManager = FirebaseSyncManager.getInstance(activity);
        syncManager.deleteUserAccount(new FirebaseSyncManager.DeleteAccountCallback() {
            @Override
            public void onSuccess() {
                if (progressDialog.isShowing()) progressDialog.dismiss();
                ExpenseRepository.getInstance(activity).clearLocalSessionOnLogout(() -> {
                    if (activity.isFinishing() || activity.isDestroyed()) return;
                    Toast.makeText(activity, R.string.msg_account_deleted, Toast.LENGTH_LONG).show();
                    Intent intent = new Intent(activity, LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    activity.startActivity(intent);
                    activity.finish();
                });
            }

            @Override
            public void onRequiresRecentLogin() {
                if (progressDialog.isShowing()) progressDialog.dismiss();
                promptPasswordAndRetry(activity);
            }

            @Override
            public void onError(String message) {
                if (progressDialog.isShowing()) progressDialog.dismiss();
                if (activity.isFinishing() || activity.isDestroyed()) return;
                new MaterialAlertDialogBuilder(activity)
                        .setTitle("Deletion Failed")
                        .setMessage(message + "\n\nYou can also request deletion online at:\n"
                                + PreferenceManager.DEFAULT_BACKEND_URL + "/delete-account")
                        .setPositiveButton(R.string.dialog_close, null)
                        .show();
            }
        });
    }

    private static void promptPasswordAndRetry(Activity activity) {
        if (activity.isFinishing() || activity.isDestroyed()) return;

        TextInputLayout til = new TextInputLayout(activity);
        til.setHint("Current Password");
        til.setEndIconMode(TextInputLayout.END_ICON_PASSWORD_TOGGLE);
        int pad = (int) (20 * activity.getResources().getDisplayMetrics().density);
        til.setPadding(pad, pad / 2, pad, 0);

        TextInputEditText etPassword = new TextInputEditText(activity);
        etPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        etPassword.setSingleLine(true);
        til.addView(etPassword);

        new MaterialAlertDialogBuilder(activity)
                .setTitle("Confirm Your Password")
                .setMessage("For your security, enter your password to permanently delete your account.")
                .setView(til)
                .setPositiveButton(R.string.action_delete_everything, (d, w) -> {
                    String pass = etPassword.getText() != null ? etPassword.getText().toString() : "";
                    if (pass.isEmpty()) {
                        Toast.makeText(activity, R.string.error_password_required, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    FirebaseSyncManager.getInstance(activity).reauthenticateWithPassword(pass, new FirebaseSyncManager.SimpleCallback() {
                        @Override
                        public void onSuccess(String message) {
                            executeDeletion(activity);
                        }

                        @Override
                        public void onError(String message) {
                            Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }
}
