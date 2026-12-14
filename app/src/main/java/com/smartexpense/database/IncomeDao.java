package com.smartexpense.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import com.smartexpense.models.AnalyticsBucket;
import com.smartexpense.models.Income;
import java.util.List;

@Dao
public interface IncomeDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertIncome(Income income);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    List<Long> insertIncomes(List<Income> incomes);

    @Update
    int updateIncome(Income income);

    @Query("DELETE FROM incomes WHERE id = :id AND COALESCE(user_id, '') = :userId")
    int deleteIncome(long id, String userId);

    @Query("DELETE FROM incomes WHERE sync_id = :syncId AND COALESCE(user_id, '') = :userId")
    int deleteIncomeBySyncId(String syncId, String userId);

    @Query("SELECT * FROM incomes WHERE id = :id AND COALESCE(user_id, '') = :userId LIMIT 1")
    Income getIncomeById(long id, String userId);

    @Query("SELECT * FROM incomes WHERE sync_id = :syncId LIMIT 1")
    Income getIncomeBySyncId(String syncId);

    @Query("SELECT * FROM incomes WHERE sync_id = :syncId AND COALESCE(user_id, '') = :userId LIMIT 1")
    Income getIncomeBySyncIdForUser(String syncId, String userId);

    @Query("SELECT * FROM incomes WHERE COALESCE(user_id, '') = :userId ORDER BY income_date DESC, id DESC")
    List<Income> getAllIncomes(String userId);

    @Query("SELECT * FROM incomes WHERE COALESCE(user_id, '') = :userId ORDER BY income_date DESC, id DESC LIMIT :limit")
    List<Income> getRecentIncomes(String userId, int limit);

    @Query("SELECT * FROM incomes WHERE COALESCE(user_id, '') = :userId AND income_date >= :startDate AND income_date <= :endDate ORDER BY income_date DESC, id DESC")
    List<Income> getIncomesBetween(String userId, long startDate, long endDate);

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM incomes WHERE COALESCE(user_id, '') = :userId AND income_date >= :startDate AND income_date <= :endDate")
    double getTotalIncomeBetween(String userId, long startDate, long endDate);

    @Query("SELECT COUNT(*) FROM incomes WHERE COALESCE(user_id, '') = :userId AND income_date >= :startDate AND income_date <= :endDate")
    int getIncomeCountBetween(String userId, long startDate, long endDate);

    @Query("SELECT payment_method AS label, COALESCE(SUM(amount), 0.0) AS total, COUNT(*) AS count FROM incomes WHERE COALESCE(user_id, '') = :userId AND income_date >= :startDate AND income_date <= :endDate GROUP BY payment_method ORDER BY total DESC")
    List<AnalyticsBucket> getPaymentTotalsBetween(String userId, long startDate, long endDate);

    @Query("SELECT * FROM incomes WHERE COALESCE(user_id, '') = :userId " +
            "AND (income_name LIKE '%' || :query || '%' OR notes LIKE '%' || :query || '%') " +
            "AND (:category = 'All' OR category = :category) " +
            "AND (:startDate = 0 OR income_date >= :startDate) " +
            "AND (:endDate = 0 OR income_date <= :endDate) " +
            "ORDER BY income_date DESC, id DESC")
    List<Income> searchAndFilterIncomes(String userId, String query, String category, long startDate, long endDate);

    @Query("SELECT * FROM incomes WHERE COALESCE(user_id, '') = :userId AND sync_status > 0")
    List<Income> getPendingSyncIncomes(String userId);

    @Query("UPDATE incomes SET sync_status = 0 WHERE id = :id")
    void markIncomeSynced(long id);

    @Query("DELETE FROM incomes WHERE COALESCE(user_id, '') = :userId")
    void deleteIncomesForUser(String userId);

    @Query("DELETE FROM incomes")
    void deleteAllIncomes();
}
