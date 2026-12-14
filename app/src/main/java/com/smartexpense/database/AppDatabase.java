package com.smartexpense.database;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;
import com.smartexpense.models.Category;
import com.smartexpense.models.CategoryBudget;
import com.smartexpense.models.DebtRecord;
import com.smartexpense.models.Expense;
import com.smartexpense.models.Income;
import com.smartexpense.models.PaymentMethod;
import com.smartexpense.models.RecurringTransaction;
import com.smartexpense.models.SavingsGoal;
import com.smartexpense.models.SyncQueueItem;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

@Database(
        entities = {
                Expense.class,
                Income.class,
                CategoryBudget.class,
                Category.class,
                PaymentMethod.class,
                RecurringTransaction.class,
                SyncQueueItem.class,
                DebtRecord.class,
                SavingsGoal.class
        },
        version = 3,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    private static final String DATABASE_NAME = "smartexpense.db";
    private static volatile AppDatabase INSTANCE;

    public abstract ExpenseDao expenseDao();
    public abstract IncomeDao incomeDao();
    public abstract CategoryBudgetDao categoryBudgetDao();
    public abstract CategoryDao categoryDao();
    public abstract PaymentMethodDao paymentMethodDao();
    public abstract RecurringTransactionDao recurringTransactionDao();
    public abstract SyncQueueDao syncQueueDao();
    public abstract DebtDao debtDao();
    public abstract SavingsGoalDao savingsGoalDao();

    /**
     * Migration from Version 1 (SQLiteOpenHelper) to Version 2 (Room)
     * Preserves all existing user records in 'expenses' and 'category_budgets'.
     */
    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            // 1. Alter expenses table to add Room sync & metadata columns
            try {
                database.execSQL("ALTER TABLE expenses ADD COLUMN receipt_uri TEXT;");
            } catch (Exception ignored) {}
            try {
                database.execSQL("ALTER TABLE expenses ADD COLUMN sync_status INTEGER NOT NULL DEFAULT 1;");
            } catch (Exception ignored) {}
            try {
                database.execSQL("ALTER TABLE expenses ADD COLUMN sync_id TEXT;");
            } catch (Exception ignored) {}
            try {
                database.execSQL("ALTER TABLE expenses ADD COLUMN updated_at INTEGER NOT NULL DEFAULT 0;");
            } catch (Exception ignored) {}
            try {
                database.execSQL("ALTER TABLE expenses ADD COLUMN user_id TEXT;");
            } catch (Exception ignored) {}

            // Populate default sync_id and updated_at for existing expenses
            database.execSQL("UPDATE expenses SET sync_id = hex(randomblob(16)) WHERE sync_id IS NULL OR sync_id = '';");
            database.execSQL("UPDATE expenses SET updated_at = created_at WHERE updated_at = 0;");

            // 2. Create incomes table
            database.execSQL("CREATE TABLE IF NOT EXISTS incomes (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "income_name TEXT NOT NULL, " +
                    "amount REAL NOT NULL, " +
                    "category TEXT NOT NULL, " +
                    "payment_method TEXT NOT NULL, " +
                    "income_date INTEGER NOT NULL, " +
                    "notes TEXT, " +
                    "created_at INTEGER NOT NULL, " +
                    "receipt_uri TEXT, " +
                    "sync_status INTEGER NOT NULL DEFAULT 1, " +
                    "sync_id TEXT, " +
                    "updated_at INTEGER NOT NULL DEFAULT 0, " +
                    "user_id TEXT);");
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_incomes_date ON incomes(income_date);");
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_incomes_category ON incomes(category);");

            // 3. Create categories table
            database.execSQL("CREATE TABLE IF NOT EXISTS categories (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "name TEXT NOT NULL, " +
                    "type TEXT NOT NULL, " +
                    "color_hex TEXT NOT NULL, " +
                    "icon_name TEXT NOT NULL, " +
                    "is_default INTEGER NOT NULL DEFAULT 0);");
            database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS idx_categories_name_type ON categories(name, type);");

            // 4. Create payment_methods table
            database.execSQL("CREATE TABLE IF NOT EXISTS payment_methods (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "name TEXT NOT NULL, " +
                    "is_enabled INTEGER NOT NULL DEFAULT 1, " +
                    "is_default INTEGER NOT NULL DEFAULT 0);");
            database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS idx_payment_methods_name ON payment_methods(name);");

            // 5. Create recurring_transactions table
            database.execSQL("CREATE TABLE IF NOT EXISTS recurring_transactions (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "name TEXT NOT NULL, " +
                    "amount REAL NOT NULL, " +
                    "type TEXT NOT NULL, " +
                    "category TEXT NOT NULL, " +
                    "payment_method TEXT NOT NULL, " +
                    "frequency TEXT NOT NULL, " +
                    "start_date INTEGER NOT NULL, " +
                    "end_date INTEGER, " +
                    "next_occurrence INTEGER NOT NULL, " +
                    "last_processed_date INTEGER, " +
                    "is_enabled INTEGER NOT NULL DEFAULT 1, " +
                    "auto_record INTEGER NOT NULL DEFAULT 1, " +
                    "notes TEXT);");

            // 6. Create sync_queue table
            database.execSQL("CREATE TABLE IF NOT EXISTS sync_queue (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "entity_type TEXT NOT NULL, " +
                    "entity_id TEXT NOT NULL, " +
                    "operation TEXT NOT NULL, " +
                    "payload TEXT NOT NULL, " +
                    "timestamp INTEGER NOT NULL, " +
                    "retry_count INTEGER NOT NULL DEFAULT 0);");
        }
    };

    /**
     * Migration from Version 2 to Version 3:
     * Adds Udhar/Split Debt Tracker ('debt_records') and Savings Goals ('savings_goals') tables.
     */
    public static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS debt_records (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "person_name TEXT, " +
                    "amount REAL NOT NULL, " +
                    "type TEXT, " +
                    "note TEXT, " +
                    "due_date INTEGER NOT NULL DEFAULT 0, " +
                    "created_at INTEGER NOT NULL, " +
                    "settled INTEGER NOT NULL DEFAULT 0, " +
                    "settled_at INTEGER NOT NULL DEFAULT 0, " +
                    "user_id TEXT, " +
                    "sync_id TEXT);");
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_debt_user ON debt_records(user_id);");
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_debt_settled ON debt_records(settled);");

            database.execSQL("CREATE TABLE IF NOT EXISTS savings_goals (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "title TEXT, " +
                    "target_amount REAL NOT NULL, " +
                    "saved_amount REAL NOT NULL DEFAULT 0, " +
                    "target_date INTEGER NOT NULL DEFAULT 0, " +
                    "created_at INTEGER NOT NULL, " +
                    "user_id TEXT, " +
                    "sync_id TEXT);");
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_goals_user ON savings_goals(user_id);");
        }
    };

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            DATABASE_NAME
                    )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigrationOnDowngrade()
                    .addCallback(new Callback() {
                        @Override
                        public void onCreate(@NonNull SupportSQLiteDatabase db) {
                            super.onCreate(db);
                            Executors.newSingleThreadExecutor().execute(() -> {
                                seedDefaults(getInstance(context));
                            });
                        }

                        @Override
                        public void onOpen(@NonNull SupportSQLiteDatabase db) {
                            super.onOpen(db);
                            Executors.newSingleThreadExecutor().execute(() -> {
                                seedDefaultsIfEmpty(getInstance(context));
                            });
                        }
                    })
                    .build();
                }
            }
        }
        return INSTANCE;
    }

    private static void seedDefaults(AppDatabase db) {
        seedCategories(db);
        seedPaymentMethods(db);
    }

    private static void seedDefaultsIfEmpty(AppDatabase db) {
        if (db.categoryDao().getCategoryCount() == 0) {
            seedCategories(db);
        }
        if (db.paymentMethodDao().getPaymentMethodCount() == 0) {
            seedPaymentMethods(db);
        }
    }

    private static void seedCategories(AppDatabase db) {
        List<Category> list = new ArrayList<>();
        // Default Expense Categories
        list.add(new Category("Food", Category.TYPE_EXPENSE, "#EF4444", "ic_food", true));
        list.add(new Category("Groceries", Category.TYPE_EXPENSE, "#F97316", "ic_shopping", true));
        list.add(new Category("Transport", Category.TYPE_EXPENSE, "#3B82F6", "ic_transport", true));
        list.add(new Category("Bills", Category.TYPE_EXPENSE, "#EAB308", "ic_bills", true));
        list.add(new Category("Shopping", Category.TYPE_EXPENSE, "#EC4899", "ic_shopping", true));
        list.add(new Category("Health", Category.TYPE_EXPENSE, "#10B981", "ic_health", true));
        list.add(new Category("Education", Category.TYPE_EXPENSE, "#8B5CF6", "ic_education", true));
        list.add(new Category("Entertainment", Category.TYPE_EXPENSE, "#6366F1", "ic_entertainment", true));
        list.add(new Category("Travel", Category.TYPE_EXPENSE, "#06B6D4", "ic_transport", true));
        list.add(new Category("Personal", Category.TYPE_EXPENSE, "#A855F7", "ic_category", true));
        list.add(new Category("Rent", Category.TYPE_EXPENSE, "#64748B", "ic_bills", true));
        list.add(new Category("Household", Category.TYPE_EXPENSE, "#78716C", "ic_bills", true));
        list.add(new Category("Other", Category.TYPE_EXPENSE, "#94A3B8", "ic_other", true));

        // Default Income Categories
        list.add(new Category("Salary", Category.TYPE_INCOME, "#10B981", "ic_wallet", true));
        list.add(new Category("Freelance", Category.TYPE_INCOME, "#06B6D4", "ic_trending_up", true));
        list.add(new Category("Business", Category.TYPE_INCOME, "#3B82F6", "ic_trending_up", true));
        list.add(new Category("Interest", Category.TYPE_INCOME, "#8B5CF6", "ic_wallet", true));
        list.add(new Category("Gift", Category.TYPE_INCOME, "#EC4899", "ic_wallet", true));
        list.add(new Category("Refund", Category.TYPE_INCOME, "#F97316", "ic_trending_up", true));
        list.add(new Category("Other Income", Category.TYPE_INCOME, "#94A3B8", "ic_other", true));

        db.categoryDao().insertDefaultCategories(list);
    }

    private static void seedPaymentMethods(AppDatabase db) {
        List<PaymentMethod> list = new ArrayList<>();
        list.add(new PaymentMethod("Cash", true, true));
        list.add(new PaymentMethod("UPI", true, false));
        list.add(new PaymentMethod("Credit Card", true, false));
        list.add(new PaymentMethod("Debit Card", true, false));
        list.add(new PaymentMethod("Bank Transfer", true, false));
        list.add(new PaymentMethod("Other", true, false));

        db.paymentMethodDao().insertDefaultPaymentMethods(list);
    }
}
