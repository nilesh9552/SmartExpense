package com.smartexpense.workers;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.smartexpense.sync.FirebaseSyncManager;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class CloudSyncWorker extends Worker {

    public CloudSyncWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        FirebaseSyncManager syncManager = FirebaseSyncManager.getInstance(getApplicationContext());
        if (!syncManager.isFirebaseAvailable() || !syncManager.isUserSignedIn()) {
            return Result.success();
        }

        CountDownLatch latch = new CountDownLatch(1);
        syncManager.syncPendingOperations(latch::countDown);

        try {
            boolean completed = latch.await(60, TimeUnit.SECONDS);
            return completed ? Result.success() : Result.retry();
        } catch (InterruptedException e) {
            return Result.retry();
        }
    }
}
