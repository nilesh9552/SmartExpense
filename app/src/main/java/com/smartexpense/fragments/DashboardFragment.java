package com.smartexpense.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.smartexpense.R;
import com.smartexpense.activities.AddEditExpenseActivity;
import com.smartexpense.activities.AddEditIncomeActivity;
import com.smartexpense.activities.MainActivity;
import com.smartexpense.activities.RecurringTransactionsActivity;
import com.smartexpense.activities.SavingsGoalsActivity;
import com.smartexpense.activities.UdharActivity;
import com.smartexpense.adapters.CategorySummaryAdapter;
import com.smartexpense.adapters.ExpenseAdapter;
import com.smartexpense.models.Expense;
import com.smartexpense.utils.CurrencyHelper;
import com.smartexpense.utils.DateUtils;
import com.smartexpense.utils.PreferenceManager;
import com.smartexpense.utils.ReviewPromptHelper;
import com.smartexpense.viewmodels.ExpenseViewModel;
import com.smartexpense.viewmodels.ExpenseViewModelFactory;
import java.util.Calendar;

public class DashboardFragment extends Fragment implements ExpenseAdapter.OnExpenseClickListener {

    private ExpenseViewModel viewModel;
    private PreferenceManager prefManager;

    private TextView tvGreeting;
    private TextView tvCurrentMonthBadge;
    private TextView tvTotalMonthlySpent;
    private TextView tvMonthlyIncome;
    private TextView tvNetBalance;
    private TextView tvBudgetLabel;
    private TextView tvBudgetPercent;
    private ProgressBar pbMonthlyBudget;
    private TextView tvRemainingBudget;
    private TextView tvBudgetStatusPill;
    private TextView tvSafeDailySpend;
    private TextView tvTodaySpent;
    private MaterialCardView cardQuickAdd;
    private MaterialCardView cardQuickAddIncome;
    private MaterialCardView cardTrackerUdhar;
    private MaterialCardView cardTrackerGoals;
    private MaterialCardView cardTrackerRecurring;
    private TextView btnViewAll;
    private TextView tvEmptyCategories;
    private LinearLayout layoutEmptyRecent;

    private RecyclerView rvCategorySummary;
    private RecyclerView rvRecentExpenses;

    private CategorySummaryAdapter categorySummaryAdapter;
    private ExpenseAdapter expenseAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        prefManager = new PreferenceManager(requireContext());
        viewModel = new ViewModelProvider(requireActivity(), new ExpenseViewModelFactory(requireActivity().getApplication())).get(ExpenseViewModel.class);

        initViews(view);
        setupRecyclerViews();
        observeViewModel();
        if (isAdded()) {
            ReviewPromptHelper.maybePromptForReview(requireActivity());
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        updateHeaderUser();
        if (viewModel != null) {
            viewModel.refreshDashboardData();
        }
    }

    private void updateHeaderUser() {
        if (tvGreeting != null && prefManager != null) {
            String fullName = prefManager.getUserFullName();
            if (fullName != null && !fullName.trim().isEmpty()) {
                tvGreeting.setText(fullName.trim());
            } else {
                tvGreeting.setText("Financial Overview");
            }
        }
    }

    private void initViews(View view) {
        tvGreeting = view.findViewById(R.id.tv_greeting);
        tvCurrentMonthBadge = view.findViewById(R.id.tv_current_month_badge);
        tvTotalMonthlySpent = view.findViewById(R.id.tv_total_monthly_spent);
        tvMonthlyIncome = view.findViewById(R.id.tv_monthly_income);
        tvNetBalance = view.findViewById(R.id.tv_net_balance);
        tvBudgetLabel = view.findViewById(R.id.tv_budget_label);
        tvBudgetPercent = view.findViewById(R.id.tv_budget_percent);
        pbMonthlyBudget = view.findViewById(R.id.pb_monthly_budget);
        tvRemainingBudget = view.findViewById(R.id.tv_remaining_budget);
        tvBudgetStatusPill = view.findViewById(R.id.tv_budget_status_pill);
        tvSafeDailySpend = view.findViewById(R.id.tv_safe_daily_spend);
        tvTodaySpent = view.findViewById(R.id.tv_today_spent);
        cardQuickAdd = view.findViewById(R.id.card_quick_add);
        cardQuickAddIncome = view.findViewById(R.id.card_quick_add_income);
        cardTrackerUdhar = view.findViewById(R.id.card_tracker_udhar);
        cardTrackerGoals = view.findViewById(R.id.card_tracker_goals);
        cardTrackerRecurring = view.findViewById(R.id.card_tracker_recurring);
        btnViewAll = view.findViewById(R.id.btn_view_all_history);
        tvEmptyCategories = view.findViewById(R.id.tv_empty_categories);
        layoutEmptyRecent = view.findViewById(R.id.layout_empty_recent);
        rvCategorySummary = view.findViewById(R.id.rv_category_summary);
        rvRecentExpenses = view.findViewById(R.id.rv_recent_expenses);

        tvCurrentMonthBadge.setText(DateUtils.formatMonthYear(System.currentTimeMillis()));
        updateHeaderUser();

        cardQuickAdd.setOnClickListener(v -> {
            Intent intent = new Intent(requireActivity(), AddEditExpenseActivity.class);
            startActivity(intent);
        });

        cardQuickAddIncome.setOnClickListener(v -> {
            Intent intent = new Intent(requireActivity(), AddEditIncomeActivity.class);
            startActivity(intent);
        });

        cardTrackerUdhar.setOnClickListener(v ->
                startActivity(new Intent(requireActivity(), UdharActivity.class)));
        cardTrackerGoals.setOnClickListener(v ->
                startActivity(new Intent(requireActivity(), SavingsGoalsActivity.class)));
        cardTrackerRecurring.setOnClickListener(v ->
                startActivity(new Intent(requireActivity(), RecurringTransactionsActivity.class)));

        btnViewAll.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToTab(R.id.nav_history);
            }
        });
    }

    private void setupRecyclerViews() {
        categorySummaryAdapter = new CategorySummaryAdapter(requireContext());
        rvCategorySummary.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvCategorySummary.setAdapter(categorySummaryAdapter);

        expenseAdapter = new ExpenseAdapter(requireContext(), this);
        rvRecentExpenses.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvRecentExpenses.setAdapter(expenseAdapter);
    }

    private void observeViewModel() {
        // Today's spending
        viewModel.getTodaySpending().observe(getViewLifecycleOwner(), spent -> {
            tvTodaySpent.setText(CurrencyHelper.formatAmount(requireContext(), spent != null ? spent : 0.0));
        });

        // Monthly income
        viewModel.getMonthlyIncome().observe(getViewLifecycleOwner(), income -> {
            tvMonthlyIncome.setText(CurrencyHelper.formatAmount(requireContext(), income != null ? income : 0.0));
        });

        // Net balance
        viewModel.getNetBalance().observe(getViewLifecycleOwner(), balance -> {
            double bal = balance != null ? balance : 0.0;
            tvNetBalance.setText(CurrencyHelper.formatAmount(requireContext(), bal));
            int color = bal >= 0 ? R.color.status_good : R.color.status_danger;
            tvNetBalance.setTextColor(ContextCompat.getColor(requireContext(), color));
        });

        // Monthly spending & Budget progress
        viewModel.getMonthlySpending().observe(getViewLifecycleOwner(), spent -> {
            double totalSpent = spent != null ? spent : 0.0;
            tvTotalMonthlySpent.setText(CurrencyHelper.formatAmount(requireContext(), totalSpent));

            double budget = prefManager.getMonthlyBudget();
            tvBudgetLabel.setText(getString(R.string.monthly_budget) + ": " + CurrencyHelper.formatAmount(requireContext(), budget));

            if (budget > 0) {
                int percentage = (int) Math.round((totalSpent / budget) * 100);
                pbMonthlyBudget.setProgress(Math.min(percentage, 100));
                tvBudgetPercent.setText(getString(R.string.budget_used, percentage));

                double remaining = budget - totalSpent;
                if (remaining >= 0) {
                    tvRemainingBudget.setText(CurrencyHelper.formatAmount(requireContext(), remaining));
                    tvRemainingBudget.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_good));

                    if (percentage >= 80) {
                        tvBudgetStatusPill.setText("Caution (80%+)");
                        tvBudgetStatusPill.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_warning));
                    } else {
                        tvBudgetStatusPill.setText("On Track");
                        tvBudgetStatusPill.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_good));
                    }

                    int daysLeft = getRemainingDaysInMonthInclusive();
                    double safePerDay = computeSafeDailyLimit(remaining, daysLeft);
                    tvSafeDailySpend.setVisibility(View.VISIBLE);
                    tvSafeDailySpend.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary));
                    tvSafeDailySpend.setText(getString(R.string.safe_daily_spend_fmt,
                            CurrencyHelper.formatAmount(requireContext(), safePerDay), daysLeft));
                } else {
                    tvRemainingBudget.setText("-" + CurrencyHelper.formatAmount(requireContext(), Math.abs(remaining)));
                    tvRemainingBudget.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_danger));

                    tvBudgetStatusPill.setText("Exceeded!");
                    tvBudgetStatusPill.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_danger));

                    tvSafeDailySpend.setVisibility(View.VISIBLE);
                    tvSafeDailySpend.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_danger));
                    tvSafeDailySpend.setText(R.string.safe_daily_spend_exceeded);
                }
            } else {
                pbMonthlyBudget.setProgress(0);
                tvBudgetPercent.setText("No budget set");
                tvRemainingBudget.setText("—");
                tvBudgetStatusPill.setText("No Limit");
                tvSafeDailySpend.setVisibility(View.GONE);
            }
        });

        // Category breakdown
        viewModel.getMonthlyCategories().observe(getViewLifecycleOwner(), summaries -> {
            if (summaries != null && !summaries.isEmpty()) {
                tvEmptyCategories.setVisibility(View.GONE);
                rvCategorySummary.setVisibility(View.VISIBLE);
                categorySummaryAdapter.setSummaries(summaries);
            } else {
                tvEmptyCategories.setVisibility(View.VISIBLE);
                rvCategorySummary.setVisibility(View.GONE);
            }
        });

        // Recent expenses
        viewModel.getRecentExpenses().observe(getViewLifecycleOwner(), expenses -> {
            if (expenses != null && !expenses.isEmpty()) {
                layoutEmptyRecent.setVisibility(View.GONE);
                rvRecentExpenses.setVisibility(View.VISIBLE);
                expenseAdapter.setExpenses(expenses);
            } else {
                layoutEmptyRecent.setVisibility(View.VISIBLE);
                rvRecentExpenses.setVisibility(View.GONE);
            }
        });
    }

    public static double computeSafeDailyLimit(double remainingBudget, int remainingDaysInclusive) {
        if (remainingBudget <= 0 || remainingDaysInclusive <= 0) return 0.0;
        return remainingBudget / remainingDaysInclusive;
    }

    private int getRemainingDaysInMonthInclusive() {
        Calendar cal = Calendar.getInstance();
        int maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        int today = cal.get(Calendar.DAY_OF_MONTH);
        return Math.max(1, maxDay - today + 1);
    }

    @Override
    public void onExpenseClick(Expense expense) {
        onExpenseEdit(expense);
    }

    @Override
    public void onExpenseEdit(Expense expense) {
        Intent intent = new Intent(requireActivity(), AddEditExpenseActivity.class);
        intent.putExtra(AddEditExpenseActivity.EXTRA_EXPENSE_ID, expense.getId());
        startActivity(intent);
    }

    @Override
    public void onExpenseDelete(Expense expense) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_delete_title)
                .setMessage(getString(R.string.dialog_delete_message, expense.getName()))
                .setPositiveButton(R.string.action_delete, (dialog, which) -> {
                    viewModel.deleteExpense(expense.getId(), null);
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }
}
