package com.smartexpense.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.smartexpense.R;
import com.smartexpense.sync.FirebaseSyncManager;
import com.smartexpense.utils.BackendUrlDialog;
import com.smartexpense.utils.ValidationUtils;

/**
 * Dedicated Admin Login screen.
 * Verifies admin identity exclusively via server-signed Firebase Custom Claims (`admin == true`).
 */
public class AdminLoginActivity extends AppCompatActivity {

    private FirebaseSyncManager syncManager;

    private MaterialToolbar toolbar;
    private TextInputLayout tilEmail;
    private TextInputEditText etEmail;
    private TextInputLayout tilPassword;
    private TextInputEditText etPassword;
    private MaterialButton btnSignIn;
    private MaterialButton btnBackendUrl;
    private ProgressBar pbLoading;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_login);

        syncManager = FirebaseSyncManager.getInstance(this);

        initViews();
        setupToolbar();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar_admin_login);
        tilEmail = findViewById(R.id.til_admin_email);
        etEmail = findViewById(R.id.et_admin_email);
        tilPassword = findViewById(R.id.til_admin_password);
        etPassword = findViewById(R.id.et_admin_password);
        btnSignIn = findViewById(R.id.btn_admin_sign_in);
        btnBackendUrl = findViewById(R.id.btn_admin_backend_url);
        pbLoading = findViewById(R.id.pb_admin_login_loading);

        btnSignIn.setOnClickListener(v -> attemptAdminLogin());
        btnBackendUrl.setOnClickListener(v -> BackendUrlDialog.show(this));
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void attemptAdminLogin() {
        if (!syncManager.isFirebaseAvailable()) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Firebase Configuration Required")
                    .setMessage("Add app/google-services.json and configure an Admin Custom Claim using firebase-admin/set-admin-claim.js before signing into the Admin Portal.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";

        tilEmail.setError(null);
        tilPassword.setError(null);

        if (!ValidationUtils.isValidEmail(email)) {
            tilEmail.setError(getString(R.string.error_invalid_email));
            etEmail.requestFocus();
            return;
        }

        if (password.isEmpty()) {
            tilPassword.setError(getString(R.string.error_password_required));
            etPassword.requestFocus();
            return;
        }

        setLoading(true);
        syncManager.loginAdminWithEmail(email, password, (isAdmin, message) -> {
            setLoading(false);
            if (isAdmin) {
                Toast.makeText(this, "Admin access verified", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(this, AdminDashboardActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            } else {
                new MaterialAlertDialogBuilder(this)
                        .setTitle("Admin Verification Failed")
                        .setMessage(message)
                        .setPositiveButton(R.string.dialog_close, null)
                        .show();
            }
        });
    }

    private void setLoading(boolean loading) {
        pbLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSignIn.setEnabled(!loading);
        btnBackendUrl.setEnabled(!loading);
    }
}
