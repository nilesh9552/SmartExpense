package com.smartexpense.activities;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.smartexpense.R;
import com.smartexpense.models.Category;
import com.smartexpense.models.Expense;
import com.smartexpense.models.PaymentMethod;
import com.smartexpense.repositories.ExpenseRepository;
import com.smartexpense.utils.AuthGuard;
import com.smartexpense.utils.PreferenceManager;
import java.util.List;

/**
 * Lightweight, dedicated quick entry interface launched directly from home screen widget.
 * Validates, saves directly to Room, updates widget state, and closes without loading full app.
 */
public class QuickAddExpenseWidgetActivity extends AppCompatActivity {

    private ExpenseRepository repository;
    private PreferenceManager prefManager;

    private TextView tvCurrencyPrefix;
    private EditText etAmount;
    private TextInputLayout tilName;
    private TextInputEditText etName;
    private ChipGroup chipGroupCategory;
    private ChipGroup chipGroupPayment;
    private TextInputEditText etNotes;
    private MaterialButton btnSave;
    private MaterialButton btnCancel;

    private String selectedCategory = "Food";
    private String selectedPaymentMethod = "UPI";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AuthGuard.requireAuthenticatedUser(this)) return;
        setContentView(R.layout.activity_quick_add_widget);

        repository = ExpenseRepository.getInstance(this);
        prefManager = new PreferenceManager(this);

        initViews();
        loadCategoriesAndPayments();
    }

    private void initViews() {
        tvCurrencyPrefix = findViewById(R.id.tv_widget_currency_prefix);
        etAmount = findViewById(R.id.et_widget_amount);
        tilName = findViewById(R.id.til_widget_name);
        etName = findViewById(R.id.et_widget_name);
        chipGroupCategory = findViewById(R.id.chip_group_widget_category);
        chipGroupPayment = findViewById(R.id.chip_group_widget_payment);
        etNotes = findViewById(R.id.et_widget_notes);
        btnSave = findViewById(R.id.btn_widget_save);
        btnCancel = findViewById(R.id.btn_widget_cancel);

        tvCurrencyPrefix.setText(prefManager.getCurrencySymbol());

        btnCancel.setOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> validateAndSave());
    }

    private void loadCategoriesAndPayments() {
        repository.getCategories(Category.TYPE_EXPENSE, categories -> {
            chipGroupCategory.removeAllViews();
            if (categories != null && !categories.isEmpty()) {
                for (int i = 0; i < categories.size(); i++) {
                    Category cat = categories.get(i);
                    Chip chip = new Chip(this);
                    chip.setText(cat.getName());
                    chip.setCheckable(true);
                    chip.setId(i + 1);
                    chipGroupCategory.addView(chip);
                    if (i == 0) {
                        chip.setChecked(true);
                        selectedCategory = cat.getName();
                    }
                }
            } else {
                // Fallback default chips
                String[] defaults = new String[]{"Food", "Transport", "Shopping", "Bills", "Health", "Other"};
                for (int i = 0; i < defaults.length; i++) {
                    Chip chip = new Chip(this);
                    chip.setText(defaults[i]);
                    chip.setCheckable(true);
                    chip.setId(i + 1);
                    chipGroupCategory.addView(chip);
                    if (i == 0) chip.setChecked(true);
                }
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

        repository.getPaymentMethods(methods -> {
            chipGroupPayment.removeAllViews();
            if (methods != null && !methods.isEmpty()) {
                for (int i = 0; i < methods.size(); i++) {
                    PaymentMethod pm = methods.get(i);
                    Chip chip = new Chip(this);
                    chip.setText(pm.getName());
                    chip.setCheckable(true);
                    chip.setId(i + 100);
                    chipGroupPayment.addView(chip);
                    if (i == 0) {
                        chip.setChecked(true);
                        selectedPaymentMethod = pm.getName();
                    }
                }
            } else {
                String[] defaults = new String[]{"Cash", "UPI", "Credit Card", "Debit Card"};
                for (int i = 0; i < defaults.length; i++) {
                    Chip chip = new Chip(this);
                    chip.setText(defaults[i]);
                    chip.setCheckable(true);
                    chip.setId(i + 100);
                    chipGroupPayment.addView(chip);
                    if (i == 0) chip.setChecked(true);
                }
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

    private void validateAndSave() {
        String amountStr = etAmount.getText().toString().trim();
        String nameStr = etName.getText().toString().trim();
        String notesStr = etNotes.getText() != null ? etNotes.getText().toString().trim() : "";

        if (amountStr.isEmpty()) {
            etAmount.setError(getString(R.string.error_amount_required));
            etAmount.requestFocus();
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
            if (amount <= 0) {
                etAmount.setError(getString(R.string.error_amount_positive));
                etAmount.requestFocus();
                return;
            }
        } catch (NumberFormatException e) {
            etAmount.setError(getString(R.string.error_amount_invalid));
            etAmount.requestFocus();
            return;
        }

        if (nameStr.isEmpty()) {
            tilName.setError(getString(R.string.error_title_required));
            etName.requestFocus();
            return;
        }
        tilName.setError(null);

        // Prevent double submit
        btnSave.setEnabled(false);

        Expense expense = new Expense(
                nameStr,
                amount,
                selectedCategory,
                selectedPaymentMethod,
                System.currentTimeMillis(),
                notesStr
        );

        repository.insertExpense(expense, id -> {
            Toast.makeText(this, "Expense recorded successfully", Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}
