package com.smartexpense.models;

/**
 * Unified chronological item representing either an Expense or an Income entry in transaction history.
 */
public class HistoryItem {

    public enum Type {
        EXPENSE,
        INCOME
    }

    private final Type type;
    private final Expense expense;
    private final Income income;

    private HistoryItem(Type type, Expense expense, Income income) {
        this.type = type;
        this.expense = expense;
        this.income = income;
    }

    public static HistoryItem fromExpense(Expense expense) {
        return new HistoryItem(Type.EXPENSE, expense, null);
    }

    public static HistoryItem fromIncome(Income income) {
        return new HistoryItem(Type.INCOME, null, income);
    }

    public Type getType() {
        return type;
    }

    public boolean isIncome() {
        return type == Type.INCOME && income != null;
    }

    public long getId() {
        return isIncome() ? income.getId() : (expense != null ? expense.getId() : 0L);
    }

    public String getName() {
        String name = isIncome() ? income.getName() : (expense != null ? expense.getName() : "");
        return name != null ? name : "";
    }

    public double getAmount() {
        return isIncome() ? income.getAmount() : (expense != null ? expense.getAmount() : 0.0);
    }

    public String getCategory() {
        String cat = isIncome() ? income.getCategory() : (expense != null ? expense.getCategory() : "");
        return cat != null ? cat : "";
    }

    public String getPaymentMethod() {
        String pm = isIncome() ? income.getPaymentMethod() : (expense != null ? expense.getPaymentMethod() : "");
        return pm != null ? pm : "";
    }

    public long getDate() {
        return isIncome() ? income.getDate() : (expense != null ? expense.getDate() : 0L);
    }

    public Expense getExpense() {
        return expense;
    }

    public Income getIncome() {
        return income;
    }
}
