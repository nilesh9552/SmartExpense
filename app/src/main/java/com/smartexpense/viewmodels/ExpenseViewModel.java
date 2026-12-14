package com.smartexpense.viewmodels;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import com.smartexpense.models.Category;
import com.smartexpense.models.CategoryBudget;
import com.smartexpense.models.CategorySummary;
import com.smartexpense.models.DebtRecord;
import com.smartexpense.models.Expense;
import com.smartexpense.models.HistoryItem;
import com.smartexpense.models.Income;
import com.smartexpense.models.PaymentMethod;
import com.smartexpense.models.RecurringTransaction;
import com.smartexpense.models.SavingsGoal;
import com.smartexpense.repositories.ExpenseRepository;
import java.util.List;

public class ExpenseViewModel extends AndroidViewModel {

    private final ExpenseRepository repository;

    public ExpenseViewModel(@NonNull Application application) {
        super(application);
        this.repository = ExpenseRepository.getInstance(application);
    }

    // LiveData
    public LiveData<List<Expense>> getAllExpenses() {
        return repository.getAllExpensesLiveData();
    }

    public LiveData<List<Expense>> getRecentExpenses() {
        return repository.getRecentExpensesLiveData();
    }

    public LiveData<List<Income>> getAllIncomes() {
        return repository.getAllIncomesLiveData();
    }

    public LiveData<Double> getTodaySpending() {
        return repository.getTodaySpendingLiveData();
    }

    public LiveData<Double> getMonthlySpending() {
        return repository.getMonthlySpendingLiveData();
    }

    public LiveData<Double> getMonthlyIncome() {
        return repository.getMonthlyIncomeLiveData();
    }

    public LiveData<Double> getNetBalance() {
        return repository.getNetBalanceLiveData();
    }

    public LiveData<List<CategorySummary>> getMonthlyCategories() {
        return repository.getMonthlyCategoriesLiveData();
    }

    public LiveData<List<Expense>> getFilteredExpenses() {
        return repository.getFilteredExpensesLiveData();
    }

    public LiveData<List<HistoryItem>> getFilteredHistoryItems() {
        return repository.getFilteredHistoryItemsLiveData();
    }

    public LiveData<List<CategoryBudget>> getCategoryBudgetsLiveData() {
        return repository.getCategoryBudgetsLiveData();
    }

    // Expense CRUD
    public void insertExpense(Expense expense, ExpenseRepository.RepositoryCallback<Long> callback) {
        repository.insertExpense(expense, callback);
    }

    public void updateExpense(Expense expense, ExpenseRepository.RepositoryCallback<Integer> callback) {
        repository.updateExpense(expense, callback);
    }

    public void deleteExpense(long id, ExpenseRepository.RepositoryCallback<Integer> callback) {
        repository.deleteExpense(id, callback);
    }

    public void getExpenseById(long id, ExpenseRepository.RepositoryCallback<Expense> callback) {
        repository.getExpenseById(id, callback);
    }

    // Income CRUD
    public void insertIncome(Income income, ExpenseRepository.RepositoryCallback<Long> callback) {
        repository.insertIncome(income, callback);
    }

    public void updateIncome(Income income, ExpenseRepository.RepositoryCallback<Integer> callback) {
        repository.updateIncome(income, callback);
    }

    public void deleteIncome(long id, ExpenseRepository.RepositoryCallback<Integer> callback) {
        repository.deleteIncome(id, callback);
    }

    public void getIncomeById(long id, ExpenseRepository.RepositoryCallback<Income> callback) {
        repository.getIncomeById(id, callback);
    }

    // Data control & filters
    public void refreshDashboardData() {
        repository.refreshDashboardData();
    }

    public void loadAllExpenses() {
        repository.loadAllExpenses();
    }

    public void filterExpenses(String query, String category, long startDate, long endDate) {
        repository.filterExpenses(query, category, startDate, endDate);
    }

    public void filterHistory(String typeFilter, String query, String category, long startDate, long endDate) {
        repository.filterHistory(typeFilter, query, category, startDate, endDate);
    }

    public void getAnalyticsData(long startDate, long endDate, ExpenseRepository.RepositoryCallback<ExpenseRepository.AnalyticsResult> callback) {
        repository.getAnalyticsData(startDate, endDate, callback);
    }

    // Budgets
    public void getCategoryBudgets(ExpenseRepository.RepositoryCallback<List<CategoryBudget>> callback) {
        repository.getCategoryBudgets(callback);
    }

    public void setCategoryBudget(String category, double amount, ExpenseRepository.RepositoryCallback<Void> callback) {
        repository.setCategoryBudget(category, amount, callback);
    }

    public void deleteCategoryBudget(String category, ExpenseRepository.RepositoryCallback<Void> callback) {
        repository.deleteCategoryBudget(category, callback);
    }

    // Categories and Payment Methods
    public void getCategories(String type, ExpenseRepository.RepositoryCallback<List<Category>> callback) {
        repository.getCategories(type, callback);
    }

    public void insertCategory(Category category, ExpenseRepository.RepositoryCallback<Long> callback) {
        repository.insertCategory(category, callback);
    }

    public void deleteCategory(long id, ExpenseRepository.RepositoryCallback<Integer> callback) {
        repository.deleteCategory(id, callback);
    }

    public void getDebtRecords(ExpenseRepository.RepositoryCallback<List<DebtRecord>> callback) {
        repository.getDebtRecords(callback);
    }

    public void insertDebt(DebtRecord record, ExpenseRepository.RepositoryCallback<Long> callback) {
        repository.insertDebt(record, callback);
    }

    public void updateDebt(DebtRecord record, ExpenseRepository.RepositoryCallback<Integer> callback) {
        repository.updateDebt(record, callback);
    }

    public void deleteDebt(long id, ExpenseRepository.RepositoryCallback<Integer> callback) {
        repository.deleteDebt(id, callback);
    }

    public void getSavingsGoals(ExpenseRepository.RepositoryCallback<List<SavingsGoal>> callback) {
        repository.getSavingsGoals(callback);
    }

    public void insertSavingsGoal(SavingsGoal goal, ExpenseRepository.RepositoryCallback<Long> callback) {
        repository.insertSavingsGoal(goal, callback);
    }

    public void updateSavingsGoal(SavingsGoal goal, ExpenseRepository.RepositoryCallback<Integer> callback) {
        repository.updateSavingsGoal(goal, callback);
    }

    public void deleteSavingsGoal(long id, ExpenseRepository.RepositoryCallback<Integer> callback) {
        repository.deleteSavingsGoal(id, callback);
    }

    public void getPaymentMethods(ExpenseRepository.RepositoryCallback<List<PaymentMethod>> callback) {
        repository.getPaymentMethods(callback);
    }

    // Recurring Transactions
    public void getRecurringTransactions(ExpenseRepository.RepositoryCallback<List<RecurringTransaction>> callback) {
        repository.getRecurringTransactions(callback);
    }

    public void insertRecurringTransaction(RecurringTransaction tx, ExpenseRepository.RepositoryCallback<Long> callback) {
        repository.insertRecurringTransaction(tx, callback);
    }

    public void deleteRecurringTransaction(long id, ExpenseRepository.RepositoryCallback<Void> callback) {
        repository.deleteRecurringTransaction(id, callback);
    }
}
