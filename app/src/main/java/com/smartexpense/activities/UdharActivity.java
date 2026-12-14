package com.smartexpense.activities;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.smartexpense.R;
import com.smartexpense.adapters.DebtAdapter;
import com.smartexpense.models.DebtRecord;
import com.smartexpense.utils.AuthGuard;
import com.smartexpense.utils.CurrencyHelper;
import com.smartexpense.viewmodels.ExpenseViewModel;
import com.smartexpense.viewmodels.ExpenseViewModelFactory;
import java.util.ArrayList;
import java.util.List;

/**
 * Tracks personal Lend (to receive) and Borrow (to pay) / Udhar balances.
 */
public class UdharActivity extends AppCompatActivity implements DebtAdapter.OnDebtActionListener {

    private ExpenseViewModel viewModel;
    private DebtAdapter adapter;

    private TextView tvToReceive;
    private TextView tvToPay;
    private ChipGroup chipGroupFilter;
    private RecyclerView rvUdhar;
    private LinearLayout layoutEmpty;

    private List<DebtRecord> allRecords = new ArrayList<>();
    private int filterMode = 0; // 0=pending, 1=settled, 2=all

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AuthGuard.requireAuthenticatedUser(this)) return;
        setContentView(R.layout.activity_udhar);

        viewModel = new ViewModelProvider(this, new ExpenseViewModelFactory(getApplication())).get(ExpenseViewModel.class);

        MaterialToolbar toolbar = findViewById(R.id.toolbar_udhar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvToReceive = findViewById(R.id.tv_udhar_to_receive);
        tvToPay = findViewById(R.id.tv_udhar_to_pay);
        chipGroupFilter = findViewById(R.id.chip_group_udhar_filter);
        rvUdhar = findViewById(R.id.rv_udhar);
        layoutEmpty = findViewById(R.id.layout_empty_udhar);
        FloatingActionButton fab = findViewById(R.id.fab_add_udhar);

        adapter = new DebtAdapter(this, this);
        rvUdhar.setLayoutManager(new LinearLayoutManager(this));
        rvUdhar.setAdapter(adapter);

        chipGroupFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                int id = checkedIds.get(0);
                if (id == R.id.chip_udhar_settled) filterMode = 1;
                else if (id == R.id.chip_udhar_all) filterMode = 2;
                else filterMode = 0;
                applyFilterAndTotals();
            }
        });

        fab.setOnClickListener(v -> showAddEditDialog(null));
        loadDebts();
    }

    private void loadDebts() {
        viewModel.getDebtRecords(list -> {
            allRecords = list != null ? list : new ArrayList<>();
            applyFilterAndTotals();
        });
    }

    private void applyFilterAndTotals() {
        double toReceive = 0.0;
        double toPay = 0.0;
        List<DebtRecord> filtered = new ArrayList<>();

        for (DebtRecord r : allRecords) {
            if (!r.isSettled()) {
                if (r.isLend()) toReceive += r.getAmount();
                else toPay += r.getAmount();
            }
            if (filterMode == 0 && !r.isSettled()) filtered.add(r);
            else if (filterMode == 1 && r.isSettled()) filtered.add(r);
            else if (filterMode == 2) filtered.add(r);
        }

        tvToReceive.setText(CurrencyHelper.formatAmount(this, toReceive));
        tvToPay.setText(CurrencyHelper.formatAmount(this, toPay));
        adapter.setItems(filtered);

        boolean empty = filtered.isEmpty();
        rvUdhar.setVisibility(empty ? View.GONE : View.VISIBLE);
        layoutEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
    }

    private void showAddEditDialog(DebtRecord existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_debt, null);
        RadioGroup rgType = view.findViewById(R.id.rg_debt_type);
        RadioButton rbLend = view.findViewById(R.id.rb_debt_lend);
        RadioButton rbBorrow = view.findViewById(R.id.rb_debt_borrow);
        TextInputEditText etPerson = view.findViewById(R.id.et_debt_person);
        TextInputEditText etAmount = view.findViewById(R.id.et_debt_amount);
        TextInputEditText etNote = view.findViewById(R.id.et_debt_note);

        if (existing != null) {
            if (existing.isLend()) rbLend.setChecked(true);
            else rbBorrow.setChecked(true);
            etPerson.setText(existing.getPersonName());
            etAmount.setText(String.valueOf(existing.getAmount()));
            etNote.setText(existing.getNote());
        }

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(existing != null ? R.string.udhar_edit : R.string.udhar_add)
                .setView(view)
                .setPositiveButton(R.string.btn_save, (d, w) -> {
                    String person = etPerson.getText() != null ? etPerson.getText().toString().trim() : "";
                    String amtRaw = etAmount.getText() != null ? etAmount.getText().toString().trim() : "";
                    String note = etNote.getText() != null ? etNote.getText().toString().trim() : "";

                    if (person.isEmpty() || amtRaw.isEmpty()) {
                        Toast.makeText(this, "Enter person name and amount", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    double amount;
                    try {
                        amount = Double.parseDouble(amtRaw);
                        if (amount <= 0) throw new NumberFormatException();
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, R.string.error_amount_invalid, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String type = rgType.getCheckedRadioButtonId() == R.id.rb_debt_borrow
                            ? DebtRecord.TYPE_BORROW
                            : DebtRecord.TYPE_LEND;

                    if (existing != null) {
                        existing.setPersonName(person);
                        existing.setAmount(amount);
                        existing.setType(type);
                        existing.setNote(note);
                        viewModel.updateDebt(existing, rows -> loadDebts());
                    } else {
                        DebtRecord record = new DebtRecord(person, amount, type, note, 0L);
                        viewModel.insertDebt(record, id -> loadDebts());
                    }
                })
                .setNegativeButton(R.string.dialog_cancel, null);

        if (existing != null) {
            builder.setNeutralButton(R.string.action_delete, (d, w) -> onDeleteDebt(existing));
        }
        builder.show();
    }

    @Override
    public void onEditDebt(DebtRecord record) {
        showAddEditDialog(record);
    }

    @Override
    public void onToggleSettled(DebtRecord record) {
        boolean next = !record.isSettled();
        record.setSettled(next);
        record.setSettledAt(next ? System.currentTimeMillis() : 0L);
        viewModel.updateDebt(record, rows -> loadDebts());
    }

    @Override
    public void onDeleteDebt(DebtRecord record) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.action_delete)
                .setMessage(getString(R.string.dialog_delete_message, record.getPersonName()))
                .setPositiveButton(R.string.action_delete, (d, w) -> viewModel.deleteDebt(record.getId(), r -> loadDebts()))
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }
}
