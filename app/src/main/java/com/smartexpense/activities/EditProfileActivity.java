package com.smartexpense.activities;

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
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.smartexpense.R;
import com.smartexpense.models.UserProfile;
import com.smartexpense.repositories.ExpenseRepository;
import com.smartexpense.sync.FirebaseSyncManager;
import com.smartexpense.utils.AuthGuard;
import com.smartexpense.utils.PreferenceManager;
import com.smartexpense.utils.ValidationUtils;

public class EditProfileActivity extends AppCompatActivity {

    private FirebaseSyncManager syncManager;
    private PreferenceManager prefManager;

    private MaterialToolbar toolbar;
    private TextView tvEmailHeader;
    private TextInputLayout tilName;
    private TextInputEditText etName;
    private TextInputLayout tilMobile;
    private TextInputEditText etMobile;
    private TextInputLayout tilOccupation;
    private AutoCompleteTextView actvOccupation;
    private TextInputLayout tilIncome;
    private TextInputEditText etIncome;
    private TextInputLayout tilBudget;
    private TextInputEditText etBudget;
    private MaterialButton btnSave;
    private ProgressBar pbLoading;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AuthGuard.requireAuthenticatedUser(this)) return;

        setContentView(R.layout.activity_edit_profile);

        syncManager = FirebaseSyncManager.getInstance(this);
        prefManager = new PreferenceManager(this);

        initViews();
        setupToolbar();
        populateCurrentProfile();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar_edit_profile);
        tvEmailHeader = findViewById(R.id.tv_profile_email_header);
        tilName = findViewById(R.id.til_profile_name);
        etName = findViewById(R.id.et_profile_name);
        tilMobile = findViewById(R.id.til_profile_mobile);
        etMobile = findViewById(R.id.et_profile_mobile);
        tilOccupation = findViewById(R.id.til_profile_occupation);
        actvOccupation = findViewById(R.id.actv_profile_occupation);
        tilIncome = findViewById(R.id.til_profile_income);
        etIncome = findViewById(R.id.et_profile_income);
        tilBudget = findViewById(R.id.til_profile_budget);
        etBudget = findViewById(R.id.et_profile_budget);
        btnSave = findViewById(R.id.btn_save_profile);
        pbLoading = findViewById(R.id.pb_profile_loading);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                UserProfile.OCCUPATIONS
        );
        actvOccupation.setAdapter(adapter);

        btnSave.setOnClickListener(v -> validateAndSave());
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void populateCurrentProfile() {
        String email = prefManager.getUserEmail();
        if (email.isEmpty() && syncManager.getCurrentUser() != null) {
            email = syncManager.getCurrentUser().getEmail();
        }
        tvEmailHeader.setText(email != null ? email : "");
        etName.setText(prefManager.getUserFullName());
        etMobile.setText(prefManager.getUserMobile());
        String occ = prefManager.getUserOccupation();
        actvOccupation.setText(occ.isEmpty() ? UserProfile.OCCUPATIONS[0] : occ, false);
        etIncome.setText(String.valueOf(prefManager.getMonthlyIncome()));
        etBudget.setText(String.valueOf(prefManager.getMonthlyBudget()));
    }

    private void validateAndSave() {
        String fullName = etName.getText() != null ? etName.getText().toString().trim() : "";
        String mobile = etMobile.getText() != null ? etMobile.getText().toString().trim() : "";
        String occupation = actvOccupation.getText() != null ? actvOccupation.getText().toString().trim() : "";
        String incomeRaw = etIncome.getText() != null ? etIncome.getText().toString().trim() : "";
        String budgetRaw = etBudget.getText() != null ? etBudget.getText().toString().trim() : "";

        tilName.setError(null);
        tilMobile.setError(null);
        tilOccupation.setError(null);
        tilIncome.setError(null);
        tilBudget.setError(null);

        if (!ValidationUtils.isValidFullName(fullName)) {
            tilName.setError(getString(R.string.error_full_name_invalid));
            etName.requestFocus();
            return;
        }

        if (!ValidationUtils.isValidOptionalMobile(mobile)) {
            tilMobile.setError(getString(R.string.error_mobile_invalid));
            etMobile.requestFocus();
            return;
        }

        if (!ValidationUtils.isValidOccupation(occupation)) {
            tilOccupation.setError(getString(R.string.error_occupation_required));
            return;
        }

        Double income = ValidationUtils.parseNonNegativeAmount(incomeRaw);
        if (income == null) {
            tilIncome.setError(getString(R.string.error_non_negative_amount));
            etIncome.requestFocus();
            return;
        }

        Double budget = ValidationUtils.parseNonNegativeAmount(budgetRaw);
        if (budget == null) {
            tilBudget.setError(getString(R.string.error_non_negative_amount));
            etBudget.requestFocus();
            return;
        }

        setLoading(true);
        syncManager.updateUserProfile(fullName, mobile, occupation, income, budget, new FirebaseSyncManager.AuthCallback() {
            @Override
            public void onSuccess(UserProfile profile) {
                ExpenseRepository.getInstance(EditProfileActivity.this).refreshDashboardData();
                Toast.makeText(EditProfileActivity.this, R.string.msg_profile_updated, Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onError(String message) {
                ExpenseRepository.getInstance(EditProfileActivity.this).refreshDashboardData();
                setLoading(false);
                Toast.makeText(EditProfileActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean loading) {
        pbLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSave.setEnabled(!loading);
    }
}
