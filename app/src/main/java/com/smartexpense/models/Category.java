package com.smartexpense.models;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import java.io.Serializable;

/**
 * Model representing a transaction category (Expense or Income).
 */
@Entity(
        tableName = "categories",
        indices = {@Index(value = {"name", "type"}, unique = true, name = "idx_categories_name_type")}
)
public class Category implements Serializable {

    public static final String TYPE_EXPENSE = "EXPENSE";
    public static final String TYPE_INCOME = "INCOME";

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    private long id;

    @ColumnInfo(name = "name")
    private String name;

    @ColumnInfo(name = "type")
    private String type; // EXPENSE or INCOME

    @ColumnInfo(name = "color_hex")
    private String colorHex;

    @ColumnInfo(name = "icon_name")
    private String iconName;

    @ColumnInfo(name = "is_default", defaultValue = "0")
    private boolean isDefault;

    public Category() {
    }

    @Ignore
    public Category(String name, String type, String colorHex, String iconName, boolean isDefault) {
        this.name = name;
        this.type = type;
        this.colorHex = colorHex;
        this.iconName = iconName;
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

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getColorHex() {
        return colorHex;
    }

    public void setColorHex(String colorHex) {
        this.colorHex = colorHex;
    }

    public String getIconName() {
        return iconName;
    }

    public void setIconName(String iconName) {
        this.iconName = iconName;
    }

    public boolean isDefault() {
        return isDefault;
    }

    public void setDefault(boolean aDefault) {
        isDefault = aDefault;
    }
}
