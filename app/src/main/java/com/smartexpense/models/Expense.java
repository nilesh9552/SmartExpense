package com.smartexpense.models;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import java.io.Serializable;
import java.util.UUID;

/**
 * Model representing a single expense transaction stored in Room database.
 */
@Entity(
        tableName = "expenses",
        indices = {
                @Index(value = "expense_date", name = "idx_expenses_date"),
                @Index(value = "category", name = "idx_expenses_category")
        }
)
public class Expense implements Serializable {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    private long id;

    @ColumnInfo(name = "expense_name")
    private String name;

    @ColumnInfo(name = "amount")
    private double amount;

    @ColumnInfo(name = "category")
    private String category;

    @ColumnInfo(name = "payment_method")
    private String paymentMethod;

    @ColumnInfo(name = "expense_date")
    private long date;

    @ColumnInfo(name = "notes")
    private String notes;

    @ColumnInfo(name = "created_at")
    private long createdAt;

    @ColumnInfo(name = "receipt_uri")
    private String receiptUri;

    @ColumnInfo(name = "sync_status", defaultValue = "1")
    private int syncStatus = 1; // 0 = synced, 1 = pending_sync, 2 = pending_delete

    @ColumnInfo(name = "sync_id")
    private String syncId;

    @ColumnInfo(name = "updated_at", defaultValue = "0")
    private long updatedAt;

    @ColumnInfo(name = "user_id")
    private String userId;

    public Expense() {
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = this.createdAt;
        this.syncId = UUID.randomUUID().toString();
        this.syncStatus = 1;
    }

    @Ignore
    public Expense(String name, double amount, String category, String paymentMethod, long date, String notes) {
        this();
        this.name = name;
        this.amount = amount;
        this.category = category;
        this.paymentMethod = paymentMethod;
        this.date = date;
        this.notes = notes;
    }

    @Ignore
    public Expense(long id, String name, double amount, String category, String paymentMethod, long date, String notes, long createdAt) {
        this(name, amount, category, paymentMethod, date, notes);
        this.id = id;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
        this.updatedAt = System.currentTimeMillis();
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
        this.updatedAt = System.currentTimeMillis();
    }

    public long getDate() {
        return date;
    }

    public void setDate(long date) {
        this.date = date;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
        this.updatedAt = System.currentTimeMillis();
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public String getReceiptUri() {
        return receiptUri;
    }

    public void setReceiptUri(String receiptUri) {
        this.receiptUri = receiptUri;
        this.updatedAt = System.currentTimeMillis();
    }

    public int getSyncStatus() {
        return syncStatus;
    }

    public void setSyncStatus(int syncStatus) {
        this.syncStatus = syncStatus;
    }

    public String getSyncId() {
        if (syncId == null || syncId.isEmpty()) {
            syncId = UUID.randomUUID().toString();
        }
        return syncId;
    }

    public void setSyncId(String syncId) {
        this.syncId = syncId;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }
}
