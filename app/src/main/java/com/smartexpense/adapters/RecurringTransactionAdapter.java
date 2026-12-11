package com.smartexpense.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.smartexpense.R;
import com.smartexpense.models.RecurringTransaction;
import com.smartexpense.utils.CurrencyHelper;
import com.smartexpense.utils.DateUtils;
import java.util.ArrayList;
import java.util.List;

public class RecurringTransactionAdapter extends RecyclerView.Adapter<RecurringTransactionAdapter.ViewHolder> {

    public interface OnRecurringClickListener {
        void onDeleteRecurring(RecurringTransaction item);
    }

    private final Context context;
    private final OnRecurringClickListener listener;
    private List<RecurringTransaction> items = new ArrayList<>();

    public RecurringTransactionAdapter(Context context, OnRecurringClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setItems(List<RecurringTransaction> newItems) {
        this.items = newItems != null ? newItems : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recurring_transaction, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        RecurringTransaction item = items.get(position);
        holder.tvName.setText(item.getName());
        holder.tvFrequency.setText(item.getFrequency());

        String meta = "Next: " + DateUtils.formatDate(item.getNextOccurrence()) + " • " + item.getCategory() + " (" + item.getType() + ")";
        holder.tvMeta.setText(meta);

        String prefix = "INCOME".equalsIgnoreCase(item.getType()) ? "+ " : "- ";
        holder.tvAmount.setText(prefix + CurrencyHelper.formatAmount(context, item.getAmount()));
        int color = "INCOME".equalsIgnoreCase(item.getType()) ? R.color.status_good : R.color.text_primary;
        holder.tvAmount.setTextColor(ContextCompat.getColor(context, color));

        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) listener.onDeleteRecurring(item);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvFrequency, tvMeta, tvAmount;
        ImageView btnDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_recurring_name);
            tvFrequency = itemView.findViewById(R.id.tv_recurring_frequency_badge);
            tvMeta = itemView.findViewById(R.id.tv_recurring_meta);
            tvAmount = itemView.findViewById(R.id.tv_recurring_amount);
            btnDelete = itemView.findViewById(R.id.btn_delete_recurring);
        }
    }
}
