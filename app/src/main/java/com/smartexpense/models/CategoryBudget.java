package com.smartexpense.models;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;
import java.io.Serializable;

/**
 * Model representing budget allocation and spent amount for a specific category.
 */
@Entity(tableName = "category_budgets")
public class CategoryBudget implements Serializable {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    private long id;

    @ColumnInfo(name = "category")
    private String category;

    @ColumnInfo(name = "budget_amount")
    private double budgetAmount;

    @Ignore
    private double spentAmount;

    public CategoryBudget() {
    }

    @Ignore
    public CategoryBudget(long id, String category, double budgetAmount) {
        this.id = id;
        this.category = category;
        this.budgetAmount = budgetAmount;
    }

    @Ignore
    public CategoryBudget(long id, String category, double budgetAmount, double spentAmount) {
        this.id = id;
        this.category = category;
        this.budgetAmount = budgetAmount;
        this.spentAmount = spentAmount;
    }

    @Ignore
    public CategoryBudget(String category, double budgetAmount, double spentAmount) {
        this(0, category, budgetAmount, spentAmount);
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public double getBudgetAmount() {
        return budgetAmount;
    }

    public void setBudgetAmount(double budgetAmount) {
        this.budgetAmount = budgetAmount;
    }

    public double getSpentAmount() {
        return spentAmount;
    }

    public void setSpentAmount(double spentAmount) {
        this.spentAmount = spentAmount;
    }

    public int getPercentageUsed() {
        if (budgetAmount <= 0) return 0;
        int pct = (int) Math.round((spentAmount / budgetAmount) * 100);
        return Math.min(pct, 100);
    }
}
