package com.smartexpense.models;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import java.io.Serializable;

/**
 * Model representing a payment method (Cash, UPI, Credit Card, etc.).
 */
@Entity(
        tableName = "payment_methods",
        indices = {@Index(value = "name", unique = true, name = "idx_payment_methods_name")}
)
public class PaymentMethod implements Serializable {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    private long id;

    @ColumnInfo(name = "name")
    private String name;

    @ColumnInfo(name = "is_enabled", defaultValue = "1")
    private boolean isEnabled = true;

    @ColumnInfo(name = "is_default", defaultValue = "0")
    private boolean isDefault = false;

    public PaymentMethod() {
    }

    @Ignore
    public PaymentMethod(String name, boolean isEnabled, boolean isDefault) {
        this.name = name;
        this.isEnabled = isEnabled;
        this.isDefault = isDefault;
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

    public boolean isEnabled() {
        return isEnabled;
    }

    public void setEnabled(boolean enabled) {
        isEnabled = enabled;
    }

    public boolean isDefault() {
        return isDefault;
    }

    public void setDefault(boolean aDefault) {
        isDefault = aDefault;
    }
}
