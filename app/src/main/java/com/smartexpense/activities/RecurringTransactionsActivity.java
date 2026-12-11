package com.smartexpense.activities;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.smartexpense.R;
import com.smartexpense.adapters.RecurringTransactionAdapter;
import com.smartexpense.models.RecurringTransaction;
import com.smartexpense.repositories.ExpenseRepository;
import com.smartexpense.utils.AuthGuard;
import com.smartexpense.viewmodels.ExpenseViewModel;
import com.smartexpense.viewmodels.ExpenseViewModelFactory;
import java.util.Calendar;

public class RecurringTransactionsActivity extends AppCompatActivity implements RecurringTransactionAdapter.OnRecurringClickListener {

    private ExpenseViewModel viewModel;
    private RecurringTransactionAdapter adapter;

    private MaterialToolbar toolbar;
    private RecyclerView rvTransactions;
    private LinearLayout layoutEmpty;
    private MaterialButton btnAdd;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AuthGuard.requireAuthenticatedUser(this)) return;
        setContentView(R.layout.activity_recurring_transactions);

        viewModel = new ViewModelProvider(this, new ExpenseViewModelFactory(getApplication())).get(ExpenseViewModel.class);

        initViews();
        setupToolbar();
        setupRecyclerView();
        loadRecurring();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar_recurring);
        rvTransactions = findViewById(R.id.rv_recurring_transactions);
        layoutEmpty = findViewById(R.id.layout_empty_recurring);
        btnAdd = findViewById(R.id.btn_add_recurring);

        btnAdd.setOnClickListener(v -> showAddRecurringDialog());
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void setupRecyclerView() {
        adapter = new RecurringTransactionAdapter(this, this);
        rvTransactions.setLayoutManager(new LinearLayoutManager(this));
        rvTransactions.setAdapter(adapter);
    }

    private void loadRecurring() {
        viewModel.getRecurringTransactions(list -> {
            if (list == null || list.isEmpty()) {
                layoutEmpty.setVisibility(View.VISIBLE);
                rvTransactions.setVisibility(View.GONE);
            } else {
                layoutEmpty.setVisibility(View.GONE);
                rvTransactions.setVisibility(View.VISIBLE);
                adapter.setItems(list);
            }
        });
    }

    private void showAddRecurringDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_recurring, null);
        EditText etName = dialogView.findViewById(R.id.et_dialog_recurring_name);
        EditText etAmount = dialogView.findViewById(R.id.et_dialog_recurring_amount);
        RadioGroup rgType = dialogView.findViewById(R.id.rg_recurring_type);
        ChipGroup chipGroupFreq = dialogView.findViewById(R.id.chip_group_frequency);

        new MaterialAlertDialogBuilder(this)
                .setView(dialogView)
                .setPositiveButton(R.string.btn_save, (dialog, which) -> {
                    String name = etName.getText().toString().trim();
                    String amtStr = etAmount.getText().toString().trim();
                    if (name.isEmpty() || amtStr.isEmpty()) {
                        Toast.makeText(this, "Please enter name and amount", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    double amount;
                    try {
                        amount = Double.parseDouble(amtStr);
                        if (amount <= 0) throw new NumberFormatException();
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String type = rgType.getCheckedRadioButtonId() == R.id.rb_recurring_income ? "INCOME" : "EXPENSE";

                    String frequency = RecurringTransaction.FREQ_MONTHLY;
                    int checkedFreqId = chipGroupFreq.getCheckedChipId();
                    if (checkedFreqId == R.id.chip_freq_daily) {
                        frequency = RecurringTransaction.FREQ_DAILY;
                    } else if (checkedFreqId == R.id.chip_freq_weekly) {
                        frequency = RecurringTransaction.FREQ_WEEKLY;
                    } else if (checkedFreqId == R.id.chip_freq_yearly) {
                        frequency = RecurringTransaction.FREQ_YEARLY;
                    }

                    long now = System.currentTimeMillis();
                    long nextOccurrence = ExpenseRepository.computeNextOccurrence(now, frequency);
                    String category = type.equals("INCOME") ? "Salary" : "Bills";
                    String payment = "Bank Transfer";

                    RecurringTransaction item = new RecurringTransaction(
                            name,
                            amount,
                            type,
                            category,
                            payment,
                            frequency,
                            now,
                            null,
                            nextOccurrence,
                            true,
                            true,
                            ""
                    );

                    viewModel.insertRecurringTransaction(item, id -> {
                        Toast.makeText(this, "Recurring transaction rule created", Toast.LENGTH_SHORT).show();
                        loadRecurring();
                    });
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    @Override
    public void onDeleteRecurring(RecurringTransaction item) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete Recurring Rule")
                .setMessage("Delete rule for \"" + item.getName() + "\"?")
                .setPositiveButton(R.string.action_delete, (dialog, which) -> {
                    viewModel.deleteRecurringTransaction(item.getId(), unused -> {
                        Toast.makeText(this, "Rule deleted", Toast.LENGTH_SHORT).show();
                        loadRecurring();
                    });
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }
}
