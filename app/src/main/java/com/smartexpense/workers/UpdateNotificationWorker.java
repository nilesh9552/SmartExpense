package com.smartexpense.workers;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.smartexpense.utils.UpdateManager;

public class UpdateNotificationWorker extends Worker {
    public UpdateNotificationWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        UpdateManager.checkForUpdateNotification(getApplicationContext());
        return Result.success();
    }
}
