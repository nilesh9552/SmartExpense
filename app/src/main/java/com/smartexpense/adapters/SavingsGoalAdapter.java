package com.smartexpense.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.smartexpense.R;
import com.smartexpense.models.SavingsGoal;
import com.smartexpense.utils.CurrencyHelper;
import java.util.ArrayList;
import java.util.List;

public class SavingsGoalAdapter extends RecyclerView.Adapter<SavingsGoalAdapter.GoalViewHolder> {

    public interface OnGoalActionListener {
        void onAddSavings(SavingsGoal goal);
        void onEditGoal(SavingsGoal goal);
        void onDeleteGoal(SavingsGoal goal);
    }

    private final Context context;
    private final OnGoalActionListener listener;
    private List<SavingsGoal> items = new ArrayList<>();

    public SavingsGoalAdapter(Context context, OnGoalActionListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setItems(List<SavingsGoal> items) {
        this.items = items != null ? items : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public GoalViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_savings_goal, parent, false);
        return new GoalViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GoalViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class GoalViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvTitle;
        private final TextView tvPct;
        private final ProgressBar pbProgress;
        private final TextView tvAmounts;
        private final TextView tvRemaining;
        private final MaterialButton btnAddMoney;

        GoalViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_goal_title);
            tvPct = itemView.findViewById(R.id.tv_goal_pct);
            pbProgress = itemView.findViewById(R.id.pb_goal_progress);
            tvAmounts = itemView.findViewById(R.id.tv_goal_amounts);
            tvRemaining = itemView.findViewById(R.id.tv_goal_remaining);
            btnAddMoney = itemView.findViewById(R.id.btn_goal_add_money);
        }

        void bind(SavingsGoal goal) {
            int pct = goal.getProgressPercentage();
            tvTitle.setText(goal.getTitle());
            tvPct.setText(pct + "%");
            tvPct.setTextColor(ContextCompat.getColor(
                    context,
                    goal.isCompleted() ? R.color.status_good : R.color.primary
            ));
            pbProgress.setProgress(pct);

            String savedStr = CurrencyHelper.formatAmount(context, goal.getSavedAmount());
            String targetStr = CurrencyHelper.formatAmount(context, goal.getTargetAmount());
            tvAmounts.setText(savedStr + " / " + targetStr);

            if (goal.isCompleted()) {
                tvRemaining.setText(R.string.goal_completed);
                tvRemaining.setTextColor(ContextCompat.getColor(context, R.color.status_good));
            } else {
                tvRemaining.setText(CurrencyHelper.formatAmount(context, goal.getRemainingAmount()) + " remaining");
                tvRemaining.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
            }

            btnAddMoney.setOnClickListener(v -> {
                if (listener != null) listener.onAddSavings(goal);
            });
            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onEditGoal(goal);
            });
            itemView.setOnLongClickListener(v -> {
                if (listener != null) listener.onDeleteGoal(goal);
                return true;
            });
        }
    }
}
