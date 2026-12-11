package com.smartexpense.workers;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.smartexpense.repositories.ExpenseRepository;

public class RecurringTransactionWorker extends Worker {

    public RecurringTransactionWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            ExpenseRepository repository = ExpenseRepository.getInstance(getApplicationContext());
            repository.processDueRecurringTransactions();
            return Result.success();
        } catch (Exception e) {
            return Result.retry();
        }
    }
}
