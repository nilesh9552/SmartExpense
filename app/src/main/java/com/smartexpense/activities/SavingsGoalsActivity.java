package com.smartexpense.activities;

import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.smartexpense.R;
import com.smartexpense.adapters.SavingsGoalAdapter;
import com.smartexpense.models.SavingsGoal;
import com.smartexpense.utils.AuthGuard;
import com.smartexpense.utils.CurrencyHelper;
import com.smartexpense.viewmodels.ExpenseViewModel;
import com.smartexpense.viewmodels.ExpenseViewModelFactory;
import java.util.List;

/**
 * Allows users to create, fund, edit, and track personal Savings Goals.
 */
public class SavingsGoalsActivity extends AppCompatActivity implements SavingsGoalAdapter.OnGoalActionListener {

    private ExpenseViewModel viewModel;
    private SavingsGoalAdapter adapter;

    private TextView tvTotalSaved;
    private TextView tvGoalsCount;
    private RecyclerView rvGoals;
    private LinearLayout layoutEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AuthGuard.requireAuthenticatedUser(this)) return;
        setContentView(R.layout.activity_savings_goals);

        viewModel = new ViewModelProvider(this, new ExpenseViewModelFactory(getApplication())).get(ExpenseViewModel.class);

        MaterialToolbar toolbar = findViewById(R.id.toolbar_savings_goals);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvTotalSaved = findViewById(R.id.tv_goals_total_saved);
        tvGoalsCount = findViewById(R.id.tv_goals_count);
        rvGoals = findViewById(R.id.rv_savings_goals);
        layoutEmpty = findViewById(R.id.layout_empty_goals);
        FloatingActionButton fab = findViewById(R.id.fab_add_goal);

        adapter = new SavingsGoalAdapter(this, this);
        rvGoals.setLayoutManager(new LinearLayoutManager(this));
        rvGoals.setAdapter(adapter);

        fab.setOnClickListener(v -> showAddEditGoalDialog(null));
        loadGoals();
    }

    private void loadGoals() {
        viewModel.getSavingsGoals(list -> renderGoals(list));
    }

    private void renderGoals(List<SavingsGoal> goals) {
        double totalSaved = 0.0;
        int count = goals != null ? goals.size() : 0;
        if (goals != null) {
            for (SavingsGoal g : goals) totalSaved += g.getSavedAmount();
        }
        tvTotalSaved.setText(CurrencyHelper.formatAmount(this, totalSaved));
        tvGoalsCount.setText(count + (count == 1 ? " goal" : " goals"));
        adapter.setItems(goals);

        boolean empty = count == 0;
        rvGoals.setVisibility(empty ? View.GONE : View.VISIBLE);
        layoutEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
    }

    private void showAddEditGoalDialog(SavingsGoal existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_goal, null);
        TextInputEditText etTitle = view.findViewById(R.id.et_goal_title);
        TextInputEditText etTarget = view.findViewById(R.id.et_goal_target);
        TextInputEditText etSaved = view.findViewById(R.id.et_goal_saved);

        if (existing != null) {
            etTitle.setText(existing.getTitle());
            etTarget.setText(String.valueOf(existing.getTargetAmount()));
            etSaved.setText(String.valueOf(existing.getSavedAmount()));
        } else {
            etSaved.setText("0");
        }

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(existing != null ? R.string.goal_edit : R.string.goal_add)
                .setView(view)
                .setPositiveButton(R.string.btn_save, (d, w) -> {
                    String title = etTitle.getText() != null ? etTitle.getText().toString().trim() : "";
                    String targetRaw = etTarget.getText() != null ? etTarget.getText().toString().trim() : "";
                    String savedRaw = etSaved.getText() != null ? etSaved.getText().toString().trim() : "0";
                    if (title.isEmpty() || targetRaw.isEmpty()) {
                        Toast.makeText(this, "Enter goal title and target amount", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    double target;
                    double saved;
                    try {
                        target = Double.parseDouble(targetRaw);
                        saved = savedRaw.isEmpty() ? 0.0 : Double.parseDouble(savedRaw);
                        if (target <= 0 || saved < 0) throw new NumberFormatException();
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, R.string.error_amount_invalid, Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (existing != null) {
                        existing.setTitle(title);
                        existing.setTargetAmount(target);
                        existing.setSavedAmount(saved);
                        viewModel.updateSavingsGoal(existing, r -> loadGoals());
                    } else {
                        SavingsGoal goal = new SavingsGoal(title, target, saved, 0L);
                        viewModel.insertSavingsGoal(goal, id -> loadGoals());
                    }
                })
                .setNegativeButton(R.string.dialog_cancel, null);

        if (existing != null) {
            builder.setNeutralButton(R.string.action_delete, (d, w) -> onDeleteGoal(existing));
        }
        builder.show();
    }

    @Override
    public void onAddSavings(SavingsGoal goal) {
        TextInputLayout til = new TextInputLayout(this);
        til.setHint("Amount to add");
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        til.setPadding(pad, pad / 2, pad, 0);

        TextInputEditText et = new TextInputEditText(this);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        et.setSingleLine(true);
        til.addView(et);

        new MaterialAlertDialogBuilder(this)
                .setTitle(goal.getTitle())
                .setMessage(R.string.goal_add_savings)
                .setView(til)
                .setPositiveButton(R.string.dialog_confirm, (d, w) -> {
                    String raw = et.getText() != null ? et.getText().toString().trim() : "";
                    try {
                        double add = Double.parseDouble(raw);
                        if (add <= 0) throw new NumberFormatException();
                        goal.setSavedAmount(goal.getSavedAmount() + add);
                        viewModel.updateSavingsGoal(goal, r -> loadGoals());
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, R.string.error_amount_invalid, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    @Override
    public void onEditGoal(SavingsGoal goal) {
        showAddEditGoalDialog(goal);
    }

    @Override
    public void onDeleteGoal(SavingsGoal goal) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.action_delete)
                .setMessage(getString(R.string.dialog_delete_message, goal.getTitle()))
                .setPositiveButton(R.string.action_delete, (d, w) -> viewModel.deleteSavingsGoal(goal.getId(), r -> loadGoals()))
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }
}
