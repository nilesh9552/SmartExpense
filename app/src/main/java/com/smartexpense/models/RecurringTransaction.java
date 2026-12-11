package com.smartexpense.models;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;
import java.io.Serializable;

/**
 * Model representing a recurring transaction template (Expense or Income).
 */
@Entity(tableName = "recurring_transactions")
public class RecurringTransaction implements Serializable {

    public static final String FREQ_DAILY = "DAILY";
    public static final String FREQ_WEEKLY = "WEEKLY";
    public static final String FREQ_MONTHLY = "MONTHLY";
    public static final String FREQ_YEARLY = "YEARLY";

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    private long id;

    @ColumnInfo(name = "name")
    private String name;

    @ColumnInfo(name = "amount")
    private double amount;

    @ColumnInfo(name = "type")
    private String type; // EXPENSE or INCOME

    @ColumnInfo(name = "category")
    private String category;

    @ColumnInfo(name = "payment_method")
    private String paymentMethod;

    @ColumnInfo(name = "frequency")
    private String frequency;

    @ColumnInfo(name = "start_date")
    private long startDate;

    @ColumnInfo(name = "end_date")
    private Long endDate;

    @ColumnInfo(name = "next_occurrence")
    private long nextOccurrence;

    @ColumnInfo(name = "last_processed_date")
    private Long lastProcessedDate;

    @ColumnInfo(name = "is_enabled", defaultValue = "1")
    private boolean isEnabled = true;

    @ColumnInfo(name = "auto_record", defaultValue = "1")
    private boolean autoRecord = true;

    @ColumnInfo(name = "notes")
    private String notes;

    public RecurringTransaction() {
    }

    @Ignore
    public RecurringTransaction(String name, double amount, String type, String category, String paymentMethod,
                                String frequency, long startDate, Long endDate, long nextOccurrence,
                                boolean isEnabled, boolean autoRecord, String notes) {
        this.name = name;
        this.amount = amount;
        this.type = type;
        this.category = category;
        this.paymentMethod = paymentMethod;
        this.frequency = frequency;
        this.startDate = startDate;
        this.endDate = endDate;
        this.nextOccurrence = nextOccurrence;
        this.isEnabled = isEnabled;
        this.autoRecord = autoRecord;
        this.notes = notes;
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
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getFrequency() {
        return frequency;
    }

    public void setFrequency(String frequency) {
        this.frequency = frequency;
    }

    public long getStartDate() {
        return startDate;
    }

    public void setStartDate(long startDate) {
        this.startDate = startDate;
    }

    public Long getEndDate() {
        return endDate;
    }

    public void setEndDate(Long endDate) {
        this.endDate = endDate;
    }

    public long getNextOccurrence() {
        return nextOccurrence;
    }

    public void setNextOccurrence(long nextOccurrence) {
        this.nextOccurrence = nextOccurrence;
    }

    public Long getLastProcessedDate() {
        return lastProcessedDate;
    }

    public void setLastProcessedDate(Long lastProcessedDate) {
        this.lastProcessedDate = lastProcessedDate;
    }

    public boolean isEnabled() {
        return isEnabled;
    }

    public void setEnabled(boolean enabled) {
        isEnabled = enabled;
    }

    public boolean isAutoRecord() {
        return autoRecord;
    }

    public void setAutoRecord(boolean autoRecord) {
        this.autoRecord = autoRecord;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
