package com.smartexpense.utils;

import android.content.Context;
import android.widget.Toast;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.smartexpense.R;

/**
 * Shared dialog used by Admin Login and Admin Dashboard to configure or reset the backend URL.
 */
public final class BackendUrlDialog {

    private BackendUrlDialog() {
    }

    public static void show(Context context) {
        PreferenceManager prefManager = new PreferenceManager(context);

        TextInputLayout til = new TextInputLayout(context);
        til.setHint("Backend Server URL");
        int pad = (int) (20 * context.getResources().getDisplayMetrics().density);
        til.setPadding(pad, pad / 2, pad, 0);

        TextInputEditText et = new TextInputEditText(context);
        et.setHint(PreferenceManager.DEFAULT_BACKEND_URL);
        et.setText(prefManager.getEffectiveBackendUrl());
        et.setSingleLine(true);
        til.addView(et);

        new MaterialAlertDialogBuilder(context)
                .setTitle("Backend Server URL")
                .setMessage("Update the SmartExpense backend HTTPS URL used for Admin actions and Email OTP. Leave empty to use the default Cloud Run URL.")
                .setView(til)
                .setPositiveButton(R.string.dialog_confirm, (d, w) -> {
                    String url = et.getText() != null ? et.getText().toString().trim() : "";
                    prefManager.setAdminBackendUrl(url);
                    Toast.makeText(
                            context,
                            url.isEmpty() ? "Default backend URL restored" : "Backend URL updated",
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .setNeutralButton("Reset Default", (d, w) -> {
                    prefManager.setAdminBackendUrl("");
                    Toast.makeText(context, "Default backend URL restored", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }
}
