package com.smartexpense.fragments;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.smartexpense.R;
import com.smartexpense.activities.AddEditExpenseActivity;
import com.smartexpense.activities.AddEditIncomeActivity;
import com.smartexpense.adapters.HistoryAdapter;
import com.smartexpense.models.Category;
import com.smartexpense.models.Expense;
import com.smartexpense.models.HistoryItem;
import com.smartexpense.models.Income;
import com.smartexpense.utils.CurrencyHelper;
import com.smartexpense.utils.DateUtils;
import com.smartexpense.viewmodels.ExpenseViewModel;
import com.smartexpense.viewmodels.ExpenseViewModelFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class HistoryFragment extends Fragment implements HistoryAdapter.OnHistoryItemClickListener {

    private static final String TYPE_ALL = "ALL";
    private static final String TYPE_EXPENSE = "EXPENSE";
    private static final String TYPE_INCOME = "INCOME";

    private ExpenseViewModel viewModel;
    private HistoryAdapter historyAdapter;

    private MaterialButton btnAddIncome;
    private EditText etSearch;
    private ImageView btnClearSearch;
    private ChipGroup chipGroupType;
    private ChipGroup chipGroupCategories;
    private ChipGroup chipGroupDates;
    private TextView tvFilteredTotal;
    private TextView tvFilteredCount;
    private RecyclerView rvHistoryExpenses;
    private LinearLayout layoutEmptyHistory;

    private String selectedType = TYPE_ALL;
    private String currentSearch = "";
    private String selectedCategory = "All";
    private long startDate = 0;
    private long endDate = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_history, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity(), new ExpenseViewModelFactory(requireActivity().getApplication())).get(ExpenseViewModel.class);

        initViews(view);
        setupSearch();
        setupFilters();
        setupRecyclerView();
        observeViewModel();
        refreshCategoryChips();
        applyFilter();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshCategoryChips();
        applyFilter();
    }

    private void initViews(View view) {
        btnAddIncome = view.findViewById(R.id.btn_history_add_income);
        etSearch = view.findViewById(R.id.et_search_expenses);
        btnClearSearch = view.findViewById(R.id.btn_clear_search);
        chipGroupType = view.findViewById(R.id.chip_group_history_type);
        chipGroupCategories = view.findViewById(R.id.chip_group_categories);
        chipGroupDates = view.findViewById(R.id.chip_group_dates);
        tvFilteredTotal = view.findViewById(R.id.tv_filtered_total);
        tvFilteredCount = view.findViewById(R.id.tv_filtered_count);
        rvHistoryExpenses = view.findViewById(R.id.rv_history_expenses);
        layoutEmptyHistory = view.findViewById(R.id.layout_empty_history);

        btnAddIncome.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AddEditIncomeActivity.class)));
    }

    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearch = s.toString().trim();
                btnClearSearch.setVisibility(currentSearch.isEmpty() ? View.GONE : View.VISIBLE);
                applyFilter();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnClearSearch.setOnClickListener(v -> etSearch.setText(""));
    }

    private void setupFilters() {
        chipGroupType.setOnCheckedStateChangeListener((group, checkedIds) -> {
            String newType = TYPE_ALL;
            if (!checkedIds.isEmpty()) {
                int id = checkedIds.get(0);
                if (id == R.id.chip_type_expenses) {
                    newType = TYPE_EXPENSE;
                } else if (id == R.id.chip_type_income) {
                    newType = TYPE_INCOME;
                }
            }
            if (!newType.equals(selectedType)) {
                selectedType = newType;
                selectedCategory = "All";
                refreshCategoryChips();
                applyFilter();
            }
        });

        chipGroupCategories.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                selectedCategory = "All";
            } else {
                Chip chip = group.findViewById(checkedIds.get(0));
                if (chip != null) {
                    selectedCategory = chip.getText().toString();
                }
            }
            applyFilter();
        });

        chipGroupDates.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                startDate = 0;
                endDate = 0;
                applyFilter();
                return;
            }

            int id = checkedIds.get(0);
            long now = System.currentTimeMillis();

            if (id == R.id.chip_date_today) {
                startDate = DateUtils.getStartOfDay(now);
                endDate = DateUtils.getEndOfDay(now);
                applyFilter();
            } else if (id == R.id.chip_date_week) {
                startDate = DateUtils.getStartOfWeek(now);
                endDate = DateUtils.getEndOfWeek(now);
                applyFilter();
            } else if (id == R.id.chip_date_month) {
                startDate = DateUtils.getStartOfMonth(now);
                endDate = DateUtils.getEndOfMonth(now);
                applyFilter();
            } else if (id == R.id.chip_date_custom) {
                showDateRangePicker();
            } else { // chip_date_all
                startDate = 0;
                endDate = 0;
                applyFilter();
            }
        });
    }

    private void refreshCategoryChips() {
        if (viewModel == null || !isAdded()) return;
        if (TYPE_EXPENSE.equals(selectedType)) {
            viewModel.getCategories(Category.TYPE_EXPENSE, categories -> {
                List<String> names = new ArrayList<>();
                if (categories != null && !categories.isEmpty()) {
                    for (Category c : categories) names.add(c.getName());
                } else {
                    names.addAll(Arrays.asList("Food", "Transport", "Shopping", "Bills", "Health", "Education", "Entertainment", "Other"));
                }
                populateCategoryChips(names);
            });
        } else if (TYPE_INCOME.equals(selectedType)) {
            viewModel.getCategories(Category.TYPE_INCOME, categories -> {
                List<String> names = new ArrayList<>();
                if (categories != null && !categories.isEmpty()) {
                    for (Category c : categories) names.add(c.getName());
                } else {
                    names.addAll(Arrays.asList("Salary", "Freelance", "Business", "Interest", "Gift", "Refund", "Other Income"));
                }
                populateCategoryChips(names);
            });
        } else {
            viewModel.getCategories(Category.TYPE_EXPENSE, expenseCats ->
                    viewModel.getCategories(Category.TYPE_INCOME, incomeCats -> {
                        Set<String> merged = new LinkedHashSet<>();
                        if (expenseCats != null && !expenseCats.isEmpty()) {
                            for (Category c : expenseCats) merged.add(c.getName());
                        } else {
                            merged.addAll(Arrays.asList("Food", "Transport", "Shopping", "Bills", "Health", "Education", "Entertainment", "Other"));
                        }
                        if (incomeCats != null && !incomeCats.isEmpty()) {
                            for (Category c : incomeCats) merged.add(c.getName());
                        } else {
                            merged.addAll(Arrays.asList("Salary", "Freelance", "Business", "Interest", "Gift", "Refund", "Other Income"));
                        }
                        populateCategoryChips(new ArrayList<>(merged));
                    }));
        }
    }

    private void populateCategoryChips(List<String> categoryNames) {
        if (!isAdded() || chipGroupCategories == null) return;
        chipGroupCategories.removeAllViews();

        Chip allChip = (Chip) getLayoutInflater().inflate(
                R.layout.item_filter_chip, chipGroupCategories, false);
        allChip.setId(View.generateViewId());
        allChip.setText(R.string.filter_all);
        chipGroupCategories.addView(allChip);

        Chip toCheck = allChip;
        for (String name : categoryNames) {
            if (name == null || name.trim().isEmpty()) continue;
            Chip chip = (Chip) getLayoutInflater().inflate(
                    R.layout.item_filter_chip, chipGroupCategories, false);
            chip.setId(View.generateViewId());
            chip.setText(name);
            chipGroupCategories.addView(chip);
            if (name.equalsIgnoreCase(selectedCategory)) {
                toCheck = chip;
            }
        }
        toCheck.setChecked(true);
    }

    private void showDateRangePicker() {
        Calendar cal = Calendar.getInstance();
        DatePickerDialog startPicker = new DatePickerDialog(requireContext(), (view, year, month, dayOfMonth) -> {
            Calendar startCal = Calendar.getInstance();
            startCal.set(year, month, dayOfMonth);
            long chosenStart = DateUtils.getStartOfDay(startCal.getTimeInMillis());

            DatePickerDialog endPicker = new DatePickerDialog(requireContext(), (v2, y2, m2, d2) -> {
                Calendar endCal = Calendar.getInstance();
                endCal.set(y2, m2, d2);
                long chosenEnd = DateUtils.getEndOfDay(endCal.getTimeInMillis());

                if (chosenEnd >= chosenStart) {
                    startDate = chosenStart;
                    endDate = chosenEnd;
                } else {
                    startDate = chosenEnd;
                    endDate = chosenStart;
                }

                Chip chipCustom = chipGroupDates.findViewById(R.id.chip_date_custom);
                if (chipCustom != null) {
                    chipCustom.setText(DateUtils.formatSimpleDate(startDate) + " - " + DateUtils.formatSimpleDate(endDate));
                }
                applyFilter();
            }, year, month, dayOfMonth);

            endPicker.setTitle("Select End Date");
            endPicker.show();

        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));

        startPicker.setTitle("Select Start Date");
        startPicker.show();
    }

    private void setupRecyclerView() {
        historyAdapter = new HistoryAdapter(requireContext(), this);
        rvHistoryExpenses.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvHistoryExpenses.setAdapter(historyAdapter);
    }

    private void observeViewModel() {
        viewModel.getFilteredHistoryItems().observe(getViewLifecycleOwner(), items -> {
            if (items != null && !items.isEmpty()) {
                historyAdapter.setItems(items);
                rvHistoryExpenses.setVisibility(View.VISIBLE);
                layoutEmptyHistory.setVisibility(View.GONE);

                double totalExpense = 0.0;
                double totalIncome = 0.0;
                for (HistoryItem item : items) {
                    if (item.isIncome()) {
                        totalIncome += item.getAmount();
                    } else {
                        totalExpense += item.getAmount();
                    }
                }

                if (TYPE_INCOME.equals(selectedType)) {
                    tvFilteredTotal.setText("Income: +" + CurrencyHelper.formatAmount(requireContext(), totalIncome));
                    tvFilteredTotal.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_good));
                } else if (TYPE_EXPENSE.equals(selectedType)) {
                    tvFilteredTotal.setText("Spent: " + CurrencyHelper.formatAmount(requireContext(), totalExpense));
                    tvFilteredTotal.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary));
                } else {
                    tvFilteredTotal.setText("+" + CurrencyHelper.formatAmount(requireContext(), totalIncome)
                            + "  •  -" + CurrencyHelper.formatAmount(requireContext(), totalExpense));
                    tvFilteredTotal.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary));
                }
                tvFilteredCount.setText(items.size() + (items.size() == 1 ? " transaction" : " transactions"));
            } else {
                historyAdapter.setItems(null);
                rvHistoryExpenses.setVisibility(View.GONE);
                layoutEmptyHistory.setVisibility(View.VISIBLE);

                tvFilteredTotal.setText("Total: " + CurrencyHelper.formatAmount(requireContext(), 0.0));
                tvFilteredTotal.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary));
                tvFilteredCount.setText("0 transactions");
            }
        });
    }

    private void applyFilter() {
        if (viewModel != null) {
            viewModel.filterHistory(selectedType, currentSearch, selectedCategory, startDate, endDate);
        }
    }

    @Override
    public void onExpenseEdit(Expense expense) {
        Intent intent = new Intent(requireContext(), AddEditExpenseActivity.class);
        intent.putExtra(AddEditExpenseActivity.EXTRA_EXPENSE_ID, expense.getId());
        startActivity(intent);
    }

    @Override
    public void onExpenseDelete(Expense expense) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_delete_title)
                .setMessage(getString(R.string.dialog_delete_message, expense.getName()))
                .setPositiveButton(R.string.action_delete, (dialog, which) ->
                        viewModel.deleteExpense(expense.getId(), rows -> {
                            applyFilter();
                            viewModel.refreshDashboardData();
                        }))
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    @Override
    public void onIncomeEdit(Income income) {
        Intent intent = new Intent(requireContext(), AddEditIncomeActivity.class);
        intent.putExtra(AddEditIncomeActivity.EXTRA_INCOME_ID, income.getId());
        startActivity(intent);
    }

    @Override
    public void onIncomeDelete(Income income) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_delete_income_title)
                .setMessage(getString(R.string.dialog_delete_income_message, income.getName()))
                .setPositiveButton(R.string.action_delete, (dialog, which) ->
                        viewModel.deleteIncome(income.getId(), rows -> {
                            applyFilter();
                            viewModel.refreshDashboardData();
                        }))
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }
}
