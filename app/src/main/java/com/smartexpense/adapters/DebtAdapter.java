package com.smartexpense.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.smartexpense.R;
import com.smartexpense.models.DebtRecord;
import com.smartexpense.utils.CurrencyHelper;
import com.smartexpense.utils.DateUtils;
import java.util.ArrayList;
import java.util.List;

public class DebtAdapter extends RecyclerView.Adapter<DebtAdapter.DebtViewHolder> {

    public interface OnDebtActionListener {
        void onEditDebt(DebtRecord record);
        void onToggleSettled(DebtRecord record);
        void onDeleteDebt(DebtRecord record);
    }

    private final Context context;
    private final OnDebtActionListener listener;
    private List<DebtRecord> items = new ArrayList<>();

    public DebtAdapter(Context context, OnDebtActionListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setItems(List<DebtRecord> items) {
        this.items = items != null ? items : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public DebtViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_debt_record, parent, false);
        return new DebtViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DebtViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class DebtViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvPerson;
        private final TextView tvBadge;
        private final TextView tvMeta;
        private final TextView tvAmount;
        private final MaterialButton btnSettle;

        DebtViewHolder(@NonNull View itemView) {
            super(itemView);
            tvPerson = itemView.findViewById(R.id.tv_debt_person);
            tvBadge = itemView.findViewById(R.id.tv_debt_badge);
            tvMeta = itemView.findViewById(R.id.tv_debt_meta);
            tvAmount = itemView.findViewById(R.id.tv_debt_amount);
            btnSettle = itemView.findViewById(R.id.btn_debt_settle);
        }

        void bind(DebtRecord record) {
            boolean lend = record.isLend();
            tvPerson.setText(record.getPersonName());
            tvBadge.setText(lend ? R.string.udhar_badge_receive : R.string.udhar_badge_pay);
            int accentColor = ContextCompat.getColor(
                    context,
                    record.isSettled() ? R.color.text_muted : (lend ? R.color.status_good : R.color.status_danger)
            );
            tvBadge.setTextColor(accentColor);
            tvAmount.setTextColor(accentColor);
            tvAmount.setText((lend ? "+ " : "- ") + CurrencyHelper.formatAmount(context, record.getAmount()));

            String dateStr = DateUtils.formatSimpleDate(record.getCreatedAt());
            String note = record.getNote() != null ? record.getNote().trim() : "";
            String meta = note.isEmpty() ? dateStr : (dateStr + " • " + note);
            if (record.isSettled()) {
                meta = context.getString(R.string.udhar_settled) + " • " + meta;
            }
            tvMeta.setText(meta);

            btnSettle.setText(record.isSettled() ? R.string.udhar_reopen : R.string.udhar_mark_settled);
            btnSettle.setOnClickListener(v -> {
                if (listener != null) listener.onToggleSettled(record);
            });
            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onEditDebt(record);
            });
            itemView.setOnLongClickListener(v -> {
                if (listener != null) listener.onDeleteDebt(record);
                return true;
            });
        }
    }
}
