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
import com.smartexpense.models.Income;
import com.smartexpense.models.PaymentMethod;
import com.smartexpense.utils.AuthGuard;
import com.smartexpense.utils.DateUtils;
import com.smartexpense.utils.PreferenceManager;
import com.smartexpense.utils.ReceiptStorageHelper;
import com.smartexpense.viewmodels.ExpenseViewModel;
import com.smartexpense.viewmodels.ExpenseViewModelFactory;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.Executors;

public class AddEditIncomeActivity extends AppCompatActivity {

    public static final String EXTRA_INCOME_ID = "extra_income_id";

    private ExpenseViewModel viewModel;
    private PreferenceManager prefManager;

    private MaterialToolbar toolbar;
    private TextView tvCurrencyPrefix;
    private EditText etAmount;
    private TextInputLayout tilName;
    private TextInputEditText etName;
    private MaterialCardView cardSelectDate;
    private TextView tvSelectedDate;
    private ChipGroup chipGroupCategory;
    private ChipGroup chipGroupPayment;
    private TextInputEditText etNotes;
    private MaterialButton btnSave;
    private MaterialButton btnCancel;
    private MaterialButton btnDelete;
    private TextView tvReceiptStatus;
    private MaterialButton btnAttachReceipt;
    private MaterialButton btnViewReceipt;
    private MaterialButton btnRemoveReceipt;

    private long selectedDateMillis;
    private long editingIncomeId = -1;
    private Income currentIncome = null;
    private String selectedCategory = "Salary";
    private String selectedPaymentMethod = "Bank Transfer";
    private String receiptPath = null;

    private final ActivityResultLauncher<String> pickReceiptLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            this::handlePickedReceipt
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AuthGuard.requireAuthenticatedUser(this)) return;
        setContentView(R.layout.activity_add_edit_income);

        prefManager = new PreferenceManager(this);
        viewModel = new ViewModelProvider(this, new ExpenseViewModelFactory(getApplication())).get(ExpenseViewModel.class);

        selectedDateMillis = System.currentTimeMillis();

        initViews();
        setupToolbar();
        setupDatePicker();
        loadCategoriesAndPayments();
        applyPrefillIfAny();
        checkEditMode();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar_add_income);
        tvCurrencyPrefix = findViewById(R.id.tv_income_currency_prefix);
        etAmount = findViewById(R.id.et_income_amount);
        tilName = findViewById(R.id.til_income_name);
        etName = findViewById(R.id.et_income_name);
        cardSelectDate = findViewById(R.id.card_select_income_date);
        tvSelectedDate = findViewById(R.id.tv_selected_income_date);
        chipGroupCategory = findViewById(R.id.chip_group_income_category);
        chipGroupPayment = findViewById(R.id.chip_group_income_payment);
        etNotes = findViewById(R.id.et_income_notes);
        btnSave = findViewById(R.id.btn_save_income);
        btnCancel = findViewById(R.id.btn_cancel_income);
        btnDelete = findViewById(R.id.btn_delete_income);
        tvReceiptStatus = findViewById(R.id.tv_income_receipt_status);
        btnAttachReceipt = findViewById(R.id.btn_attach_income_receipt);
        btnViewReceipt = findViewById(R.id.btn_view_income_receipt);
        btnRemoveReceipt = findViewById(R.id.btn_remove_income_receipt);

        tvCurrencyPrefix.setText(prefManager.getCurrencySymbol());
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
        if (intent == null || intent.hasExtra(EXTRA_INCOME_ID)) return;
        String preName = intent.getStringExtra("extra_prefill_name");
        double preAmount = intent.getDoubleExtra("extra_prefill_amount", 0.0);
        String prePayment = intent.getStringExtra("extra_prefill_payment");
        if (preName != null && !preName.trim().isEmpty()) {
            etName.setText(preName.trim());
        }
        if (preAmount > 0) {
            etAmount.setText(String.valueOf(preAmount));
        }
        if (prePayment != null && !prePayment.trim().isEmpty()) {
            selectedPaymentMethod = prePayment.trim();
            ensureChipSelected(chipGroupPayment, selectedPaymentMethod);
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
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(selectedDateMillis);

            DatePickerDialog picker = new DatePickerDialog(
                    this,
                    (view, year, month, dayOfMonth) -> {
                        Calendar chosen = Calendar.getInstance();
                        chosen.set(year, month, dayOfMonth, 12, 0, 0);
                        selectedDateMillis = chosen.getTimeInMillis();
                        tvSelectedDate.setText(DateUtils.formatDate(selectedDateMillis));
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
            );
            picker.show();
        });
    }

    private void loadCategoriesAndPayments() {
        viewModel.getCategories(Category.TYPE_INCOME, categories -> {
            chipGroupCategory.removeAllViews();
            if (categories != null && !categories.isEmpty()) {
                for (int i = 0; i < categories.size(); i++) {
                    Category cat = categories.get(i);
                    addOptionChip(chipGroupCategory, cat.getName(), i + 1);
                }
            } else {
                String[] defaults = new String[]{"Salary", "Freelance", "Business", "Interest", "Gift", "Refund", "Other Income"};
                for (int i = 0; i < defaults.length; i++) {
                    addOptionChip(chipGroupCategory, defaults[i], i + 1);
                }
            }
            if (currentIncome == null && chipGroupCategory.getChildCount() > 0 && selectedCategory.isEmpty()) {
                Chip first = (Chip) chipGroupCategory.getChildAt(0);
                first.setChecked(true);
                selectedCategory = first.getText().toString();
            } else {
                ensureChipSelected(chipGroupCategory, selectedCategory);
            }
        });

        chipGroupCategory.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                Chip chip = findViewById(checkedIds.get(0));
                if (chip != null) {
                    selectedCategory = chip.getText().toString();
                }
            }
        });

        viewModel.getPaymentMethods(methods -> {
            chipGroupPayment.removeAllViews();
            if (methods != null && !methods.isEmpty()) {
                for (int i = 0; i < methods.size(); i++) {
                    PaymentMethod pm = methods.get(i);
                    addOptionChip(chipGroupPayment, pm.getName(), i + 100);
                }
            } else {
                String[] defaults = new String[]{"Bank Transfer", "UPI", "Cash", "Debit Card", "Credit Card"};
                for (int i = 0; i < defaults.length; i++) {
                    addOptionChip(chipGroupPayment, defaults[i], i + 100);
                }
            }
            if (currentIncome == null && chipGroupPayment.getChildCount() > 0 && selectedPaymentMethod.isEmpty()) {
                Chip first = (Chip) chipGroupPayment.getChildAt(0);
                first.setChecked(true);
                selectedPaymentMethod = first.getText().toString();
            } else {
                ensureChipSelected(chipGroupPayment, selectedPaymentMethod);
            }
        });

        chipGroupPayment.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                Chip chip = findViewById(checkedIds.get(0));
                if (chip != null) {
                    selectedPaymentMethod = chip.getText().toString();
                }
            }
        });
    }

    private void addOptionChip(ChipGroup group, String label, int id) {
        Chip chip = new Chip(this);
        chip.setText(label);
        chip.setCheckable(true);
        chip.setId(id);
        group.addView(chip);
    }

    private void ensureChipSelected(ChipGroup group, String value) {
        if (group == null || group.getChildCount() == 0) return;
        if (value != null && !value.trim().isEmpty()) {
            for (int i = 0; i < group.getChildCount(); i++) {
                View child = group.getChildAt(i);
                if (child instanceof Chip) {
                    Chip chip = (Chip) child;
                    if (chip.getText().toString().equalsIgnoreCase(value.trim())) {
                        chip.setChecked(true);
                        return;
                    }
                }
            }
            // Value not in default list (e.g. synced/custom category): add and check it
            Chip extra = new Chip(this);
            extra.setText(value.trim());
            extra.setCheckable(true);
            extra.setId(View.generateViewId());
            group.addView(extra);
            extra.setChecked(true);
            return;
        }
        Chip first = (Chip) group.getChildAt(0);
        first.setChecked(true);
    }

    private void checkEditMode() {
        if (getIntent() != null && getIntent().hasExtra(EXTRA_INCOME_ID)) {
            editingIncomeId = getIntent().getLongExtra(EXTRA_INCOME_ID, -1);
            if (editingIncomeId != -1) {
                toolbar.setTitle(R.string.edit_income_title);
                btnSave.setText(R.string.action_update_income);
                btnDelete.setVisibility(View.VISIBLE);
                btnDelete.setOnClickListener(v -> confirmDelete());

                viewModel.getIncomeById(editingIncomeId, income -> {
                    if (income != null) {
                        currentIncome = income;
                        etName.setText(income.getName());
                        etAmount.setText(String.valueOf(income.getAmount()));
                        if (income.getNotes() != null) {
                            etNotes.setText(income.getNotes());
                        }
                        receiptPath = income.getReceiptUri();
                        updateReceiptUi();
                        selectedDateMillis = income.getDate();
                        tvSelectedDate.setText(DateUtils.formatDate(selectedDateMillis));
                        selectedCategory = income.getCategory() != null ? income.getCategory() : "Salary";
                        selectedPaymentMethod = income.getPaymentMethod() != null ? income.getPaymentMethod() : "Bank Transfer";
                        ensureChipSelected(chipGroupCategory, selectedCategory);
                        ensureChipSelected(chipGroupPayment, selectedPaymentMethod);
                    }
                });
            }
        }
    }

    private void validateAndSave() {
        String name = etName.getText() != null ? etName.getText().toString().trim() : "";
        String amountStr = etAmount.getText().toString().trim();
        String notes = etNotes.getText() != null ? etNotes.getText().toString().trim() : "";

        if (name.isEmpty()) {
            tilName.setError(getString(R.string.error_income_name_empty));
            etName.requestFocus();
            return;
        }
        tilName.setError(null);

        if (amountStr.isEmpty()) {
            etAmount.setError(getString(R.string.error_amount_invalid));
            etAmount.requestFocus();
            return;
        }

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
            return;
        }

        int checkedCatId = chipGroupCategory.getCheckedChipId();
        if (checkedCatId != View.NO_ID) {
            Chip catChip = findViewById(checkedCatId);
            if (catChip != null) {
                selectedCategory = catChip.getText().toString();
            }
        }
        int checkedPayId = chipGroupPayment.getCheckedChipId();
        if (checkedPayId != View.NO_ID) {
            Chip payChip = findViewById(checkedPayId);
            if (payChip != null) {
                selectedPaymentMethod = payChip.getText().toString();
            }
        }

        btnSave.setEnabled(false);

        if (editingIncomeId != -1 && currentIncome != null) {
            currentIncome.setName(name);
            currentIncome.setAmount(amount);
            currentIncome.setCategory(selectedCategory);
            currentIncome.setPaymentMethod(selectedPaymentMethod);
            currentIncome.setDate(selectedDateMillis);
            currentIncome.setNotes(notes);
            currentIncome.setReceiptUri(receiptPath);

            viewModel.updateIncome(currentIncome, rows -> {
                Toast.makeText(this, R.string.msg_income_updated, Toast.LENGTH_SHORT).show();
                finish();
            });
        } else {
            Income income = new Income(name, amount, selectedCategory, selectedPaymentMethod, selectedDateMillis, notes);
            income.setReceiptUri(receiptPath);
            viewModel.insertIncome(income, id -> {
                Toast.makeText(this, R.string.msg_income_saved, Toast.LENGTH_SHORT).show();
                finish();
            });
        }
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_delete_income_title)
                .setMessage("Are you sure you want to delete this income entry?")
                .setPositiveButton(R.string.action_delete, (dialog, which) -> {
                    if (currentIncome != null) {
                        ReceiptStorageHelper.deleteReceiptFile(currentIncome.getReceiptUri());
                    }
                    viewModel.deleteIncome(editingIncomeId, rows -> {
                        Toast.makeText(this, R.string.msg_income_deleted, Toast.LENGTH_SHORT).show();
                        finish();
                    });
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }
}
