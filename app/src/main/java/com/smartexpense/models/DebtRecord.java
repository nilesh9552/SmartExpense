package com.smartexpense.models;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import java.io.Serializable;
import java.util.UUID;

/**
 * Tracks money lent to others (LEND / to receive) or borrowed from others (BORROW / to pay).
 */
@Entity(
        tableName = "debt_records",
        indices = {
                @Index(value = "user_id", name = "idx_debt_user"),
                @Index(value = "settled", name = "idx_debt_settled")
        }
)
public class DebtRecord implements Serializable {

    public static final String TYPE_LEND = "LEND";
    public static final String TYPE_BORROW = "BORROW";

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    private long id;

    @ColumnInfo(name = "person_name")
    private String personName;

    @ColumnInfo(name = "amount")
    private double amount;

    @ColumnInfo(name = "type")
    private String type;

    @ColumnInfo(name = "note")
    private String note;

    @ColumnInfo(name = "due_date", defaultValue = "0")
    private long dueDate;

    @ColumnInfo(name = "created_at")
    private long createdAt;

    @ColumnInfo(name = "settled", defaultValue = "0")
    private boolean settled;

    @ColumnInfo(name = "settled_at", defaultValue = "0")
    private long settledAt;

    @ColumnInfo(name = "user_id")
    private String userId;

    @ColumnInfo(name = "sync_id")
    private String syncId;

    public DebtRecord() {
        this.createdAt = System.currentTimeMillis();
        this.syncId = UUID.randomUUID().toString();
    }

    @Ignore
    public DebtRecord(String personName, double amount, String type, String note, long dueDate) {
        this();
        this.personName = personName;
        this.amount = amount;
        this.type = type;
        this.note = note;
        this.dueDate = dueDate;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getPersonName() { return personName; }
    public void setPersonName(String personName) { this.personName = personName; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public long getDueDate() { return dueDate; }
    public void setDueDate(long dueDate) { this.dueDate = dueDate; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public boolean isSettled() { return settled; }
    public void setSettled(boolean settled) { this.settled = settled; }

    public long getSettledAt() { return settledAt; }
    public void setSettledAt(long settledAt) { this.settledAt = settledAt; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getSyncId() { return syncId; }
    public void setSyncId(String syncId) { this.syncId = syncId; }

    public boolean isLend() {
        return TYPE_LEND.equalsIgnoreCase(type);
    }
}
