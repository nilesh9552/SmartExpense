package com.smartexpense.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.smartexpense.R;
import com.smartexpense.models.Expense;
import com.smartexpense.models.HistoryItem;
import com.smartexpense.models.Income;
import com.smartexpense.utils.CategoryStyleHelper;
import com.smartexpense.utils.CurrencyHelper;
import com.smartexpense.utils.DateUtils;
import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter displaying both Expense and Income transactions in History.
 */
public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder> {

    public interface OnHistoryItemClickListener {
        void onExpenseEdit(Expense expense);
        void onExpenseDelete(Expense expense);
        void onIncomeEdit(Income income);
        void onIncomeDelete(Income income);
    }

    private final Context context;
    private final OnHistoryItemClickListener listener;
    private List<HistoryItem> items = new ArrayList<>();

    public HistoryAdapter(Context context, OnHistoryItemClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setItems(List<HistoryItem> items) {
        this.items = items != null ? items : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_expense, parent, false);
        return new HistoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class HistoryViewHolder extends RecyclerView.ViewHolder {

        private final ImageView ivCategoryIcon;
        private final TextView tvTitle;
        private final TextView tvCategoryBadge;
        private final TextView tvPaymentBadge;
        private final TextView tvDate;
        private final TextView tvAmount;
        private final ImageView ivMenu;

        HistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            ivCategoryIcon = itemView.findViewById(R.id.iv_category_icon);
            tvTitle = itemView.findViewById(R.id.tv_expense_title);
            tvCategoryBadge = itemView.findViewById(R.id.tv_category_badge);
            tvPaymentBadge = itemView.findViewById(R.id.tv_payment_badge);
            tvDate = itemView.findViewById(R.id.tv_expense_date);
            tvAmount = itemView.findViewById(R.id.tv_expense_amount);
            ivMenu = itemView.findViewById(R.id.iv_expense_menu);
        }

        void bind(HistoryItem item) {
            boolean isIncome = item.isIncome();
            tvTitle.setText(item.getName());
            tvCategoryBadge.setText(item.getCategory());
            tvPaymentBadge.setText(item.getPaymentMethod());
            tvDate.setText(DateUtils.formatDate(item.getDate()));

            String formattedAmount = (isIncome ? "+ " : "- ") + CurrencyHelper.formatAmount(context, item.getAmount());
            tvAmount.setText(formattedAmount);
            tvAmount.setTextColor(ContextCompat.getColor(
                    context,
                    isIncome ? R.color.status_good : R.color.text_primary
            ));

            CategoryStyleHelper.applyAppearance(context, item.getCategory(), isIncome, ivCategoryIcon, tvCategoryBadge);

            itemView.setOnClickListener(v -> triggerEdit(item));
            ivMenu.setOnClickListener(v -> showPopupMenu(v, item));
        }

        private void triggerEdit(HistoryItem item) {
            if (listener == null) return;
            if (item.isIncome()) {
                listener.onIncomeEdit(item.getIncome());
            } else if (item.getExpense() != null) {
                listener.onExpenseEdit(item.getExpense());
            }
        }

        private void triggerDelete(HistoryItem item) {
            if (listener == null) return;
            if (item.isIncome()) {
                listener.onIncomeDelete(item.getIncome());
            } else if (item.getExpense() != null) {
                listener.onExpenseDelete(item.getExpense());
            }
        }

        private void showPopupMenu(View view, HistoryItem item) {
            PopupMenu popup = new PopupMenu(context, view);
            popup.getMenu().add(0, 1, 0, R.string.action_edit);
            popup.getMenu().add(0, 2, 1, R.string.action_delete);

            popup.setOnMenuItemClickListener(menuItem -> {
                if (menuItem.getItemId() == 1) {
                    triggerEdit(item);
                    return true;
                } else if (menuItem.getItemId() == 2) {
                    triggerDelete(item);
                    return true;
                }
                return false;
            });
            popup.show();
        }
    }
}
