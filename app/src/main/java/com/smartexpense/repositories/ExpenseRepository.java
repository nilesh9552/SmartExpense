package com.smartexpense.repositories;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.smartexpense.database.AppDatabase;
import com.smartexpense.database.CategoryBudgetDao;
import com.smartexpense.database.CategoryDao;
import com.smartexpense.database.DebtDao;
import com.smartexpense.database.ExpenseDao;
import com.smartexpense.database.IncomeDao;
import com.smartexpense.database.PaymentMethodDao;
import com.smartexpense.database.RecurringTransactionDao;
import com.smartexpense.database.SavingsGoalDao;
import com.smartexpense.database.SyncQueueDao;
import com.smartexpense.models.AnalyticsBucket;
import com.smartexpense.models.Category;
import com.smartexpense.models.CategoryBudget;
import com.smartexpense.models.CategorySummary;
import com.smartexpense.models.DebtRecord;
import com.smartexpense.models.Expense;
import com.smartexpense.models.HistoryItem;
import com.smartexpense.models.Income;
import com.smartexpense.models.MonthlyComparison;
import com.smartexpense.models.PaymentMethod;
import com.smartexpense.models.RecurringTransaction;
import com.smartexpense.models.SavingsGoal;
import com.smartexpense.models.SyncQueueItem;
import com.smartexpense.sync.FirebaseSyncManager;
import com.smartexpense.utils.DateUtils;
import com.smartexpense.utils.AnalyticsRange;
import com.smartexpense.utils.NotificationUtils;
import com.smartexpense.utils.PreferenceManager;
import com.smartexpense.widgets.QuickExpenseWidgetProvider;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ExpenseRepository {

    public interface RepositoryCallback<T> {
        void onComplete(T result);
    }

    public static class AnalyticsResult {
        public double totalSpent;
        public double totalExpenses;
        public double totalIncome;
        public double netBalance;
        public int expenseCount;
        public int incomeCount;
        public double dailyAverage;
        public String highestCategory;
        public double highestCategoryAmount;
        public List<CategorySummary> summaries;
        public List<CategorySummary> categorySummaries;
        public List<Expense> expenses;
        public Map<String, Double> dailySpending;
        public Map<String, Double> paymentMethodSpending;
        public Map<String, Double> paymentMethodIncome;
        public Map<String, Double> previousCategoryTotals;
        public double previousPeriodIncome;
        public MonthlyComparison comparison;
        public MonthlyComparison monthlyComparison;

        public AnalyticsResult() {
            this.summaries = new ArrayList<>();
            this.categorySummaries = new ArrayList<>();
            this.expenses = new ArrayList<>();
            this.dailySpending = new LinkedHashMap<>();
            this.paymentMethodSpending = new LinkedHashMap<>();
            this.paymentMethodIncome = new LinkedHashMap<>();
            this.previousCategoryTotals = new LinkedHashMap<>();
        }
    }

    private static ExpenseRepository instance;
    private final Context context;
    private final AppDatabase database;
    private final ExpenseDao expenseDao;
    private final IncomeDao incomeDao;
    private final CategoryBudgetDao budgetDao;
    private final CategoryDao categoryDao;
    private final PaymentMethodDao paymentMethodDao;
    private final RecurringTransactionDao recurringDao;
    private final SyncQueueDao syncQueueDao;
    private final DebtDao debtDao;
    private final SavingsGoalDao savingsGoalDao;

    private final ExecutorService executor;
    private final Handler mainHandler;

    // LiveData
    private final MutableLiveData<List<Expense>> allExpensesLiveData = new MutableLiveData<>();
    private final MutableLiveData<List<Expense>> recentExpensesLiveData = new MutableLiveData<>();
    private final MutableLiveData<List<Income>> allIncomesLiveData = new MutableLiveData<>();
    private final MutableLiveData<Double> todaySpendingLiveData = new MutableLiveData<>();
    private final MutableLiveData<Double> monthlySpendingLiveData = new MutableLiveData<>();
    private final MutableLiveData<Double> monthlyIncomeLiveData = new MutableLiveData<>();
    private final MutableLiveData<Double> netBalanceLiveData = new MutableLiveData<>();
    private final MutableLiveData<List<CategorySummary>> monthlyCategoriesLiveData = new MutableLiveData<>();
    private final MutableLiveData<List<Expense>> filteredExpensesLiveData = new MutableLiveData<>();
    private final MutableLiveData<List<HistoryItem>> filteredHistoryItemsLiveData = new MutableLiveData<>();
    private final MutableLiveData<List<CategoryBudget>> categoryBudgetsLiveData = new MutableLiveData<>();

    public static synchronized ExpenseRepository getInstance(Context context) {
        if (instance == null) {
            instance = new ExpenseRepository(context.getApplicationContext());
        }
        return instance;
    }

    private ExpenseRepository(Context context) {
        this.context = context;
        this.database = AppDatabase.getInstance(context);
        this.expenseDao = database.expenseDao();
        this.incomeDao = database.incomeDao();
        this.budgetDao = database.categoryBudgetDao();
        this.categoryDao = database.categoryDao();
        this.paymentMethodDao = database.paymentMethodDao();
        this.recurringDao = database.recurringTransactionDao();
        this.syncQueueDao = database.syncQueueDao();
        this.debtDao = database.debtDao();
        this.savingsGoalDao = database.savingsGoalDao();

        this.executor = Executors.newFixedThreadPool(4);
        this.mainHandler = new Handler(Looper.getMainLooper());

        refreshDashboardData();
        loadAllExpenses();
        loadAllIncomes();
    }

    // LiveData getters
    public LiveData<List<Expense>> getAllExpensesLiveData() { return allExpensesLiveData; }
    public LiveData<List<Expense>> getRecentExpensesLiveData() { return recentExpensesLiveData; }
    public LiveData<List<Income>> getAllIncomesLiveData() { return allIncomesLiveData; }
    public LiveData<Double> getTodaySpendingLiveData() { return todaySpendingLiveData; }
    public LiveData<Double> getMonthlySpendingLiveData() { return monthlySpendingLiveData; }
    public LiveData<Double> getMonthlyIncomeLiveData() { return monthlyIncomeLiveData; }
    public LiveData<Double> getNetBalanceLiveData() { return netBalanceLiveData; }
    public LiveData<List<CategorySummary>> getMonthlyCategoriesLiveData() { return monthlyCategoriesLiveData; }
    public LiveData<List<Expense>> getFilteredExpensesLiveData() { return filteredExpensesLiveData; }
    public LiveData<List<HistoryItem>> getFilteredHistoryItemsLiveData() { return filteredHistoryItemsLiveData; }
    public LiveData<List<CategoryBudget>> getCategoryBudgetsLiveData() { return categoryBudgetsLiveData; }

    public String getActiveUserId() {
        String firebaseUid = FirebaseSyncManager.getInstance(context).getCurrentUserId();
        if (firebaseUid != null && !firebaseUid.isEmpty()) {
            return firebaseUid;
        }
        return new PreferenceManager(context).getActiveUserId();
    }

    public void onUserSessionChanged() {
        refreshDashboardData();
        loadAllExpenses();
        loadAllIncomes();
        getCategoryBudgets(null);
    }

    public void clearLocalSessionOnLogout(Runnable onComplete) {
        executor.execute(() -> {
            syncQueueDao.clearAll();
            budgetDao.deleteAllBudgets();
            new PreferenceManager(context).clearUserSession();
            mainHandler.post(() -> {
                todaySpendingLiveData.setValue(0.0);
                monthlySpendingLiveData.setValue(0.0);
                monthlyIncomeLiveData.setValue(0.0);
                netBalanceLiveData.setValue(0.0);
                recentExpensesLiveData.setValue(new ArrayList<>());
                allExpensesLiveData.setValue(new ArrayList<>());
                allIncomesLiveData.setValue(new ArrayList<>());
                filteredExpensesLiveData.setValue(new ArrayList<>());
                filteredHistoryItemsLiveData.setValue(new ArrayList<>());
                monthlyCategoriesLiveData.setValue(new ArrayList<>());
                categoryBudgetsLiveData.setValue(new ArrayList<>());
                QuickExpenseWidgetProvider.updateAllWidgets(context);
                if (onComplete != null) onComplete.run();
            });
        });
    }

    // ==================== EXPENSES ====================

    public void insertExpense(Expense expense, RepositoryCallback<Long> callback) {
        executor.execute(() -> {
            String uid = getActiveUserId();
            expense.setUserId(uid);
            expense.setUpdatedAt(System.currentTimeMillis());
            expense.setSyncStatus(1);
            long id = expenseDao.insertExpense(expense);
            expense.setId(id);
            new PreferenceManager(context).incrementTransactionSavedCount();

            // Queue for cloud sync
            syncQueueDao.enqueue(new SyncQueueItem(SyncQueueItem.TYPE_EXPENSE, expense.getSyncId(), SyncQueueItem.OP_INSERT, uid));

            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(id);
                refreshDashboardData();
                loadAllExpenses();
                QuickExpenseWidgetProvider.updateAllWidgets(context);
                checkBudgetAlerts();
                FirebaseSyncManager.getInstance(context).syncPendingOperations(null);
            });
        });
    }

    public void updateExpense(Expense expense, RepositoryCallback<Integer> callback) {
        executor.execute(() -> {
            String uid = getActiveUserId();
            expense.setUserId(uid);
            expense.setUpdatedAt(System.currentTimeMillis());
            expense.setSyncStatus(1);
            int rows = expenseDao.updateExpense(expense);

            syncQueueDao.enqueue(new SyncQueueItem(SyncQueueItem.TYPE_EXPENSE, expense.getSyncId(), SyncQueueItem.OP_UPDATE, uid));

            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(rows);
                refreshDashboardData();
                loadAllExpenses();
                QuickExpenseWidgetProvider.updateAllWidgets(context);
                checkBudgetAlerts();
                FirebaseSyncManager.getInstance(context).syncPendingOperations(null);
            });
        });
    }

    public void deleteExpense(long id, RepositoryCallback<Integer> callback) {
        executor.execute(() -> {
            String uid = getActiveUserId();
            Expense expense = expenseDao.getExpenseById(id, uid);
            int rows = expenseDao.deleteExpense(id, uid);
            if (expense != null) {
                syncQueueDao.enqueue(new SyncQueueItem(SyncQueueItem.TYPE_EXPENSE, expense.getSyncId(), SyncQueueItem.OP_DELETE, uid));
            }

            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(rows);
                refreshDashboardData();
                loadAllExpenses();
                QuickExpenseWidgetProvider.updateAllWidgets(context);
                FirebaseSyncManager.getInstance(context).syncPendingOperations(null);
            });
        });
    }

    public void getExpenseById(long id, RepositoryCallback<Expense> callback) {
        executor.execute(() -> {
            String uid = getActiveUserId();
            Expense expense = expenseDao.getExpenseById(id, uid);
            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(expense);
            });
        });
    }

    public void loadAllExpenses() {
        executor.execute(() -> {
            String uid = getActiveUserId();
            List<Expense> expenses = uid.isEmpty() ? new ArrayList<>() : expenseDao.getAllExpenses(uid);
            mainHandler.post(() -> allExpensesLiveData.setValue(expenses));
        });
    }

    // ==================== INCOMES ====================

    public void insertIncome(Income income, RepositoryCallback<Long> callback) {
        executor.execute(() -> {
            String uid = getActiveUserId();
            income.setUserId(uid);
            income.setUpdatedAt(System.currentTimeMillis());
            income.setSyncStatus(1);
            long id = incomeDao.insertIncome(income);
            income.setId(id);
            new PreferenceManager(context).incrementTransactionSavedCount();

            syncQueueDao.enqueue(new SyncQueueItem(SyncQueueItem.TYPE_INCOME, income.getSyncId(), SyncQueueItem.OP_INSERT, uid));

            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(id);
                refreshDashboardData();
                loadAllIncomes();
                FirebaseSyncManager.getInstance(context).syncPendingOperations(null);
            });
        });
    }

    public void updateIncome(Income income, RepositoryCallback<Integer> callback) {
        executor.execute(() -> {
            String uid = getActiveUserId();
            income.setUserId(uid);
            income.setUpdatedAt(System.currentTimeMillis());
            income.setSyncStatus(1);
            int rows = incomeDao.updateIncome(income);

            syncQueueDao.enqueue(new SyncQueueItem(SyncQueueItem.TYPE_INCOME, income.getSyncId(), SyncQueueItem.OP_UPDATE, uid));

            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(rows);
                refreshDashboardData();
                loadAllIncomes();
                FirebaseSyncManager.getInstance(context).syncPendingOperations(null);
            });
        });
    }

    public void deleteIncome(long id, RepositoryCallback<Integer> callback) {
        executor.execute(() -> {
            String uid = getActiveUserId();
            Income income = incomeDao.getIncomeById(id, uid);
            int rows = incomeDao.deleteIncome(id, uid);
            if (income != null) {
                syncQueueDao.enqueue(new SyncQueueItem(SyncQueueItem.TYPE_INCOME, income.getSyncId(), SyncQueueItem.OP_DELETE, uid));
            }

            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(rows);
                refreshDashboardData();
                loadAllIncomes();
                FirebaseSyncManager.getInstance(context).syncPendingOperations(null);
            });
        });
    }

    public void loadAllIncomes() {
        executor.execute(() -> {
            String uid = getActiveUserId();
            List<Income> incomes = uid.isEmpty() ? new ArrayList<>() : incomeDao.getAllIncomes(uid);
            mainHandler.post(() -> allIncomesLiveData.setValue(incomes));
        });
    }

    public void getIncomeById(long id, RepositoryCallback<Income> callback) {
        executor.execute(() -> {
            String uid = getActiveUserId();
            Income income = incomeDao.getIncomeById(id, uid);
            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(income);
            });
        });
    }

    // ==================== DASHBOARD & REFRESH ====================

    public void refreshDashboardData() {
        executor.execute(() -> {
            String uid = getActiveUserId();
            if (uid.isEmpty()) {
                mainHandler.post(() -> {
                    todaySpendingLiveData.setValue(0.0);
                    monthlySpendingLiveData.setValue(0.0);
                    monthlyIncomeLiveData.setValue(0.0);
                    netBalanceLiveData.setValue(0.0);
                    recentExpensesLiveData.setValue(new ArrayList<>());
                    monthlyCategoriesLiveData.setValue(new ArrayList<>());
                });
                return;
            }

            long now = System.currentTimeMillis();
            long todayStart = DateUtils.getStartOfDay(now);
            long todayEnd = DateUtils.getEndOfDay(now);

            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(now);
            cal.set(Calendar.DAY_OF_MONTH, 1);
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            long monthStart = cal.getTimeInMillis();

            cal.add(Calendar.MONTH, 1);
            cal.add(Calendar.MILLISECOND, -1);
            long monthEnd = cal.getTimeInMillis();

            double todaySpent = expenseDao.getTotalSpentBetween(uid, todayStart, todayEnd);
            double monthlySpent = expenseDao.getTotalSpentBetween(uid, monthStart, monthEnd);
            double recordedMonthlyIncome = incomeDao.getTotalIncomeBetween(uid, monthStart, monthEnd);
            double profileMonthlyIncome = new PreferenceManager(context).getMonthlyIncome();
            double monthlyIncome = profileMonthlyIncome + recordedMonthlyIncome;
            double netBalance = monthlyIncome - monthlySpent;

            List<Expense> recent = expenseDao.getRecentExpenses(uid, 5);
            List<Expense> monthExpenses = expenseDao.getExpensesBetween(uid, monthStart, monthEnd);
            List<CategorySummary> summaries = computeCategorySummaries(monthExpenses, monthlySpent);

            mainHandler.post(() -> {
                todaySpendingLiveData.setValue(todaySpent);
                monthlySpendingLiveData.setValue(monthlySpent);
                monthlyIncomeLiveData.setValue(monthlyIncome);
                netBalanceLiveData.setValue(netBalance);
                recentExpensesLiveData.setValue(recent);
                monthlyCategoriesLiveData.setValue(summaries);
            });
        });
    }

    public void filterExpenses(String query, String category, long startDate, long endDate) {
        executor.execute(() -> {
            String uid = getActiveUserId();
            if (uid.isEmpty()) {
                mainHandler.post(() -> filteredExpensesLiveData.setValue(new ArrayList<>()));
                return;
            }
            String q = (query == null) ? "" : query.trim();
            String cat = (category == null || category.isEmpty()) ? "All" : category;
            List<Expense> filtered = expenseDao.searchAndFilterExpenses(uid, q, cat, startDate, endDate);
            mainHandler.post(() -> filteredExpensesLiveData.setValue(filtered));
        });
    }

    public void filterHistory(String typeFilter, String query, String category, long startDate, long endDate) {
        executor.execute(() -> {
            String uid = getActiveUserId();
            if (uid.isEmpty()) {
                mainHandler.post(() -> filteredHistoryItemsLiveData.setValue(new ArrayList<>()));
                return;
            }
            String q = (query == null) ? "" : query.trim();
            String cat = (category == null || category.isEmpty()) ? "All" : category;
            String mode = (typeFilter == null) ? "ALL" : typeFilter;

            List<HistoryItem> merged = new ArrayList<>();
            if (!"INCOME".equalsIgnoreCase(mode)) {
                List<Expense> expenses = expenseDao.searchAndFilterExpenses(uid, q, cat, startDate, endDate);
                for (Expense expense : expenses) {
                    merged.add(HistoryItem.fromExpense(expense));
                }
            }
            if (!"EXPENSE".equalsIgnoreCase(mode)) {
                List<Income> incomes = incomeDao.searchAndFilterIncomes(uid, q, cat, startDate, endDate);
                for (Income income : incomes) {
                    merged.add(HistoryItem.fromIncome(income));
                }
            }

            Collections.sort(merged, (a, b) -> {
                int dateCmp = Long.compare(b.getDate(), a.getDate());
                return dateCmp != 0 ? dateCmp : Long.compare(b.getId(), a.getId());
            });

            mainHandler.post(() -> filteredHistoryItemsLiveData.setValue(merged));
        });
    }

    // ==================== ANALYTICS ====================

    public void getAnalyticsData(long startDate, long endDate, RepositoryCallback<AnalyticsResult> callback) {
        executor.execute(() -> {
            String uid = getActiveUserId();
            AnalyticsResult result = new AnalyticsResult();
            if (uid.isEmpty()) {
                mainHandler.post(() -> {
                    if (callback != null) callback.onComplete(result);
                });
                return;
            }

            boolean monthlyBuckets = AnalyticsRange.usesMonthlyBuckets(startDate, endDate);
            List<AnalyticsBucket> categories = expenseDao.getCategoryTotalsBetween(uid, startDate, endDate);
            List<AnalyticsBucket> payments = expenseDao.getPaymentTotalsBetween(uid, startDate, endDate);
            List<AnalyticsBucket> dates = monthlyBuckets
                    ? expenseDao.getMonthlyTotalsBetween(uid, startDate, endDate)
                    : expenseDao.getDailyTotalsBetween(uid, startDate, endDate);

            double totalExp = expenseDao.getTotalSpentBetween(uid, startDate, endDate);
            double totalInc = incomeDao.getTotalIncomeBetween(uid, startDate, endDate);
            result.totalSpent = totalExp;
            result.totalExpenses = totalExp;
            result.totalIncome = totalInc;
            result.netBalance = totalInc - totalExp;
            result.expenseCount = expenseDao.getExpenseCountBetween(uid, startDate, endDate);
            result.incomeCount = incomeDao.getIncomeCountBetween(uid, startDate, endDate);
            result.dailyAverage = totalExp / Math.max(1.0, (endDate - startDate) / (1000.0 * 60 * 60 * 24));

            List<CategorySummary> summaries = new ArrayList<>();
            for (AnalyticsBucket bucket : categories) {
                String category = bucket.label == null ? "Other" : bucket.label;
                summaries.add(new CategorySummary(category, bucket.total, bucket.count,
                        totalExp > 0 ? (float) (bucket.total * 100.0 / totalExp) : 0f));
                if (bucket.total > result.highestCategoryAmount) {
                    result.highestCategory = category;
                    result.highestCategoryAmount = bucket.total;
                }
            }
            if (result.highestCategory == null) result.highestCategory = "None";
            result.summaries = summaries;
            result.categorySummaries = summaries;

            for (AnalyticsBucket bucket : payments) {
                result.paymentMethodSpending.put(bucket.label == null ? "Other" : bucket.label, bucket.total);
            }
            List<AnalyticsBucket> incomePayments = incomeDao.getPaymentTotalsBetween(uid, startDate, endDate);
            for (AnalyticsBucket bucket : incomePayments) {
                result.paymentMethodIncome.put(bucket.label == null ? "Other" : bucket.label, bucket.total);
            }
            SimpleDateFormat sourceFormat = new SimpleDateFormat(monthlyBuckets ? "yyyy-MM" : "yyyy-MM-dd", Locale.US);
            SimpleDateFormat displayFormat = new SimpleDateFormat(monthlyBuckets ? "MMM yy" : "MMM d", Locale.getDefault());
            for (AnalyticsBucket bucket : dates) {
                try {
                    Date bucketDate = sourceFormat.parse(bucket.label);
                    result.dailySpending.put(displayFormat.format(bucketDate), bucket.total);
                } catch (Exception ignored) {
                    result.dailySpending.put(bucket.label, bucket.total);
                }
            }

            // Period Comparison & Category Smart Insights
            if (startDate > 0 && endDate < Long.MAX_VALUE) {
                long periodLength = Math.max(1L, endDate - startDate);
                long prevStart = Math.max(0L, startDate - periodLength);
                long prevEnd = Math.max(0L, startDate - 1);
                double prevSpent = expenseDao.getTotalSpentBetween(uid, prevStart, prevEnd);
                result.previousPeriodIncome = incomeDao.getTotalIncomeBetween(uid, prevStart, prevEnd);
                List<AnalyticsBucket> prevCats = expenseDao.getCategoryTotalsBetween(uid, prevStart, prevEnd);
                for (AnalyticsBucket bucket : prevCats) {
                    result.previousCategoryTotals.put(bucket.label == null ? "Other" : bucket.label, bucket.total);
                }
                result.monthlyComparison = new MonthlyComparison(totalExp, prevSpent);
            } else {
                result.monthlyComparison = new MonthlyComparison(totalExp, 0.0);
            }
            result.comparison = result.monthlyComparison;

            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(result);
            });
        });
    }

    // ==================== BUDGETS ====================

    public void getCategoryBudgets(RepositoryCallback<List<CategoryBudget>> callback) {
        executor.execute(() -> {
            String uid = getActiveUserId();
            long now = System.currentTimeMillis();
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(now);
            cal.set(Calendar.DAY_OF_MONTH, 1);
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            long monthStart = cal.getTimeInMillis();

            cal.add(Calendar.MONTH, 1);
            cal.add(Calendar.MILLISECOND, -1);
            long monthEnd = cal.getTimeInMillis();

            List<CategoryBudget> budgets = budgetDao.getAllCategoryBudgets();
            List<Expense> monthExpenses = uid.isEmpty() ? new ArrayList<>() : expenseDao.getExpensesBetween(uid, monthStart, monthEnd);

            Map<String, Double> spentMap = new HashMap<>();
            for (Expense e : monthExpenses) {
                String c = e.getCategory();
                spentMap.put(c, spentMap.getOrDefault(c, 0.0) + e.getAmount());
            }

            for (CategoryBudget b : budgets) {
                b.setSpentAmount(spentMap.getOrDefault(b.getCategory(), 0.0));
            }

            mainHandler.post(() -> {
                categoryBudgetsLiveData.setValue(budgets);
                if (callback != null) callback.onComplete(budgets);
            });
        });
    }

    public void setCategoryBudget(String category, double amount, RepositoryCallback<Void> callback) {
        executor.execute(() -> {
            String uid = getActiveUserId();
            budgetDao.setCategoryBudget(new CategoryBudget(0, category, amount));
            syncQueueDao.enqueue(new SyncQueueItem(SyncQueueItem.TYPE_BUDGET, category, SyncQueueItem.OP_UPDATE, uid));
            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(null);
                getCategoryBudgets(null);
                checkBudgetAlerts();
                FirebaseSyncManager.getInstance(context).syncPendingOperations(null);
            });
        });
    }

    public void deleteCategoryBudget(String category, RepositoryCallback<Void> callback) {
        executor.execute(() -> {
            budgetDao.deleteCategoryBudget(category);
            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(null);
                getCategoryBudgets(null);
            });
        });
    }

    // ==================== CATEGORIES & PAYMENT METHODS ====================

    public void getCategories(String type, RepositoryCallback<List<Category>> callback) {
        executor.execute(() -> {
            List<Category> list = (type == null) ? categoryDao.getAllCategories() : categoryDao.getCategoriesByType(type);
            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(list);
            });
        });
    }

    public void insertCategory(Category category, RepositoryCallback<Long> callback) {
        executor.execute(() -> {
            long id = categoryDao.insertCategory(category);
            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(id);
            });
        });
    }

    public void deleteCategory(long id, RepositoryCallback<Integer> callback) {
        executor.execute(() -> {
            int rows = categoryDao.deleteCategory(id);
            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(rows);
            });
        });
    }

    // ==================== UDHAR / DEBT TRACKER ====================

    public void getDebtRecords(RepositoryCallback<List<DebtRecord>> callback) {
        executor.execute(() -> {
            String uid = getActiveUserId();
            List<DebtRecord> list = uid.isEmpty() ? new ArrayList<>() : debtDao.getAllDebts(uid);
            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(list);
            });
        });
    }

    public void insertDebt(DebtRecord record, RepositoryCallback<Long> callback) {
        executor.execute(() -> {
            record.setUserId(getActiveUserId());
            long id = debtDao.insertDebt(record);
            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(id);
            });
        });
    }

    public void updateDebt(DebtRecord record, RepositoryCallback<Integer> callback) {
        executor.execute(() -> {
            record.setUserId(getActiveUserId());
            int rows = debtDao.updateDebt(record);
            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(rows);
            });
        });
    }

    public void deleteDebt(long id, RepositoryCallback<Integer> callback) {
        executor.execute(() -> {
            int rows = debtDao.deleteDebt(id, getActiveUserId());
            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(rows);
            });
        });
    }

    // ==================== SAVINGS GOALS ====================

    public void getSavingsGoals(RepositoryCallback<List<SavingsGoal>> callback) {
        executor.execute(() -> {
            String uid = getActiveUserId();
            List<SavingsGoal> list = uid.isEmpty() ? new ArrayList<>() : savingsGoalDao.getAllGoals(uid);
            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(list);
            });
        });
    }

    public void insertSavingsGoal(SavingsGoal goal, RepositoryCallback<Long> callback) {
        executor.execute(() -> {
            goal.setUserId(getActiveUserId());
            long id = savingsGoalDao.insertGoal(goal);
            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(id);
            });
        });
    }

    public void updateSavingsGoal(SavingsGoal goal, RepositoryCallback<Integer> callback) {
        executor.execute(() -> {
            goal.setUserId(getActiveUserId());
            int rows = savingsGoalDao.updateGoal(goal);
            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(rows);
            });
        });
    }

    public void deleteSavingsGoal(long id, RepositoryCallback<Integer> callback) {
        executor.execute(() -> {
            int rows = savingsGoalDao.deleteGoal(id, getActiveUserId());
            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(rows);
            });
        });
    }

    public void getPaymentMethods(RepositoryCallback<List<PaymentMethod>> callback) {
        executor.execute(() -> {
            List<PaymentMethod> list = paymentMethodDao.getEnabledPaymentMethods();
            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(list);
            });
        });
    }

    // ==================== RECURRING TRANSACTIONS ====================

    public void getRecurringTransactions(RepositoryCallback<List<RecurringTransaction>> callback) {
        executor.execute(() -> {
            List<RecurringTransaction> list = recurringDao.getAllRecurringTransactions();
            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(list);
            });
        });
    }

    public void insertRecurringTransaction(RecurringTransaction tx, RepositoryCallback<Long> callback) {
        executor.execute(() -> {
            long id = recurringDao.insertRecurringTransaction(tx);
            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(id);
            });
        });
    }

    public void deleteRecurringTransaction(long id, RepositoryCallback<Void> callback) {
        executor.execute(() -> {
            recurringDao.deleteRecurringTransaction(id);
            mainHandler.post(() -> {
                if (callback != null) callback.onComplete(null);
            });
        });
    }

    public void processDueRecurringTransactions() {
        executor.execute(() -> {
            String uid = getActiveUserId();
            if (uid.isEmpty()) return;
            long now = System.currentTimeMillis();
            List<RecurringTransaction> dueList = recurringDao.getDueRecurringTransactions(now);
            for (RecurringTransaction tx : dueList) {
                if (tx.isAutoRecord()) {
                    if ("INCOME".equalsIgnoreCase(tx.getType())) {
                        Income inc = new Income(tx.getName(), tx.getAmount(), tx.getCategory(), tx.getPaymentMethod(), tx.getNextOccurrence(), tx.getNotes());
                        inc.setUserId(uid);
                        incomeDao.insertIncome(inc);
                        syncQueueDao.enqueue(new SyncQueueItem(SyncQueueItem.TYPE_INCOME, inc.getSyncId(), SyncQueueItem.OP_INSERT, uid));
                    } else {
                        Expense exp = new Expense(tx.getName(), tx.getAmount(), tx.getCategory(), tx.getPaymentMethod(), tx.getNextOccurrence(), tx.getNotes());
                        exp.setUserId(uid);
                        expenseDao.insertExpense(exp);
                        syncQueueDao.enqueue(new SyncQueueItem(SyncQueueItem.TYPE_EXPENSE, exp.getSyncId(), SyncQueueItem.OP_INSERT, uid));
                    }
                }

                // Advance occurrence
                tx.setLastProcessedDate(now);
                long next = computeNextOccurrence(tx.getNextOccurrence(), tx.getFrequency());
                if (tx.getEndDate() != null && next > tx.getEndDate()) {
                    tx.setEnabled(false);
                } else {
                    tx.setNextOccurrence(next);
                }
                recurringDao.updateRecurringTransaction(tx);
            }

            if (!dueList.isEmpty()) {
                mainHandler.post(() -> {
                    refreshDashboardData();
                    loadAllExpenses();
                    loadAllIncomes();
                    FirebaseSyncManager.getInstance(context).syncPendingOperations(null);
                });
            }

            // Upcoming bill / EMI due reminders (within next 48 hours, once per calendar day)
            PreferenceManager prefs = new PreferenceManager(context);
            String todayKey = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(now));
            if (!todayKey.equals(prefs.getLastBillReminderDay())) {
                long horizon = now + (48L * 60 * 60 * 1000);
                List<RecurringTransaction> allRecurring = recurringDao.getAllRecurringTransactions();
                boolean reminded = false;
                for (RecurringTransaction tx : allRecurring) {
                    if (tx.isEnabled()
                            && !"INCOME".equalsIgnoreCase(tx.getType())
                            && tx.getNextOccurrence() >= now
                            && tx.getNextOccurrence() <= horizon) {
                        int daysUntil = (int) Math.max(0, Math.ceil((tx.getNextOccurrence() - now) / (24.0 * 60 * 60 * 1000)));
                        NotificationUtils.notifyUpcomingBillReminder(context, tx.getId(), tx.getName(), tx.getAmount(), daysUntil);
                        reminded = true;
                    }
                }
                if (reminded) {
                    prefs.setLastBillReminderDay(todayKey);
                }
            }
        });
    }

    public static long computeNextOccurrence(long current, String frequency) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(current);
        if (RecurringTransaction.FREQ_DAILY.equalsIgnoreCase(frequency)) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        } else if (RecurringTransaction.FREQ_WEEKLY.equalsIgnoreCase(frequency)) {
            cal.add(Calendar.WEEK_OF_YEAR, 1);
        } else if (RecurringTransaction.FREQ_YEARLY.equalsIgnoreCase(frequency)) {
            cal.add(Calendar.YEAR, 1);
        } else { // MONTHLY default
            cal.add(Calendar.MONTH, 1);
        }
        return cal.getTimeInMillis();
    }

    // ==================== HELPERS ====================

    private List<CategorySummary> computeCategorySummaries(List<Expense> expenses, double totalSpent) {
        Map<String, Double> map = new HashMap<>();
        Map<String, Integer> countMap = new HashMap<>();
        for (Expense e : expenses) {
            String cat = e.getCategory() != null ? e.getCategory() : "Other";
            map.put(cat, map.getOrDefault(cat, 0.0) + e.getAmount());
            countMap.put(cat, countMap.getOrDefault(cat, 0) + 1);
        }

        List<CategorySummary> list = new ArrayList<>();
        for (Map.Entry<String, Double> entry : map.entrySet()) {
            float pct = totalSpent > 0 ? (float) ((entry.getValue() / totalSpent) * 100) : 0f;
            list.add(new CategorySummary(entry.getKey(), entry.getValue(), countMap.getOrDefault(entry.getKey(), 0), pct));
        }
        Collections.sort(list, (a, b) -> Double.compare(b.getTotalAmount(), a.getTotalAmount()));
        return list;
    }

    private void checkBudgetAlerts() {
        PreferenceManager prefManager = new PreferenceManager(context);
        double monthlyBudget = prefManager.getMonthlyBudget();
        if (monthlyBudget <= 0) return;

        executor.execute(() -> {
            long now = System.currentTimeMillis();
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(now);
            cal.set(Calendar.DAY_OF_MONTH, 1);
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            long monthStart = cal.getTimeInMillis();

            cal.add(Calendar.MONTH, 1);
            cal.add(Calendar.MILLISECOND, -1);
            long monthEnd = cal.getTimeInMillis();

            String uid = getActiveUserId();
            if (uid.isEmpty()) return;
            double currentSpent = expenseDao.getTotalSpentBetween(uid, monthStart, monthEnd);
            NotificationUtils.checkAndNotifyBudget(context, currentSpent, monthlyBudget);
        });
    }
}
