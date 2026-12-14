package com.smartexpense.activities;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.smartexpense.R;
import com.smartexpense.models.Category;
import com.smartexpense.models.Expense;
import com.smartexpense.utils.AuthGuard;
import com.smartexpense.utils.DateUtils;
import com.smartexpense.utils.NotificationUtils;
import com.smartexpense.utils.PreferenceManager;
import com.smartexpense.utils.ReceiptStorageHelper;
import com.smartexpense.viewmodels.ExpenseViewModel;
import com.smartexpense.viewmodels.ExpenseViewModelFactory;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.Executors;

public class AddEditExpenseActivity extends AppCompatActivity {

    public static final String EXTRA_EXPENSE_ID = "extra_expense_id";

    private ExpenseViewModel viewModel;
    private PreferenceManager prefManager;

    private MaterialToolbar toolbar;
    private TextView tvCurrencySymbolPrefix;
    private EditText etAmount;
    private TextInputLayout tilExpenseName;
    private TextInputEditText etExpenseName;
    private MaterialCardView cardSelectDate;
    private TextView tvSelectedDate;
    private ChipGroup chipGroupCategory;
    private ChipGroup chipGroupPayment;
    private TextInputLayout tilExpenseNotes;
    private TextInputEditText etExpenseNotes;
    private MaterialButton btnSave;
    private MaterialButton btnCancel;
    private MaterialButton btnDelete;
    private TextView tvReceiptStatus;
    private MaterialButton btnAttachReceipt;
    private MaterialButton btnViewReceipt;
    private MaterialButton btnRemoveReceipt;

    private long selectedDateMillis;
    private long editingExpenseId = -1;
    private Expense currentExpense = null;
    private String selectedCategory = "Food";
    private String selectedPaymentMethod = "UPI";
    private String receiptPath = null;

    private final ActivityResultLauncher<String> pickReceiptLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            this::handlePickedReceipt
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AuthGuard.requireAuthenticatedUser(this)) return;
        setContentView(R.layout.activity_add_edit_expense);

        prefManager = new PreferenceManager(this);
        viewModel = new ViewModelProvider(this, new ExpenseViewModelFactory(getApplication())).get(ExpenseViewModel.class);

        selectedDateMillis = System.currentTimeMillis();

        initViews();
        setupToolbar();
        setupDatePicker();
        loadDynamicCategories();
        applyPrefillIfAny();
        checkEditMode();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar_add_expense);
        tvCurrencySymbolPrefix = findViewById(R.id.tv_currency_symbol_prefix);
        etAmount = findViewById(R.id.et_expense_amount);
        tilExpenseName = findViewById(R.id.til_expense_name);
        etExpenseName = findViewById(R.id.et_expense_name);
        cardSelectDate = findViewById(R.id.card_select_date);
        tvSelectedDate = findViewById(R.id.tv_selected_date);
        chipGroupCategory = findViewById(R.id.chip_group_expense_category);
        chipGroupPayment = findViewById(R.id.chip_group_expense_payment);
        tilExpenseNotes = findViewById(R.id.til_expense_notes);
        etExpenseNotes = findViewById(R.id.et_expense_notes);
        btnSave = findViewById(R.id.btn_save_expense);
        btnCancel = findViewById(R.id.btn_cancel_expense);
        btnDelete = findViewById(R.id.btn_delete_expense);
        tvReceiptStatus = findViewById(R.id.tv_expense_receipt_status);
        btnAttachReceipt = findViewById(R.id.btn_attach_expense_receipt);
        btnViewReceipt = findViewById(R.id.btn_view_expense_receipt);
        btnRemoveReceipt = findViewById(R.id.btn_remove_expense_receipt);

        tvCurrencySymbolPrefix.setText(prefManager.getCurrencySymbol());
        tvSelectedDate.setText(DateUtils.formatDate(selectedDateMillis));

        btnCancel.setOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> validateAndSave());
        btnAttachReceipt.setOnClickListener(v -> pickReceiptLauncher.launch("image/*"));
        btnViewReceipt.setOnClickListener(v -> ReceiptStorageHelper.openReceipt(this, receiptPath));
        btnRemoveReceipt.setOnClickListener(v -> {
            ReceiptStorageHelper.deleteReceiptFile(receiptPath);
            receiptPath = null;
            updateReceiptUi();
        });
        updateReceiptUi();
    }

    private void applyPrefillIfAny() {
        Intent intent = getIntent();
        if (intent == null || intent.hasExtra(EXTRA_EXPENSE_ID)) return;
        String preName = intent.getStringExtra("extra_prefill_name");
        double preAmount = intent.getDoubleExtra("extra_prefill_amount", 0.0);
        String prePayment = intent.getStringExtra("extra_prefill_payment");
        if (preName != null && !preName.trim().isEmpty()) {
            etExpenseName.setText(preName.trim());
        }
        if (preAmount > 0) {
            etAmount.setText(String.valueOf(preAmount));
        }
        if (prePayment != null && !prePayment.trim().isEmpty()) {
            selectedPaymentMethod = prePayment.trim();
            selectPaymentChip(selectedPaymentMethod);
        }
    }

    private void loadDynamicCategories() {
        viewModel.getCategories(Category.TYPE_EXPENSE, categories -> {
            if (categories == null || categories.isEmpty()) {
                selectCategoryChip(selectedCategory);
                return;
            }
            chipGroupCategory.removeAllViews();
            for (Category cat : categories) {
                Chip chip = new Chip(this);
                chip.setId(View.generateViewId());
                chip.setText(cat.getName());
                chip.setCheckable(true);
                chip.setChipIconResource(resolveExpenseIconRes(cat.getName()));
                chipGroupCategory.addView(chip);
            }
            selectCategoryChip(selectedCategory);
        });
    }

    private int resolveExpenseIconRes(String category) {
        if (category == null) return R.drawable.ic_category;
        switch (category.trim().toLowerCase(java.util.Locale.ROOT)) {
            case "food":
                return R.drawable.ic_food;
            case "transport":
                return R.drawable.ic_transport;
            case "shopping":
                return R.drawable.ic_shopping;
            case "bills":
                return R.drawable.ic_bills;
            case "health":
                return R.drawable.ic_health;
            case "education":
                return R.drawable.ic_education;
            case "entertainment":
                return R.drawable.ic_entertainment;
            case "other":
                return R.drawable.ic_other;
            default:
                return R.drawable.ic_category;
        }
    }

    private void handlePickedReceipt(Uri uri) {
        if (uri == null) return;
        btnAttachReceipt.setEnabled(false);
        Executors.newSingleThreadExecutor().execute(() -> {
            String saved = ReceiptStorageHelper.saveReceiptFromUri(getApplicationContext(), uri);
            runOnUiThread(() -> {
                btnAttachReceipt.setEnabled(true);
                if (saved != null) {
                    if (receiptPath != null && !receiptPath.equals(saved)) {
                        ReceiptStorageHelper.deleteReceiptFile(receiptPath);
                    }
                    receiptPath = saved;
                    updateReceiptUi();
                    Toast.makeText(this, R.string.receipt_attached_toast, Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, R.string.receipt_attach_failed, Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void updateReceiptUi() {
        boolean hasReceipt = receiptPath != null && !receiptPath.trim().isEmpty();
        tvReceiptStatus.setText(hasReceipt ? R.string.receipt_attached_label : R.string.receipt_none_attached);
        btnViewReceipt.setVisibility(hasReceipt ? View.VISIBLE : View.GONE);
        btnRemoveReceipt.setVisibility(hasReceipt ? View.VISIBLE : View.GONE);
        btnAttachReceipt.setText(hasReceipt ? R.string.receipt_change : R.string.receipt_attach);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void setupDatePicker() {
        cardSelectDate.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            calendar.setTimeInMillis(selectedDateMillis);

            DatePickerDialog dialog = new DatePickerDialog(
                    this,
                    (view, year, month, dayOfMonth) -> {
                        Calendar chosen = Calendar.getInstance();
                        chosen.set(year, month, dayOfMonth);
                        selectedDateMillis = chosen.getTimeInMillis();
                        tvSelectedDate.setText(DateUtils.formatDate(selectedDateMillis));
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
            );
            dialog.show();
        });
    }

    private void checkEditMode() {
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra(EXTRA_EXPENSE_ID)) {
            editingExpenseId = intent.getLongExtra(EXTRA_EXPENSE_ID, -1);
            if (editingExpenseId != -1) {
                toolbar.setTitle(R.string.edit_expense_title);
                btnSave.setText(R.string.action_update);
                btnDelete.setVisibility(View.VISIBLE);
                btnDelete.setOnClickListener(v -> confirmDelete());

                viewModel.getExpenseById(editingExpenseId, expense -> {
                    if (expense != null) {
                        currentExpense = expense;
                        populateExpenseData(expense);
                    }
                });
            }
        }
    }

    private void populateExpenseData(Expense expense) {
        etExpenseName.setText(expense.getName());
        etAmount.setText(String.valueOf(expense.getAmount()));
        selectedDateMillis = expense.getDate();
        tvSelectedDate.setText(DateUtils.formatDate(selectedDateMillis));
        if (expense.getNotes() != null) {
            etExpenseNotes.setText(expense.getNotes());
        }
        receiptPath = expense.getReceiptUri();
        updateReceiptUi();
        selectedCategory = expense.getCategory() != null ? expense.getCategory() : "Food";
        selectedPaymentMethod = expense.getPaymentMethod() != null ? expense.getPaymentMethod() : "UPI";

        // Select Category Chip
        selectCategoryChip(selectedCategory);

        // Select Payment Chip
        selectPaymentChip(selectedPaymentMethod);
    }

    private void selectCategoryChip(String category) {
        if (category == null || category.trim().isEmpty()) return;
        for (int i = 0; i < chipGroupCategory.getChildCount(); i++) {
            View child = chipGroupCategory.getChildAt(i);
            if (child instanceof Chip) {
                Chip chip = (Chip) child;
                if (chip.getText().toString().equalsIgnoreCase(category.trim())) {
                    chip.setChecked(true);
                    return;
                }
            }
        }
        Chip extra = new Chip(this);
        extra.setId(View.generateViewId());
        extra.setText(category.trim());
        extra.setCheckable(true);
        extra.setChipIconResource(resolveExpenseIconRes(category));
        chipGroupCategory.addView(extra);
        extra.setChecked(true);
    }

    private void selectPaymentChip(String paymentMethod) {
        if (paymentMethod == null) return;
        for (int i = 0; i < chipGroupPayment.getChildCount(); i++) {
            View child = chipGroupPayment.getChildAt(i);
            if (child instanceof Chip) {
                Chip chip = (Chip) child;
                if (chip.getText().toString().equalsIgnoreCase(paymentMethod)) {
                    chip.setChecked(true);
                    break;
                }
            }
        }
    }

    private void validateAndSave() {
        String name = etExpenseName.getText() != null ? etExpenseName.getText().toString().trim() : "";
        String amountStr = etAmount.getText() != null ? etAmount.getText().toString().trim() : "";
        String notes = etExpenseNotes.getText() != null ? etExpenseNotes.getText().toString().trim() : "";

        // Validate Name
        if (name.isEmpty()) {
            tilExpenseName.setError(getString(R.string.error_name_empty));
            etExpenseName.requestFocus();
            return;
        } else {
            tilExpenseName.setError(null);
        }

        // Validate Amount
        double amount;
        try {
            amount = Double.parseDouble(amountStr);
            if (amount <= 0) {
                etAmount.setError(getString(R.string.error_amount_invalid));
                etAmount.requestFocus();
                return;
            }
        } catch (NumberFormatException e) {
            etAmount.setError(getString(R.string.error_amount_invalid));
            etAmount.requestFocus();
            return;
        }

        // Get Category
        int catChipId = chipGroupCategory.getCheckedChipId();
        if (catChipId == View.NO_ID) {
            Toast.makeText(this, R.string.error_category_empty, Toast.LENGTH_SHORT).show();
            return;
        }
        Chip catChip = findViewById(catChipId);
        String category = catChip != null ? catChip.getText().toString() : "Other";

        // Get Payment Method
        int payChipId = chipGroupPayment.getCheckedChipId();
        if (payChipId == View.NO_ID) {
            Toast.makeText(this, R.string.error_payment_method_empty, Toast.LENGTH_SHORT).show();
            return;
        }
        Chip payChip = findViewById(payChipId);
        String paymentMethod = payChip != null ? payChip.getText().toString() : "Cash";

        if (editingExpenseId != -1 && currentExpense != null) {
            currentExpense.setName(name);
            currentExpense.setAmount(amount);
            currentExpense.setCategory(category);
            currentExpense.setPaymentMethod(paymentMethod);
            currentExpense.setDate(selectedDateMillis);
            currentExpense.setNotes(notes);
            currentExpense.setReceiptUri(receiptPath);

            viewModel.updateExpense(currentExpense, rows -> {
                Toast.makeText(this, R.string.msg_expense_updated, Toast.LENGTH_SHORT).show();
                checkBudgetNotification();
                finish();
            });
        } else {
            Expense newExpense = new Expense(name, amount, category, paymentMethod, selectedDateMillis, notes);
            newExpense.setReceiptUri(receiptPath);
            viewModel.insertExpense(newExpense, id -> {
                Toast.makeText(this, R.string.msg_expense_saved, Toast.LENGTH_SHORT).show();
                checkBudgetNotification();
                finish();
            });
        }
    }

    private void checkBudgetNotification() {
        viewModel.getMonthlySpending().observe(this, totalSpent -> {
            if (totalSpent != null) {
                double budget = prefManager.getMonthlyBudget();
                NotificationUtils.checkAndNotifyBudget(this, totalSpent, budget);
            }
        });
    }

    private void confirmDelete() {
        if (currentExpense == null) return;

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_delete_title)
                .setMessage(getString(R.string.dialog_delete_message, currentExpense.getName()))
                .setPositiveButton(R.string.action_delete, (dialog, which) -> {
                    ReceiptStorageHelper.deleteReceiptFile(currentExpense.getReceiptUri());
                    viewModel.deleteExpense(editingExpenseId, rows -> {
                        Toast.makeText(this, R.string.msg_expense_deleted, Toast.LENGTH_SHORT).show();
                        finish();
                    });
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }
}
