package com.smartexpense.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.smartexpense.R;
import com.smartexpense.models.Expense;
import com.smartexpense.utils.CurrencyHelper;
import com.smartexpense.utils.DateUtils;
import java.util.ArrayList;
import java.util.List;

public class AdminExpenseAdapter extends RecyclerView.Adapter<AdminExpenseAdapter.ViewHolder> {

    private final Context context;
    private List<Expense> expenses = new ArrayList<>();

    public AdminExpenseAdapter(Context context) {
        this.context = context;
    }

    public void setExpenses(List<Expense> expenses) {
        this.expenses = expenses != null ? expenses : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_admin_expense, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(expenses.get(position));
    }

    @Override
    public int getItemCount() {
        return expenses.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvTitle;
        private final TextView tvCategory;
        private final TextView tvDate;
        private final TextView tvDescription;
        private final TextView tvAmount;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_admin_exp_title);
            tvCategory = itemView.findViewById(R.id.tv_admin_exp_category);
            tvDate = itemView.findViewById(R.id.tv_admin_exp_date);
            tvDescription = itemView.findViewById(R.id.tv_admin_exp_description);
            tvAmount = itemView.findViewById(R.id.tv_admin_exp_amount);
        }

        void bind(Expense expense) {
            tvTitle.setText(expense.getName());
            tvCategory.setText(expense.getCategory() != null ? expense.getCategory() : "Other");
            tvDate.setText(DateUtils.formatSimpleDate(expense.getDate()));
            tvAmount.setText(CurrencyHelper.formatAmount(context, expense.getAmount()));

            String desc = expense.getNotes();
            if (desc != null && !desc.trim().isEmpty()) {
                tvDescription.setText(desc.trim());
                tvDescription.setVisibility(View.VISIBLE);
            } else {
                tvDescription.setVisibility(View.GONE);
            }
        }
    }
}
