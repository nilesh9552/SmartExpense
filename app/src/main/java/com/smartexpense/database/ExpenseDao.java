package com.smartexpense.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import com.smartexpense.models.Expense;
import com.smartexpense.models.AnalyticsBucket;
import java.util.List;

@Dao
public interface ExpenseDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertExpense(Expense expense);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    List<Long> insertExpenses(List<Expense> expenses);

    @Update
    int updateExpense(Expense expense);

    @Query("DELETE FROM expenses WHERE id = :id AND COALESCE(user_id, '') = :userId")
    int deleteExpense(long id, String userId);

    @Query("DELETE FROM expenses WHERE sync_id = :syncId AND COALESCE(user_id, '') = :userId")
    int deleteExpenseBySyncId(String syncId, String userId);

    @Query("SELECT * FROM expenses WHERE id = :id AND COALESCE(user_id, '') = :userId LIMIT 1")
    Expense getExpenseById(long id, String userId);

    @Query("SELECT * FROM expenses WHERE sync_id = :syncId LIMIT 1")
    Expense getExpenseBySyncId(String syncId);

    @Query("SELECT * FROM expenses WHERE sync_id = :syncId AND COALESCE(user_id, '') = :userId LIMIT 1")
    Expense getExpenseBySyncIdForUser(String syncId, String userId);

    @Query("SELECT * FROM expenses WHERE COALESCE(user_id, '') = :userId ORDER BY expense_date DESC, id DESC")
    List<Expense> getAllExpenses(String userId);

    @Query("SELECT * FROM expenses WHERE COALESCE(user_id, '') = :userId ORDER BY expense_date DESC, id DESC LIMIT :limit")
    List<Expense> getRecentExpenses(String userId, int limit);

    @Query("SELECT * FROM expenses WHERE COALESCE(user_id, '') = :userId AND expense_date >= :startDate AND expense_date <= :endDate ORDER BY expense_date DESC, id DESC")
    List<Expense> getExpensesBetween(String userId, long startDate, long endDate);

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM expenses WHERE COALESCE(user_id, '') = :userId AND expense_date >= :startDate AND expense_date <= :endDate")
    double getTotalSpentBetween(String userId, long startDate, long endDate);

    @Query("SELECT COUNT(*) FROM expenses WHERE COALESCE(user_id, '') = :userId AND expense_date >= :startDate AND expense_date <= :endDate")
    int getExpenseCountBetween(String userId, long startDate, long endDate);

    @Query("SELECT category AS label, COALESCE(SUM(amount), 0.0) AS total, COUNT(*) AS count FROM expenses WHERE COALESCE(user_id, '') = :userId AND expense_date >= :startDate AND expense_date <= :endDate GROUP BY category ORDER BY total DESC")
    List<AnalyticsBucket> getCategoryTotalsBetween(String userId, long startDate, long endDate);

    @Query("SELECT payment_method AS label, COALESCE(SUM(amount), 0.0) AS total, COUNT(*) AS count FROM expenses WHERE COALESCE(user_id, '') = :userId AND expense_date >= :startDate AND expense_date <= :endDate GROUP BY payment_method ORDER BY total DESC")
    List<AnalyticsBucket> getPaymentTotalsBetween(String userId, long startDate, long endDate);

    @Query("SELECT strftime('%Y-%m-%d', expense_date / 1000, 'unixepoch', 'localtime') AS label, COALESCE(SUM(amount), 0.0) AS total, COUNT(*) AS count FROM expenses WHERE COALESCE(user_id, '') = :userId AND expense_date >= :startDate AND expense_date <= :endDate GROUP BY label ORDER BY label")
    List<AnalyticsBucket> getDailyTotalsBetween(String userId, long startDate, long endDate);

    @Query("SELECT strftime('%Y-%m', expense_date / 1000, 'unixepoch', 'localtime') AS label, COALESCE(SUM(amount), 0.0) AS total, COUNT(*) AS count FROM expenses WHERE COALESCE(user_id, '') = :userId AND expense_date >= :startDate AND expense_date <= :endDate GROUP BY label ORDER BY label")
    List<AnalyticsBucket> getMonthlyTotalsBetween(String userId, long startDate, long endDate);

    @Query("SELECT * FROM expenses WHERE COALESCE(user_id, '') = :userId " +
            "AND (expense_name LIKE '%' || :query || '%' OR notes LIKE '%' || :query || '%') " +
            "AND (:category = 'All' OR category = :category) " +
            "AND (:startDate = 0 OR expense_date >= :startDate) " +
            "AND (:endDate = 0 OR expense_date <= :endDate) " +
            "ORDER BY expense_date DESC, id DESC")
    List<Expense> searchAndFilterExpenses(String userId, String query, String category, long startDate, long endDate);

    @Query("SELECT * FROM expenses WHERE COALESCE(user_id, '') = :userId AND sync_status > 0")
    List<Expense> getPendingSyncExpenses(String userId);

    @Query("UPDATE expenses SET sync_status = 0 WHERE id = :id")
    void markExpenseSynced(long id);

    @Query("DELETE FROM expenses WHERE COALESCE(user_id, '') = :userId")
    void deleteExpensesForUser(String userId);

    @Query("DELETE FROM expenses")
    void deleteAllExpenses();
}
