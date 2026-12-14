package com.smartexpense;

import android.app.Application;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import com.smartexpense.database.AppDatabase;
import com.smartexpense.utils.NotificationUtils;
import com.smartexpense.utils.PreferenceManager;
import com.smartexpense.workers.CloudSyncWorker;
import com.smartexpense.workers.RecurringTransactionWorker;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class SmartExpenseApp extends Application {

    private static final String WORK_RECURRING = "work_recurring_transactions";
    private static final String WORK_CLOUD_SYNC = "work_cloud_sync";
    private static final String WORK_UPDATE_CHECK = "work_update_check";

    @Override
    public void onCreate() {
        super.onCreate();

        PreferenceManager prefManager = new PreferenceManager(this);

        // First launch default configurations: Indian Rupee ₹0 budget friendly defaults
        if (prefManager.isFirstLaunch()) {
            prefManager.setCurrency("INR", "₹");
            prefManager.setMonthlyBudget(25000.0);
            prefManager.setFirstLaunchCompleted();
        }

        // Apply dark mode preference
        int mode = prefManager.getDarkMode();
        if (mode == PreferenceManager.MODE_LIGHT) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        } else if (mode == PreferenceManager.MODE_DARK) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        }

        // Initialize notification channels
        NotificationUtils.createNotificationChannel(this);

        // Pre-warm Room database instance in background
        Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase.getInstance(this);
        });

        // Setup background recurring transactions and cloud sync workers
        setupBackgroundWorkers();
    }

    private void setupBackgroundWorkers() {
        WorkManager workManager = WorkManager.getInstance(this);

        // 1. Recurring Transaction Worker (every 12 hours)
        PeriodicWorkRequest recurringWork = new PeriodicWorkRequest.Builder(
                RecurringTransactionWorker.class,
                12, TimeUnit.HOURS
        ).build();

        workManager.enqueueUniquePeriodicWork(
                WORK_RECURRING,
                ExistingPeriodicWorkPolicy.KEEP,
                recurringWork
        );

        // 2. Cloud Sync Worker (every 6 hours when connected to network)
        Constraints syncConstraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        PeriodicWorkRequest syncWork = new PeriodicWorkRequest.Builder(
                CloudSyncWorker.class,
                6, TimeUnit.HOURS
        )
        .setConstraints(syncConstraints)
        .build();

        workManager.enqueueUniquePeriodicWork(
                WORK_CLOUD_SYNC,
                ExistingPeriodicWorkPolicy.KEEP,
                syncWork
        );

        if (BuildConfig.ENABLE_SELF_UPDATE) {
            PeriodicWorkRequest updateWork = new PeriodicWorkRequest.Builder(
                    com.smartexpense.workers.UpdateNotificationWorker.class,
                    24, TimeUnit.HOURS
            ).setConstraints(syncConstraints).build();
            workManager.enqueueUniquePeriodicWork(
                    WORK_UPDATE_CHECK,
                    ExistingPeriodicWorkPolicy.KEEP,
                    updateWork
            );
        }
    }
}
