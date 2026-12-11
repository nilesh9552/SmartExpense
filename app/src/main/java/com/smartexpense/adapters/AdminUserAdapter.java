package com.smartexpense.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.smartexpense.R;
import com.smartexpense.models.UserProfile;
import com.smartexpense.utils.CurrencyHelper;
import java.util.ArrayList;
import java.util.List;

public class AdminUserAdapter extends RecyclerView.Adapter<AdminUserAdapter.UserViewHolder> {

    public interface OnUserClickListener {
        void onUserClick(UserProfile user);
    }

    private final Context context;
    private final OnUserClickListener listener;
    private List<UserProfile> users = new ArrayList<>();

    public AdminUserAdapter(Context context, OnUserClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setUsers(List<UserProfile> users) {
        this.users = users != null ? users : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_admin_user, parent, false);
        return new UserViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        holder.bind(users.get(position));
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    class UserViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvName;
        private final TextView tvEmail;
        private final TextView tvStatus;
        private final TextView tvOccupation;
        private final TextView tvBudget;

        UserViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_admin_user_name);
            tvEmail = itemView.findViewById(R.id.tv_admin_user_email);
            tvStatus = itemView.findViewById(R.id.tv_admin_user_status);
            tvOccupation = itemView.findViewById(R.id.tv_admin_user_occupation);
            tvBudget = itemView.findViewById(R.id.tv_admin_user_budget);
        }

        void bind(UserProfile user) {
            tvName.setText(user.getFullName() != null && !user.getFullName().isEmpty()
                    ? user.getFullName() : "Unnamed User");
            tvEmail.setText(user.getEmail() != null ? user.getEmail() : "");
            tvOccupation.setText(user.getOccupation() != null ? user.getOccupation() : "Other");
            tvBudget.setText("Budget: " + CurrencyHelper.formatAmount(context, user.getMonthlyBudget()));

            if (user.isDisabled()) {
                tvStatus.setText("Disabled");
                tvStatus.setTextColor(ContextCompat.getColor(context, R.color.status_danger));
            } else {
                tvStatus.setText("Active");
                tvStatus.setTextColor(ContextCompat.getColor(context, R.color.status_good));
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onUserClick(user);
            });
        }
    }
}
