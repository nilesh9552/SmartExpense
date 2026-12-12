package com.smartexpense.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.smartexpense.R;
import com.smartexpense.fragments.AnalyticsFragment;
import com.smartexpense.fragments.DashboardFragment;
import com.smartexpense.fragments.HistoryFragment;
import com.smartexpense.fragments.SettingsFragment;
import com.smartexpense.models.UserProfile;
import com.smartexpense.repositories.ExpenseRepository;
import com.smartexpense.sync.FirebaseSyncManager;
import com.smartexpense.utils.AuthGuard;
import com.smartexpense.utils.UpdateManager;

public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNav;
    private FloatingActionButton fabAddExpense;

    private Fragment dashboardFragment;
    private Fragment historyFragment;
    private Fragment analyticsFragment;
    private Fragment settingsFragment;
    private Fragment activeFragment;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                // Permission result handled
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AuthGuard.requireAuthenticatedUser(this)) return;

        setContentView(R.layout.activity_main);

        initViews();
        setupNavigation(savedInstanceState);
        checkNotificationPermission();

        // Refresh profile quietly and trigger delta cloud sync when online
        FirebaseSyncManager syncManager = FirebaseSyncManager.getInstance(this);
        syncManager.fetchAndApplyUserProfile(syncManager.getCurrentUser(), new FirebaseSyncManager.AuthCallback() {
            @Override
            public void onSuccess(UserProfile profile) {
                if (!isFinishing() && !isDestroyed()) {
                    ExpenseRepository.getInstance(MainActivity.this).onUserSessionChanged();
                }
            }

            @Override
            public void onError(String message) {
                if (!isFinishing() && !isDestroyed() && !syncManager.isUserSignedIn()) {
                    AuthGuard.requireAuthenticatedUser(MainActivity.this);
                }
            }
        });
        syncManager.syncPendingOperations(() -> runOnUiThread(() ->
                ExpenseRepository.getInstance(this).onUserSessionChanged()
        ));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (AuthGuard.requireAuthenticatedUser(this)) {
            UpdateManager.resumePendingInstall(this);
            UpdateManager.checkInBackground(this);
        }
    }

    private void initViews() {
        bottomNav = findViewById(R.id.bottom_navigation);
        fabAddExpense = findViewById(R.id.fab_add_expense);

        fabAddExpense.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddEditExpenseActivity.class);
            startActivity(intent);
        });
    }

    private void setupNavigation(Bundle savedInstanceState) {
        FragmentManager fm = getSupportFragmentManager();

        if (savedInstanceState == null) {
            dashboardFragment = new DashboardFragment();
            historyFragment = new HistoryFragment();
            analyticsFragment = new AnalyticsFragment();
            settingsFragment = new SettingsFragment();
            fm.beginTransaction()
                    .add(R.id.fragment_container, settingsFragment, "4").hide(settingsFragment)
                    .add(R.id.fragment_container, analyticsFragment, "3").hide(analyticsFragment)
                    .add(R.id.fragment_container, historyFragment, "2").hide(historyFragment)
                    .add(R.id.fragment_container, dashboardFragment, "1")
                    .commit();
            activeFragment = dashboardFragment;
        } else {
            dashboardFragment = fm.findFragmentByTag("1");
            historyFragment = fm.findFragmentByTag("2");
            analyticsFragment = fm.findFragmentByTag("3");
            settingsFragment = fm.findFragmentByTag("4");
            if (dashboardFragment == null) dashboardFragment = new DashboardFragment();
            if (historyFragment == null) historyFragment = new HistoryFragment();
            if (analyticsFragment == null) analyticsFragment = new AnalyticsFragment();
            if (settingsFragment == null) settingsFragment = new SettingsFragment();
            activeFragment = dashboardFragment.isHidden() ? (historyFragment.isHidden() ? (analyticsFragment.isHidden() ? settingsFragment : analyticsFragment) : historyFragment) : dashboardFragment;
        }

        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) {
                switchFragment(dashboardFragment);
                return true;
            } else if (itemId == R.id.nav_history) {
                switchFragment(historyFragment);
                return true;
            } else if (itemId == R.id.nav_analytics) {
                switchFragment(analyticsFragment);
                return true;
            } else if (itemId == R.id.nav_settings) {
                switchFragment(settingsFragment);
                return true;
            }
            return false;
        });
    }

    private void switchFragment(Fragment targetFragment) {
        if (activeFragment != targetFragment) {
            getSupportFragmentManager().beginTransaction()
                    .hide(activeFragment)
                    .show(targetFragment)
                    .commit();
            activeFragment = targetFragment;
        }
    }

    public void navigateToTab(int navItemId) {
        if (bottomNav != null) {
            bottomNav.setSelectedItemId(navItemId);
        }
    }

    private void checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }
}
