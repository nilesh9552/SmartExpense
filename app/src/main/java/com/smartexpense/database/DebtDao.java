package com.smartexpense.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import com.smartexpense.models.DebtRecord;
import java.util.List;

@Dao
public interface DebtDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertDebt(DebtRecord record);

    @Update
    int updateDebt(DebtRecord record);

    @Query("DELETE FROM debt_records WHERE id = :id AND COALESCE(user_id, '') = :userId")
    int deleteDebt(long id, String userId);

    @Query("SELECT * FROM debt_records WHERE COALESCE(user_id, '') = :userId ORDER BY settled ASC, created_at DESC, id DESC")
    List<DebtRecord> getAllDebts(String userId);

    @Query("SELECT * FROM debt_records WHERE COALESCE(user_id, '') = :userId AND settled = :settled ORDER BY created_at DESC, id DESC")
    List<DebtRecord> getDebtsBySettled(String userId, boolean settled);

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM debt_records WHERE COALESCE(user_id, '') = :userId AND settled = 0 AND type = :type")
    double getTotalPendingByType(String userId, String type);

    @Query("DELETE FROM debt_records WHERE COALESCE(user_id, '') = :userId")
    void deleteDebtsForUser(String userId);
}
