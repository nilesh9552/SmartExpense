package com.smartexpense.activities;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.smartexpense.R;
import com.smartexpense.adapters.AdminExpenseAdapter;
import com.smartexpense.models.Expense;
import com.smartexpense.models.UserProfile;
import com.smartexpense.sync.FirebaseSyncManager;
import com.smartexpense.utils.CurrencyHelper;
import com.smartexpense.utils.DateUtils;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Displays an individual user's profile and complete expense history for Admin review.
 */
public class AdminUserDetailActivity extends AppCompatActivity {

    public static final String EXTRA_USER_PROFILE = "extra_user_profile";

    private FirebaseSyncManager syncManager;
    private UserProfile targetUser;
    private AdminExpenseAdapter adapter;

    private MaterialToolbar toolbar;
    private TextView tvName;
    private TextView tvEmail;
    private TextView tvAccountStatus;
    private TextView tvMobile;
    private TextView tvOccupation;
    private TextView tvIncomeBudget;
    private TextView tvRegDate;
    private MaterialButton btnToggleStatus;
    private ChipGroup chipGroupDates;
    private TextView tvSummary;
    private ProgressBar pbExpenses;
    private RecyclerView rvExpenses;
    private TextView tvEmpty;

    private List<Expense> allUserExpenses = new ArrayList<>();
    private long startDate = 0;
    private long endDate = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_user_detail);

        syncManager = FirebaseSyncManager.getInstance(this);

        Object extra = getIntent().getSerializableExtra(EXTRA_USER_PROFILE);
        if (!(extra instanceof UserProfile)) {
            finish();
            return;
        }
        targetUser = (UserProfile) extra;

        initViews();
        setupToolbar();
        setupRecyclerView();
        setupDateFilters();
        bindUserProfile();

        // Always verify admin claim on entry
        syncManager.verifyAdminCustomClaim(false, (isAdmin, message) -> {
            if (!isAdmin) {
                syncManager.signOut();
                Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                Intent intent = new Intent(this, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
                return;
            }
            loadUserExpenses();
        });
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar_admin_user_detail);
        tvName = findViewById(R.id.tv_detail_user_name);
        tvEmail = findViewById(R.id.tv_detail_user_email);
        tvAccountStatus = findViewById(R.id.tv_detail_account_status);
        tvMobile = findViewById(R.id.tv_detail_mobile);
        tvOccupation = findViewById(R.id.tv_detail_occupation);
        tvIncomeBudget = findViewById(R.id.tv_detail_income_budget);
        tvRegDate = findViewById(R.id.tv_detail_reg_date);
        btnToggleStatus = findViewById(R.id.btn_toggle_user_status);
        chipGroupDates = findViewById(R.id.chip_group_admin_expense_dates);
        tvSummary = findViewById(R.id.tv_admin_user_expense_summary);
        pbExpenses = findViewById(R.id.pb_admin_user_expenses);
        rvExpenses = findViewById(R.id.rv_admin_user_expenses);
        tvEmpty = findViewById(R.id.tv_admin_empty_expenses);

        btnToggleStatus.setOnClickListener(v -> confirmToggleAccountStatus());
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void setupRecyclerView() {
        adapter = new AdminExpenseAdapter(this);
        rvExpenses.setLayoutManager(new LinearLayoutManager(this));
        rvExpenses.setAdapter(adapter);
    }

    private void bindUserProfile() {
        tvName.setText(targetUser.getFullName());
        tvEmail.setText(targetUser.getEmail());

        String mobile = targetUser.getMobileNumber();
        tvMobile.setText("Mobile: " + (mobile != null && !mobile.trim().isEmpty() ? mobile : "Not provided"));
        tvOccupation.setText("Occupation: " + (targetUser.getOccupation() != null ? targetUser.getOccupation() : "Other"));

        String inc = CurrencyHelper.formatAmount(this, targetUser.getMonthlyIncome());
        String bud = CurrencyHelper.formatAmount(this, targetUser.getMonthlyBudget());
        tvIncomeBudget.setText("Monthly Income: " + inc + "  •  Budget: " + bud);

        String regDate = targetUser.getCreatedAt() > 0
                ? DateUtils.formatSimpleDate(targetUser.getCreatedAt())
                : "Unknown";
        tvRegDate.setText("Registered: " + regDate);

        if (targetUser.isDisabled()) {
            tvAccountStatus.setText("Disabled");
            tvAccountStatus.setTextColor(ContextCompat.getColor(this, R.color.status_danger));
            btnToggleStatus.setText(R.string.action_enable_account);
            btnToggleStatus.setTextColor(ContextCompat.getColor(this, R.color.status_good));
            btnToggleStatus.setStrokeColorResource(R.color.status_good);
        } else {
            tvAccountStatus.setText("Active");
            tvAccountStatus.setTextColor(ContextCompat.getColor(this, R.color.status_good));
            btnToggleStatus.setText(R.string.action_disable_account);
            btnToggleStatus.setTextColor(ContextCompat.getColor(this, R.color.status_danger));
            btnToggleStatus.setStrokeColorResource(R.color.status_danger);
        }
    }

    private void setupDateFilters() {
        chipGroupDates.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                startDate = 0;
                endDate = 0;
                applyExpenseDateFilter();
                return;
            }
            int id = checkedIds.get(0);
            long now = System.currentTimeMillis();
            if (id == R.id.chip_admin_date_today) {
                startDate = DateUtils.getStartOfDay(now);
                endDate = DateUtils.getEndOfDay(now);
                applyExpenseDateFilter();
            } else if (id == R.id.chip_admin_date_week) {
                startDate = DateUtils.getStartOfWeek(now);
                endDate = DateUtils.getEndOfWeek(now);
                applyExpenseDateFilter();
            } else if (id == R.id.chip_admin_date_month) {
                startDate = DateUtils.getStartOfMonth(now);
                endDate = DateUtils.getEndOfMonth(now);
                applyExpenseDateFilter();
            } else if (id == R.id.chip_admin_date_custom) {
                showDateRangePicker();
            } else {
                startDate = 0;
                endDate = 0;
                applyExpenseDateFilter();
            }
        });
    }

    private void showDateRangePicker() {
        Calendar cal = Calendar.getInstance();
        DatePickerDialog startPicker = new DatePickerDialog(this, (view, y, m, d) -> {
            Calendar startCal = Calendar.getInstance();
            startCal.set(y, m, d);
            long chosenStart = DateUtils.getStartOfDay(startCal.getTimeInMillis());

            DatePickerDialog endPicker = new DatePickerDialog(this, (v2, y2, m2, d2) -> {
                Calendar endCal = Calendar.getInstance();
                endCal.set(y2, m2, d2);
                long chosenEnd = DateUtils.getEndOfDay(endCal.getTimeInMillis());

                if (chosenEnd >= chosenStart) {
                    startDate = chosenStart;
                    endDate = chosenEnd;
                } else {
                    startDate = chosenEnd;
                    endDate = chosenStart;
                }

                Chip customChip = chipGroupDates.findViewById(R.id.chip_admin_date_custom);
                if (customChip != null) {
                    customChip.setText(DateUtils.formatSimpleDate(startDate) + " - " + DateUtils.formatSimpleDate(endDate));
                }
                applyExpenseDateFilter();
            }, y, m, d);
            endPicker.setTitle("Select End Date");
            endPicker.show();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));

        startPicker.setTitle("Select Start Date");
        startPicker.show();
    }

    private void loadUserExpenses() {
        pbExpenses.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);
        syncManager.fetchUserExpensesForAdmin(targetUser.getUid(), new FirebaseSyncManager.DataCallback<List<Expense>>() {
            @Override
            public void onSuccess(List<Expense> data) {
                pbExpenses.setVisibility(View.GONE);
                allUserExpenses = data != null ? data : new ArrayList<>();
                applyExpenseDateFilter();
            }

            @Override
            public void onError(String message) {
                pbExpenses.setVisibility(View.GONE);
                tvEmpty.setVisibility(View.VISIBLE);
                tvEmpty.setText(message);
            }
        });
    }

    private void applyExpenseDateFilter() {
        List<Expense> filtered = new ArrayList<>();
        double total = 0.0;
        for (Expense e : allUserExpenses) {
            if (startDate > 0 && endDate >= startDate) {
                if (e.getDate() < startDate || e.getDate() > endDate) {
                    continue;
                }
            }
            filtered.add(e);
            total += e.getAmount();
        }

        adapter.setExpenses(filtered);
        tvSummary.setText("Total: " + CurrencyHelper.formatAmount(this, total) +
                " (" + filtered.size() + (filtered.size() == 1 ? " transaction)" : " transactions)"));

        if (filtered.isEmpty()) {
            rvExpenses.setVisibility(View.GONE);
            tvEmpty.setVisibility(View.VISIBLE);
        } else {
            rvExpenses.setVisibility(View.VISIBLE);
            tvEmpty.setVisibility(View.GONE);
        }
    }

    private void confirmToggleAccountStatus() {
        boolean willDisable = !targetUser.isDisabled();
        String action = willDisable ? "Disable Account" : "Enable Account";
        String msg = willDisable
                ? "Disable " + targetUser.getFullName() + "'s account? They will be prevented from accessing the app."
                : "Re-enable " + targetUser.getFullName() + "'s account?";

        new MaterialAlertDialogBuilder(this)
                .setTitle(action)
                .setMessage(msg)
                .setPositiveButton(R.string.dialog_confirm, (dialog, which) -> {
                    btnToggleStatus.setEnabled(false);
                    syncManager.updateUserAccountStatus(targetUser.getUid(), willDisable, new FirebaseSyncManager.SimpleCallback() {
                        @Override
                        public void onSuccess(String message) {
                            btnToggleStatus.setEnabled(true);
                            targetUser.setAccountStatus(willDisable ? UserProfile.STATUS_DISABLED : UserProfile.STATUS_ACTIVE);
                            bindUserProfile();
                            Toast.makeText(AdminUserDetailActivity.this, message, Toast.LENGTH_LONG).show();
                        }

                        @Override
                        public void onError(String message) {
                            btnToggleStatus.setEnabled(true);
                            new MaterialAlertDialogBuilder(AdminUserDetailActivity.this)
                                    .setTitle("Status Update Failed")
                                    .setMessage(message)
                                    .setPositiveButton(R.string.dialog_close, null)
                                    .show();
                        }
                    });
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }
}
