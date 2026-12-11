package com.smartexpense.activities;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.Manifest;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.smartexpense.R;
import com.smartexpense.models.UserProfile;
import com.smartexpense.repositories.ExpenseRepository;
import com.smartexpense.sync.FirebaseSyncManager;
import com.smartexpense.utils.PreferenceManager;
import com.smartexpense.utils.UpdateManager;
import com.smartexpense.utils.ValidationUtils;

public class LoginActivity extends AppCompatActivity {

    private FirebaseSyncManager syncManager;
    private PreferenceManager prefManager;

    private TextInputLayout tilEmail;
    private TextInputEditText etEmail;
    private TextInputLayout tilPassword;
    private TextInputEditText etPassword;
    private TextView btnForgotPassword;
    private MaterialButton btnSignIn;
    private MaterialButton btnCreateAccount;
    private LinearLayout btnAdminLogin;
    private TextView btnConfigureServer;
    private ProgressBar pbLoading;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        syncManager = FirebaseSyncManager.getInstance(this);
        prefManager = new PreferenceManager(this);

        // Maintain active session ONLY if already authenticated AND OTP-verified for this UID
        String currentUid = syncManager.getCurrentUserId();
        if (syncManager.isUserSignedIn() && prefManager.isOtpVerifiedForUser(currentUid)) {
            setContentView(R.layout.activity_login);
            initViews();
            requestUpdateNotificationPermission();
            setLoading(true);
            syncManager.fetchAndApplyUserProfile(syncManager.getCurrentUser(), new FirebaseSyncManager.AuthCallback() {
                @Override
                public void onSuccess(UserProfile profile) {
                    proceedToDashboard();
                }

                @Override
                public void onError(String message) {
                    setLoading(false);
                    Toast.makeText(LoginActivity.this, message, Toast.LENGTH_LONG).show();
                }
            });
            return;
        } else if (syncManager.isUserSignedIn()) {
            // Clear partial unverified login session
            syncManager.signOut();
            prefManager.clearUserSession();
        }

        setContentView(R.layout.activity_login);
        initViews();
        requestUpdateNotificationPermission();
    }

    private void requestUpdateNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1801);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        UpdateManager.resumePendingInstall(this);
        boolean forceUpdateCheck = getIntent().getBooleanExtra(UpdateManager.EXTRA_FORCE_CHECK, false);
        getIntent().removeExtra(UpdateManager.EXTRA_FORCE_CHECK);
        UpdateManager.checkInBackground(this, forceUpdateCheck);
    }

    private void initViews() {
        tilEmail = findViewById(R.id.til_login_email);
        etEmail = findViewById(R.id.et_login_email);
        tilPassword = findViewById(R.id.til_login_password);
        etPassword = findViewById(R.id.et_login_password);
        btnForgotPassword = findViewById(R.id.btn_forgot_password);
        btnSignIn = findViewById(R.id.btn_login_submit);
        btnCreateAccount = findViewById(R.id.btn_go_to_register);
        btnAdminLogin = findViewById(R.id.btn_open_admin_login);
        btnConfigureServer = findViewById(R.id.btn_configure_backend_url);
        pbLoading = findViewById(R.id.pb_login_loading);

        btnSignIn.setOnClickListener(v -> attemptLogin());
        btnForgotPassword.setOnClickListener(v -> openForgotPasswordOtp());
        btnCreateAccount.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));
        btnAdminLogin.setOnClickListener(v -> startActivity(new Intent(this, AdminLoginActivity.class)));
        btnConfigureServer.setOnClickListener(v -> showBackendUrlDialog());
    }

    private void attemptLogin() {
        if (!syncManager.isFirebaseAvailable()) {
            showFirebaseNotConfiguredDialog();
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
        syncManager.loginWithEmail(email, password, new FirebaseSyncManager.AuthCallback() {
            @Override
            public void onSuccess(UserProfile profile) {
                // Credentials verified; now enforce Email OTP verification before dashboard entry.
                syncManager.sendEmailOtp(email, FirebaseSyncManager.OTP_PURPOSE_LOGIN, new FirebaseSyncManager.SimpleCallback() {
                    @Override
                    public void onSuccess(String message) {
                        setLoading(false);
                        Toast.makeText(LoginActivity.this, message, Toast.LENGTH_SHORT).show();
                        Intent otpIntent = new Intent(LoginActivity.this, OtpVerificationActivity.class);
                        otpIntent.putExtra(OtpVerificationActivity.EXTRA_PURPOSE, FirebaseSyncManager.OTP_PURPOSE_LOGIN);
                        otpIntent.putExtra(OtpVerificationActivity.EXTRA_EMAIL, email);
                        startActivity(otpIntent);
                    }

                    @Override
                    public void onError(String message) {
                        syncManager.signOut();
                        prefManager.clearUserSession();
                        setLoading(false);
                        new MaterialAlertDialogBuilder(LoginActivity.this)
                                .setTitle("OTP Verification Error")
                                .setMessage(message)
                                .setPositiveButton(R.string.dialog_close, null)
                                .show();
                    }
                });
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                new MaterialAlertDialogBuilder(LoginActivity.this)
                        .setTitle(R.string.error_login_failed_title)
                        .setMessage(message)
                        .setPositiveButton(R.string.dialog_close, null)
                        .show();
            }
        });
    }

    private void proceedToDashboard() {
        ExpenseRepository repo = ExpenseRepository.getInstance(this);
        repo.onUserSessionChanged();
        syncManager.syncPendingOperations(() -> runOnUiThread(repo::onUserSessionChanged));

        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void openForgotPasswordOtp() {
        if (!syncManager.isFirebaseAvailable()) {
            showFirebaseNotConfiguredDialog();
            return;
        }

        Intent intent = new Intent(this, ForgotPasswordOtpActivity.class);
        if (etEmail.getText() != null) {
            intent.putExtra(ForgotPasswordOtpActivity.EXTRA_EMAIL, etEmail.getText().toString().trim());
        }
        startActivity(intent);
    }

    private void showBackendUrlDialog() {
        TextInputLayout til = new TextInputLayout(this);
        til.setHint("Backend Server URL");
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        til.setPadding(pad, pad / 2, pad, 0);

        TextInputEditText et = new TextInputEditText(this);
        et.setHint(PreferenceManager.DEFAULT_BACKEND_URL);
        et.setText(prefManager.getEffectiveBackendUrl());
        til.addView(et);

        new MaterialAlertDialogBuilder(this)
                .setTitle("OTP & Admin Backend URL")
                .setMessage("Enter your deployed SmartExpense backend URL. Use the Cloud Run HTTPS URL.")
                .setView(til)
                .setPositiveButton(R.string.dialog_confirm, (d, w) -> {
                    String url = et.getText() != null ? et.getText().toString().trim() : "";
                    prefManager.setAdminBackendUrl(url);
                    Toast.makeText(this, "Server URL updated", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    private void showFirebaseNotConfiguredDialog() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Firebase Configuration Required")
                .setMessage("Add your Firebase project's google-services.json file into app/ and rebuild the app to enable Firebase Authentication and Cloud Firestore.")
                .setPositiveButton("OK", null)
                .show();
    }

    private void setLoading(boolean loading) {
        pbLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSignIn.setEnabled(!loading);
        btnCreateAccount.setEnabled(!loading);
        btnForgotPassword.setEnabled(!loading);
        btnAdminLogin.setEnabled(!loading);
        btnConfigureServer.setEnabled(!loading);
    }
}
