package com.smartexpense.adapters;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.smartexpense.R;
import com.smartexpense.models.Category;
import java.util.ArrayList;
import java.util.List;

public class CategoryManageAdapter extends RecyclerView.Adapter<CategoryManageAdapter.ViewHolder> {

    public interface OnCategoryActionListener {
        void onDeleteCategory(Category category);
    }

    private final Context context;
    private final OnCategoryActionListener listener;
    private final List<Category> items = new ArrayList<>();

    public CategoryManageAdapter(Context context, OnCategoryActionListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setCategories(List<Category> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_manage_category, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Category cat = items.get(position);
        holder.tvName.setText(cat.getName());
        holder.tvBadge.setText(cat.isDefault()
                ? context.getString(R.string.manage_categories_default)
                : context.getString(R.string.manage_categories_custom));

        int dotColor = Color.parseColor("#10B981");
        try {
            if (cat.getColorHex() != null && !cat.getColorHex().trim().isEmpty()) {
                dotColor = Color.parseColor(cat.getColorHex().trim());
            }
        } catch (IllegalArgumentException ignored) {
        }
        holder.viewColorDot.setBackgroundTintList(ColorStateList.valueOf(dotColor));

        if (cat.isDefault()) {
            holder.btnDelete.setVisibility(View.GONE);
            holder.btnDelete.setOnClickListener(null);
        } else {
            holder.btnDelete.setVisibility(View.VISIBLE);
            holder.btnDelete.setOnClickListener(v -> {
                if (listener != null) listener.onDeleteCategory(cat);
            });
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final View viewColorDot;
        final TextView tvName;
        final TextView tvBadge;
        final ImageButton btnDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            viewColorDot = itemView.findViewById(R.id.view_cat_color_dot);
            tvName = itemView.findViewById(R.id.tv_cat_item_name);
            tvBadge = itemView.findViewById(R.id.tv_cat_item_badge);
            btnDelete = itemView.findViewById(R.id.btn_delete_category);
        }
    }
}
