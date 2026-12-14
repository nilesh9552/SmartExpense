package com.smartexpense.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import com.smartexpense.models.SavingsGoal;
import java.util.List;

@Dao
public interface SavingsGoalDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertGoal(SavingsGoal goal);

    @Update
    int updateGoal(SavingsGoal goal);

    @Query("DELETE FROM savings_goals WHERE id = :id AND COALESCE(user_id, '') = :userId")
    int deleteGoal(long id, String userId);

    @Query("SELECT * FROM savings_goals WHERE COALESCE(user_id, '') = :userId ORDER BY created_at DESC, id DESC")
    List<SavingsGoal> getAllGoals(String userId);

    @Query("DELETE FROM savings_goals WHERE COALESCE(user_id, '') = :userId")
    void deleteGoalsForUser(String userId);
}
