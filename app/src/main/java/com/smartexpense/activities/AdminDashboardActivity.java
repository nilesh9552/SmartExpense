package com.smartexpense.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.smartexpense.R;
import com.smartexpense.adapters.AdminUserAdapter;
import com.smartexpense.models.AdminDashboardMetrics;
import com.smartexpense.models.UserProfile;
import com.smartexpense.sync.FirebaseSyncManager;
import com.smartexpense.utils.CurrencyHelper;
import com.smartexpense.utils.PreferenceManager;
import java.util.ArrayList;
import java.util.List;

/**
 * Admin Dashboard displaying user metrics, search, and full user inspection.
 * Always verifies server-minted `admin == true` Firebase Custom Claim before rendering data.
 */
public class AdminDashboardActivity extends AppCompatActivity implements AdminUserAdapter.OnUserClickListener {

    private FirebaseSyncManager syncManager;
    private PreferenceManager prefManager;
    private AdminUserAdapter adapter;

    private TextView tvTotalUsers;
    private TextView tvActiveUsers;
    private TextView tvActiveMetricNote;
    private TextView tvTotalExpensesAmount;
    private TextView tvTotalExpensesCount;
    private MaterialButton btnRefresh;
    private MaterialButton btnBackendConfig;
    private MaterialButton btnSignOut;
    private EditText etSearchUsers;
    private ImageView btnClearSearch;
    private RecyclerView rvUsers;
    private ProgressBar pbLoading;
    private LinearLayout layoutEmpty;
    private TextView tvEmptyMsg;

    private List<UserProfile> allUsers = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        syncManager = FirebaseSyncManager.getInstance(this);
        prefManager = new PreferenceManager(this);

        initViews();
        setupRecyclerView();
        setupSearch();
        verifyAdminAndLoad();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (syncManager != null) {
            syncManager.verifyAdminCustomClaim(false, (isAdmin, msg) -> {
                if (!isAdmin) {
                    handleUnauthorized(msg);
                }
            });
        }
    }

    private void initViews() {
        tvTotalUsers = findViewById(R.id.tv_admin_total_users);
        tvActiveUsers = findViewById(R.id.tv_admin_active_users);
        tvActiveMetricNote = findViewById(R.id.tv_admin_active_metric_note);
        tvTotalExpensesAmount = findViewById(R.id.tv_admin_total_expenses_amount);
        tvTotalExpensesCount = findViewById(R.id.tv_admin_total_expenses_count);
        btnRefresh = findViewById(R.id.btn_admin_refresh);
        btnBackendConfig = findViewById(R.id.btn_admin_backend_config);
        btnSignOut = findViewById(R.id.btn_admin_sign_out);
        etSearchUsers = findViewById(R.id.et_admin_search_users);
        btnClearSearch = findViewById(R.id.btn_admin_clear_search);
        rvUsers = findViewById(R.id.rv_admin_users);
        pbLoading = findViewById(R.id.pb_admin_dashboard);
        layoutEmpty = findViewById(R.id.layout_admin_empty_users);
        tvEmptyMsg = findViewById(R.id.tv_admin_empty_msg);

        btnRefresh.setOnClickListener(v -> verifyAdminAndLoad());
        btnBackendConfig.setOnClickListener(v -> showBackendUrlDialog());
        btnSignOut.setOnClickListener(v -> signOutAdmin());
    }

    private void setupRecyclerView() {
        adapter = new AdminUserAdapter(this, this);
        rvUsers.setLayoutManager(new LinearLayoutManager(this));
        rvUsers.setAdapter(adapter);
    }

    private void setupSearch() {
        etSearchUsers.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String q = s.toString().trim();
                btnClearSearch.setVisibility(q.isEmpty() ? View.GONE : View.VISIBLE);
                filterUsers(q);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnClearSearch.setOnClickListener(v -> etSearchUsers.setText(""));
    }

    private void verifyAdminAndLoad() {
        pbLoading.setVisibility(View.VISIBLE);
        layoutEmpty.setVisibility(View.GONE);
        syncManager.verifyAdminCustomClaim(true, (isAdmin, message) -> {
            if (!isAdmin) {
                handleUnauthorized(message);
                return;
            }
            loadAdminDashboard();
        });
    }

    private void loadAdminDashboard() {
        syncManager.fetchAdminDashboardMetrics(new FirebaseSyncManager.DataCallback<AdminDashboardMetrics>() {
            @Override
            public void onSuccess(AdminDashboardMetrics data) {
                pbLoading.setVisibility(View.GONE);
                tvTotalUsers.setText(String.valueOf(data.totalRegisteredUsers));
                tvActiveUsers.setText(String.valueOf(data.activeAccountUsers));
                tvActiveMetricNote.setText(data.recentlyActiveUsers30d + " active 30d");
                tvTotalExpensesAmount.setText(CurrencyHelper.formatAmount(AdminDashboardActivity.this, data.totalExpenseAmount));
                tvTotalExpensesCount.setText(data.totalExpenseCount + (data.totalExpenseCount == 1 ? " entry" : " entries"));

                allUsers = data.users != null ? data.users : new ArrayList<>();
                String query = etSearchUsers.getText() != null ? etSearchUsers.getText().toString().trim() : "";
                filterUsers(query);
            }

            @Override
            public void onError(String message) {
                pbLoading.setVisibility(View.GONE);
                layoutEmpty.setVisibility(View.VISIBLE);
                tvEmptyMsg.setText(message);
            }
        });
    }

    private void filterUsers(String query) {
        List<UserProfile> filtered = new ArrayList<>();
        String lower = query.toLowerCase();
        for (UserProfile u : allUsers) {
            String name = u.getFullName() != null ? u.getFullName().toLowerCase() : "";
            String email = u.getEmail() != null ? u.getEmail().toLowerCase() : "";
            if (lower.isEmpty() || name.contains(lower) || email.contains(lower)) {
                filtered.add(u);
            }
        }
        adapter.setUsers(filtered);
        if (filtered.isEmpty()) {
            rvUsers.setVisibility(View.GONE);
            layoutEmpty.setVisibility(View.VISIBLE);
            tvEmptyMsg.setText(getString(R.string.admin_no_users));
        } else {
            rvUsers.setVisibility(View.VISIBLE);
            layoutEmpty.setVisibility(View.GONE);
        }
    }

    private void showBackendUrlDialog() {
        TextInputLayout til = new TextInputLayout(this);
        til.setHint("Admin Backend URL (optional)");
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        til.setPadding(pad, pad / 2, pad, 0);

        TextInputEditText et = new TextInputEditText(this);
        et.setHint("http://10.0.2.2:3000");
        et.setText(prefManager.getAdminBackendUrl());
        til.addView(et);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Trusted Admin Backend")
                .setMessage("Enter the URL of your firebase-admin backend server (admin-backend-server.js) to enable Firebase Auth-level user disabling.")
                .setView(til)
                .setPositiveButton(R.string.dialog_confirm, (d, w) -> {
                    String url = et.getText() != null ? et.getText().toString().trim() : "";
                    prefManager.setAdminBackendUrl(url);
                    Toast.makeText(this, url.isEmpty() ? "Backend URL cleared" : "Backend URL saved", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    private void handleUnauthorized(String message) {
        pbLoading.setVisibility(View.GONE);
        syncManager.signOut();
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void signOutAdmin() {
        syncManager.signOut();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    public void onUserClick(UserProfile user) {
        Intent intent = new Intent(this, AdminUserDetailActivity.class);
        intent.putExtra(AdminUserDetailActivity.EXTRA_USER_PROFILE, user);
        startActivity(intent);
    }
}
