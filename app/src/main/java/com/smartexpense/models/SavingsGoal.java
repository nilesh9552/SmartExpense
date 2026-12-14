package com.smartexpense.models;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import java.io.Serializable;
import java.util.UUID;

/**
 * Tracks a personal financial savings target and cumulative progress.
 */
@Entity(
        tableName = "savings_goals",
        indices = {
                @Index(value = "user_id", name = "idx_goals_user")
        }
)
public class SavingsGoal implements Serializable {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    private long id;

    @ColumnInfo(name = "title")
    private String title;

    @ColumnInfo(name = "target_amount")
    private double targetAmount;

    @ColumnInfo(name = "saved_amount", defaultValue = "0")
    private double savedAmount;

    @ColumnInfo(name = "target_date", defaultValue = "0")
    private long targetDate;

    @ColumnInfo(name = "created_at")
    private long createdAt;

    @ColumnInfo(name = "user_id")
    private String userId;

    @ColumnInfo(name = "sync_id")
    private String syncId;

    public SavingsGoal() {
        this.createdAt = System.currentTimeMillis();
        this.syncId = UUID.randomUUID().toString();
    }

    @Ignore
    public SavingsGoal(String title, double targetAmount, double savedAmount, long targetDate) {
        this();
        this.title = title;
        this.targetAmount = targetAmount;
        this.savedAmount = savedAmount;
        this.targetDate = targetDate;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public double getTargetAmount() { return targetAmount; }
    public void setTargetAmount(double targetAmount) { this.targetAmount = targetAmount; }

    public double getSavedAmount() { return savedAmount; }
    public void setSavedAmount(double savedAmount) { this.savedAmount = Math.max(0.0, savedAmount); }

    public long getTargetDate() { return targetDate; }
    public void setTargetDate(long targetDate) { this.targetDate = targetDate; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getSyncId() { return syncId; }
    public void setSyncId(String syncId) { this.syncId = syncId; }

    public int getProgressPercentage() {
        if (targetAmount <= 0) return 0;
        return (int) Math.min(100, Math.round((savedAmount / targetAmount) * 100.0));
    }

    public double getRemainingAmount() {
        return Math.max(0.0, targetAmount - savedAmount);
    }

    public boolean isCompleted() {
        return targetAmount > 0 && savedAmount >= targetAmount;
    }
}
