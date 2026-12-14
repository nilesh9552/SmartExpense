package com.smartexpense.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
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
import com.smartexpense.models.UserProfile;
import com.smartexpense.sync.FirebaseSyncManager;
import com.smartexpense.utils.ValidationUtils;

public class RegisterActivity extends AppCompatActivity {

    private FirebaseSyncManager syncManager;

    private MaterialToolbar toolbar;
    private TextInputLayout tilFullName;
    private TextInputEditText etFullName;
    private TextInputLayout tilEmail;
    private TextInputEditText etEmail;
    private TextInputLayout tilMobile;
    private TextInputEditText etMobile;
    private TextInputLayout tilOccupation;
    private AutoCompleteTextView actvOccupation;
    private TextInputLayout tilIncome;
    private TextInputEditText etIncome;
    private TextInputLayout tilBudget;
    private TextInputEditText etBudget;
    private TextInputLayout tilPassword;
    private TextInputEditText etPassword;
    private TextInputLayout tilConfirmPassword;
    private TextInputEditText etConfirmPassword;
    private MaterialButton btnRegister;
    private ProgressBar pbLoading;
    private TextView btnBackToLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        syncManager = FirebaseSyncManager.getInstance(this);

        initViews();
        setupToolbar();
        setupOccupationDropdown();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar_register);
        tilFullName = findViewById(R.id.til_reg_full_name);
        etFullName = findViewById(R.id.et_reg_full_name);
        tilEmail = findViewById(R.id.til_reg_email);
        etEmail = findViewById(R.id.et_reg_email);
        tilMobile = findViewById(R.id.til_reg_mobile);
        etMobile = findViewById(R.id.et_reg_mobile);
        tilOccupation = findViewById(R.id.til_reg_occupation);
        actvOccupation = findViewById(R.id.actv_reg_occupation);
        tilIncome = findViewById(R.id.til_reg_income);
        etIncome = findViewById(R.id.et_reg_income);
        tilBudget = findViewById(R.id.til_reg_budget);
        etBudget = findViewById(R.id.et_reg_budget);
        tilPassword = findViewById(R.id.til_reg_password);
        etPassword = findViewById(R.id.et_reg_password);
        tilConfirmPassword = findViewById(R.id.til_reg_confirm_password);
        etConfirmPassword = findViewById(R.id.et_reg_confirm_password);
        btnRegister = findViewById(R.id.btn_register_submit);
        pbLoading = findViewById(R.id.pb_register_loading);
        btnBackToLogin = findViewById(R.id.btn_back_to_login);

        btnRegister.setOnClickListener(v -> validateAndRegister());
        btnBackToLogin.setOnClickListener(v -> finish());

        View btnPrivacy = findViewById(R.id.btn_reg_privacy_policy);
        if (btnPrivacy != null) {
            btnPrivacy.setOnClickListener(v -> LegalDocumentActivity.open(this, LegalDocumentActivity.DOC_PRIVACY));
        }
        View btnTerms = findViewById(R.id.btn_reg_terms);
        if (btnTerms != null) {
            btnTerms.setOnClickListener(v -> LegalDocumentActivity.open(this, LegalDocumentActivity.DOC_TERMS));
        }
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void setupOccupationDropdown() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                UserProfile.OCCUPATIONS
        );
        actvOccupation.setAdapter(adapter);
        actvOccupation.setText(UserProfile.OCCUPATIONS[0], false);
    }

    private void validateAndRegister() {
        if (!syncManager.isFirebaseAvailable()) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Firebase Configuration Required")
                    .setMessage("Add your Firebase project's google-services.json file into app/ and rebuild to create accounts.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        String fullName = textOf(etFullName);
        String email = textOf(etEmail);
        String mobile = textOf(etMobile);
        String occupation = actvOccupation.getText() != null ? actvOccupation.getText().toString().trim() : "";
        String incomeRaw = textOf(etIncome);
        String budgetRaw = textOf(etBudget);
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";
        String confirmPassword = etConfirmPassword.getText() != null ? etConfirmPassword.getText().toString() : "";

        clearErrors();

        if (!ValidationUtils.isValidFullName(fullName)) {
            tilFullName.setError(getString(R.string.error_full_name_invalid));
            etFullName.requestFocus();
            return;
        }

        if (!ValidationUtils.isValidEmail(email)) {
            tilEmail.setError(getString(R.string.error_invalid_email));
            etEmail.requestFocus();
            return;
        }

        if (!ValidationUtils.isValidOptionalMobile(mobile)) {
            tilMobile.setError(getString(R.string.error_mobile_invalid));
            etMobile.requestFocus();
            return;
        }

        if (!ValidationUtils.isValidOccupation(occupation)) {
            tilOccupation.setError(getString(R.string.error_occupation_required));
            actvOccupation.requestFocus();
            return;
        }

        Double monthlyIncome = ValidationUtils.parseNonNegativeAmount(incomeRaw);
        if (monthlyIncome == null) {
            tilIncome.setError(getString(R.string.error_non_negative_amount));
            etIncome.requestFocus();
            return;
        }

        Double monthlyBudget = ValidationUtils.parseNonNegativeAmount(budgetRaw);
        if (monthlyBudget == null) {
            tilBudget.setError(getString(R.string.error_non_negative_amount));
            etBudget.requestFocus();
            return;
        }

        if (!ValidationUtils.isValidPassword(password)) {
            tilPassword.setError(getString(R.string.error_password_length));
            etPassword.requestFocus();
            return;
        }

        if (!ValidationUtils.doPasswordsMatch(password, confirmPassword)) {
            tilConfirmPassword.setError(getString(R.string.error_password_mismatch));
            etConfirmPassword.requestFocus();
            return;
        }

        setLoading(true);
        syncManager.sendEmailOtp(email, FirebaseSyncManager.OTP_PURPOSE_REGISTER, new FirebaseSyncManager.SimpleCallback() {
            @Override
            public void onSuccess(String message) {
                setLoading(false);
                Toast.makeText(RegisterActivity.this, message, Toast.LENGTH_SHORT).show();
                Intent otpIntent = new Intent(RegisterActivity.this, OtpVerificationActivity.class);
                otpIntent.putExtra(OtpVerificationActivity.EXTRA_PURPOSE, FirebaseSyncManager.OTP_PURPOSE_REGISTER);
                otpIntent.putExtra(OtpVerificationActivity.EXTRA_EMAIL, email);
                otpIntent.putExtra(OtpVerificationActivity.EXTRA_PASSWORD, password);
                otpIntent.putExtra(OtpVerificationActivity.EXTRA_FULL_NAME, fullName);
                otpIntent.putExtra(OtpVerificationActivity.EXTRA_MOBILE, mobile);
                otpIntent.putExtra(OtpVerificationActivity.EXTRA_OCCUPATION, occupation);
                otpIntent.putExtra(OtpVerificationActivity.EXTRA_INCOME, monthlyIncome);
                otpIntent.putExtra(OtpVerificationActivity.EXTRA_BUDGET, monthlyBudget);
                startActivity(otpIntent);
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                new MaterialAlertDialogBuilder(RegisterActivity.this)
                        .setTitle(R.string.error_registration_failed_title)
                        .setMessage(message)
                        .setPositiveButton(R.string.dialog_close, null)
                        .show();
            }
        });
    }

    private void clearErrors() {
        tilFullName.setError(null);
        tilEmail.setError(null);
        tilMobile.setError(null);
        tilOccupation.setError(null);
        tilIncome.setError(null);
        tilBudget.setError(null);
        tilPassword.setError(null);
        tilConfirmPassword.setError(null);
    }

    private String textOf(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }

    private void setLoading(boolean loading) {
        pbLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnRegister.setEnabled(!loading);
        btnBackToLogin.setEnabled(!loading);
    }
}
