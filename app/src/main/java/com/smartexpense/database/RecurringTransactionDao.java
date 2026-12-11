package com.smartexpense.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import com.smartexpense.models.RecurringTransaction;
import java.util.List;

@Dao
public interface RecurringTransactionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertRecurringTransaction(RecurringTransaction transaction);

    @Update
    int updateRecurringTransaction(RecurringTransaction transaction);

    @Query("DELETE FROM recurring_transactions WHERE id = :id")
    int deleteRecurringTransaction(long id);

    @Query("SELECT * FROM recurring_transactions WHERE id = :id LIMIT 1")
    RecurringTransaction getById(long id);

    @Query("SELECT * FROM recurring_transactions ORDER BY next_occurrence ASC")
    List<RecurringTransaction> getAllRecurringTransactions();

    @Query("SELECT * FROM recurring_transactions WHERE is_enabled = 1 AND next_occurrence <= :currentTimestamp")
    List<RecurringTransaction> getDueRecurringTransactions(long currentTimestamp);

    @Query("SELECT COUNT(*) FROM recurring_transactions WHERE is_enabled = 1")
    int getActiveCount();
}
