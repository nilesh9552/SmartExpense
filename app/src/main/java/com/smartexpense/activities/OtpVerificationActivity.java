package com.smartexpense.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.smartexpense.R;
import com.smartexpense.models.UserProfile;
import com.smartexpense.repositories.ExpenseRepository;
import com.smartexpense.sync.FirebaseSyncManager;
import com.smartexpense.utils.PreferenceManager;
import com.smartexpense.utils.ValidationUtils;

/**
 * Verifies a 6-digit Email OTP for Registration or Login before granting access to MainActivity.
 */
public class OtpVerificationActivity extends AppCompatActivity {

    public static final String EXTRA_PURPOSE = "extra_purpose";
    public static final String EXTRA_EMAIL = "extra_email";
    public static final String EXTRA_PASSWORD = "extra_password";
    public static final String EXTRA_FULL_NAME = "extra_full_name";
    public static final String EXTRA_MOBILE = "extra_mobile";
    public static final String EXTRA_OCCUPATION = "extra_occupation";
    public static final String EXTRA_INCOME = "extra_income";
    public static final String EXTRA_BUDGET = "extra_budget";

    private FirebaseSyncManager syncManager;

    private MaterialToolbar toolbar;
    private TextView tvSubtitle;
    private TextInputLayout tilOtp;
    private TextInputEditText etOtp;
    private MaterialButton btnVerify;
    private TextView tvTimer;
    private TextView btnResend;
    private ProgressBar pbLoading;

    private String purpose;
    private String email;
    private String password;
    private String fullName;
    private String mobile;
    private String occupation;
    private double monthlyIncome;
    private double monthlyBudget;
    private CountDownTimer resendTimer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_otp_verification);

        syncManager = FirebaseSyncManager.getInstance(this);

        Intent intent = getIntent();
        purpose = intent.getStringExtra(EXTRA_PURPOSE);
        email = intent.getStringExtra(EXTRA_EMAIL);
        password = intent.getStringExtra(EXTRA_PASSWORD);
        fullName = intent.getStringExtra(EXTRA_FULL_NAME);
        mobile = intent.getStringExtra(EXTRA_MOBILE);
        occupation = intent.getStringExtra(EXTRA_OCCUPATION);
        monthlyIncome = intent.getDoubleExtra(EXTRA_INCOME, 0.0);
        monthlyBudget = intent.getDoubleExtra(EXTRA_BUDGET, 0.0);

        if (email == null || email.trim().isEmpty() || purpose == null) {
            finish();
            return;
        }

        initViews();
        setupToolbar();
        setupBackHandler();
        startResendCountdown();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar_otp);
        tvSubtitle = findViewById(R.id.tv_otp_subtitle);
        tilOtp = findViewById(R.id.til_otp_code);
        etOtp = findViewById(R.id.et_otp_code);
        btnVerify = findViewById(R.id.btn_verify_otp);
        tvTimer = findViewById(R.id.tv_otp_timer);
        btnResend = findViewById(R.id.btn_resend_otp);
        pbLoading = findViewById(R.id.pb_otp_loading);

        tvSubtitle.setText(getString(R.string.otp_sent_to, email));
        btnVerify.setText(FirebaseSyncManager.OTP_PURPOSE_REGISTER.equals(purpose)
                ? R.string.action_verify_and_register
                : R.string.action_verify_and_sign_in);

        btnVerify.setOnClickListener(v -> verifyOtp());
        btnResend.setOnClickListener(v -> resendOtp());
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> cancelAndSignOutIfLoginPending());
    }

    private void setupBackHandler() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                cancelAndSignOutIfLoginPending();
            }
        });
    }

    private void cancelAndSignOutIfLoginPending() {
        if (FirebaseSyncManager.OTP_PURPOSE_LOGIN.equals(purpose)) {
            syncManager.signOut();
            new PreferenceManager(this).clearUserSession();
        }
        finish();
    }

    private void verifyOtp() {
        String otp = etOtp.getText() != null ? etOtp.getText().toString().trim() : "";
        tilOtp.setError(null);

        if (!ValidationUtils.isValidOtp(otp)) {
            tilOtp.setError(getString(R.string.error_otp_invalid));
            etOtp.requestFocus();
            return;
        }

        setLoading(true);
        if (FirebaseSyncManager.OTP_PURPOSE_REGISTER.equals(purpose)) {
            syncManager.registerWithOtp(
                    fullName, email, password, mobile,
                    monthlyIncome, monthlyBudget, occupation, otp,
                    new FirebaseSyncManager.AuthCallback() {
                        @Override
                        public void onSuccess(UserProfile profile) {
                            Toast.makeText(OtpVerificationActivity.this, R.string.msg_registration_success, Toast.LENGTH_SHORT).show();
                            proceedToDashboard();
                        }

                        @Override
                        public void onError(String message) {
                            setLoading(false);
                            showErrorDialog("Verification Failed", message);
                        }
                    }
            );
        } else {
            syncManager.verifyLoginOtp(email, otp, new FirebaseSyncManager.SimpleCallback() {
                @Override
                public void onSuccess(String message) {
                    Toast.makeText(OtpVerificationActivity.this, message, Toast.LENGTH_SHORT).show();
                    proceedToDashboard();
                }

                @Override
                public void onError(String message) {
                    setLoading(false);
                    showErrorDialog("Verification Failed", message);
                }
            });
        }
    }

    private void resendOtp() {
        setLoading(true);
        syncManager.sendEmailOtp(email, purpose, new FirebaseSyncManager.SimpleCallback() {
            @Override
            public void onSuccess(String message) {
                setLoading(false);
                Toast.makeText(OtpVerificationActivity.this, message, Toast.LENGTH_SHORT).show();
                startResendCountdown();
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                showErrorDialog("Resend Failed", message);
            }
        });
    }

    private void startResendCountdown() {
        if (resendTimer != null) resendTimer.cancel();
        btnResend.setEnabled(false);
        btnResend.setAlpha(0.5f);

        resendTimer = new CountDownTimer(30000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                tvTimer.setText("Resend available in " + (millisUntilFinished / 1000) + "s");
            }

            @Override
            public void onFinish() {
                tvTimer.setText("");
                btnResend.setEnabled(true);
                btnResend.setAlpha(1.0f);
            }
        }.start();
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

    private void showErrorDialog(String title, String message) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(R.string.dialog_close, null)
                .show();
    }

    private void setLoading(boolean loading) {
        pbLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnVerify.setEnabled(!loading);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (resendTimer != null) resendTimer.cancel();
    }
}
