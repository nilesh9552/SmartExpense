package com.smartexpense.activities;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.smartexpense.R;
import com.smartexpense.sync.FirebaseSyncManager;
import com.smartexpense.utils.ValidationUtils;

/**
 * Forgot Password flow verified with a 6-digit Email OTP.
 */
public class ForgotPasswordOtpActivity extends AppCompatActivity {

    public static final String EXTRA_EMAIL = "extra_email";

    private FirebaseSyncManager syncManager;

    private MaterialToolbar toolbar;
    private TextInputLayout tilEmail;
    private TextInputEditText etEmail;
    private MaterialButton btnSendOtp;
    private LinearLayout layoutResetStep;
    private TextInputLayout tilOtp;
    private TextInputEditText etOtp;
    private TextInputLayout tilNewPassword;
    private TextInputEditText etNewPassword;
    private TextInputLayout tilConfirmPassword;
    private TextInputEditText etConfirmPassword;
    private MaterialButton btnResetPassword;
    private TextView btnResendOtp;
    private ProgressBar pbLoading;

    private CountDownTimer resendTimer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password_otp);

        syncManager = FirebaseSyncManager.getInstance(this);

        initViews();
        setupToolbar();

        String prefillEmail = getIntent().getStringExtra(EXTRA_EMAIL);
        if (prefillEmail != null && !prefillEmail.trim().isEmpty()) {
            etEmail.setText(prefillEmail.trim());
        }
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar_forgot_password);
        tilEmail = findViewById(R.id.til_fp_email);
        etEmail = findViewById(R.id.et_fp_email);
        btnSendOtp = findViewById(R.id.btn_fp_send_otp);
        layoutResetStep = findViewById(R.id.layout_fp_reset_step);
        tilOtp = findViewById(R.id.til_fp_otp);
        etOtp = findViewById(R.id.et_fp_otp);
        tilNewPassword = findViewById(R.id.til_fp_new_password);
        etNewPassword = findViewById(R.id.et_fp_new_password);
        tilConfirmPassword = findViewById(R.id.til_fp_confirm_password);
        etConfirmPassword = findViewById(R.id.et_fp_confirm_password);
        btnResetPassword = findViewById(R.id.btn_fp_reset_password);
        btnResendOtp = findViewById(R.id.btn_fp_resend_otp);
        pbLoading = findViewById(R.id.pb_fp_loading);

        btnSendOtp.setOnClickListener(v -> sendOtp());
        btnResendOtp.setOnClickListener(v -> sendOtp());
        btnResetPassword.setOnClickListener(v -> verifyAndResetPassword());
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void sendOtp() {
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        tilEmail.setError(null);

        if (!ValidationUtils.isValidEmail(email)) {
            tilEmail.setError(getString(R.string.error_invalid_email));
            etEmail.requestFocus();
            return;
        }

        setLoading(true);
        syncManager.sendEmailOtp(email, FirebaseSyncManager.OTP_PURPOSE_FORGOT_PASSWORD, new FirebaseSyncManager.SimpleCallback() {
            @Override
            public void onSuccess(String message) {
                setLoading(false);
                Toast.makeText(ForgotPasswordOtpActivity.this, message, Toast.LENGTH_SHORT).show();
                etEmail.setEnabled(false);
                btnSendOtp.setVisibility(View.GONE);
                layoutResetStep.setVisibility(View.VISIBLE);
                startResendCountdown();
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                new MaterialAlertDialogBuilder(ForgotPasswordOtpActivity.this)
                        .setTitle("Unable to Send OTP")
                        .setMessage(message)
                        .setPositiveButton(R.string.dialog_close, null)
                        .show();
            }
        });
    }

    private void verifyAndResetPassword() {
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String otp = etOtp.getText() != null ? etOtp.getText().toString().trim() : "";
        String newPass = etNewPassword.getText() != null ? etNewPassword.getText().toString() : "";
        String confirmPass = etConfirmPassword.getText() != null ? etConfirmPassword.getText().toString() : "";

        tilOtp.setError(null);
        tilNewPassword.setError(null);
        tilConfirmPassword.setError(null);

        if (!ValidationUtils.isValidOtp(otp)) {
            tilOtp.setError(getString(R.string.error_otp_invalid));
            etOtp.requestFocus();
            return;
        }

        if (!ValidationUtils.isValidPassword(newPass)) {
            tilNewPassword.setError(getString(R.string.error_password_length));
            etNewPassword.requestFocus();
            return;
        }

        if (!ValidationUtils.doPasswordsMatch(newPass, confirmPass)) {
            tilConfirmPassword.setError(getString(R.string.error_password_mismatch));
            etConfirmPassword.requestFocus();
            return;
        }

        setLoading(true);
        syncManager.resetPasswordWithOtp(email, otp, newPass, new FirebaseSyncManager.SimpleCallback() {
            @Override
            public void onSuccess(String message) {
                setLoading(false);
                Toast.makeText(ForgotPasswordOtpActivity.this, message, Toast.LENGTH_LONG).show();
                finish();
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                new MaterialAlertDialogBuilder(ForgotPasswordOtpActivity.this)
                        .setTitle("Password Reset Failed")
                        .setMessage(message)
                        .setPositiveButton(R.string.dialog_close, null)
                        .show();
            }
        });
    }

    private void startResendCountdown() {
        if (resendTimer != null) resendTimer.cancel();
        btnResendOtp.setEnabled(false);
        btnResendOtp.setAlpha(0.5f);

        resendTimer = new CountDownTimer(30000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                btnResendOtp.setText("Resend OTP (" + (millisUntilFinished / 1000) + "s)");
            }

            @Override
            public void onFinish() {
                btnResendOtp.setText(R.string.action_resend_otp);
                btnResendOtp.setEnabled(true);
                btnResendOtp.setAlpha(1.0f);
            }
        }.start();
    }

    private void setLoading(boolean loading) {
        pbLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSendOtp.setEnabled(!loading);
        btnResetPassword.setEnabled(!loading);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (resendTimer != null) resendTimer.cancel();
    }
}
