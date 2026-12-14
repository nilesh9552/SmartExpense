package com.smartexpense.activities;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.smartexpense.R;
import com.smartexpense.adapters.CategoryManageAdapter;
import com.smartexpense.models.Category;
import com.smartexpense.utils.AuthGuard;
import com.smartexpense.viewmodels.ExpenseViewModel;
import com.smartexpense.viewmodels.ExpenseViewModelFactory;
import java.util.ArrayList;
import java.util.List;

/**
 * Allows users to view default categories and create/delete custom Expense or Income categories.
 */
public class ManageCategoriesActivity extends AppCompatActivity implements CategoryManageAdapter.OnCategoryActionListener {

    private ExpenseViewModel viewModel;
    private CategoryManageAdapter adapter;
    private LinearLayout layoutEmpty;
    private RecyclerView rvCategories;

    private String currentType = Category.TYPE_EXPENSE;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AuthGuard.requireAuthenticatedUser(this)) return;
        setContentView(R.layout.activity_manage_categories);

        viewModel = new ViewModelProvider(this, new ExpenseViewModelFactory(getApplication()))
                .get(ExpenseViewModel.class);

        MaterialToolbar toolbar = findViewById(R.id.toolbar_manage_categories);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        toolbar.setNavigationOnClickListener(v -> finish());

        ChipGroup chipGroupType = findViewById(R.id.chip_group_cat_type);
        rvCategories = findViewById(R.id.rv_manage_categories);
        layoutEmpty = findViewById(R.id.layout_empty_categories);
        FloatingActionButton fab = findViewById(R.id.fab_add_category);

        adapter = new CategoryManageAdapter(this, this);
        rvCategories.setLayoutManager(new LinearLayoutManager(this));
        rvCategories.setAdapter(adapter);

        chipGroupType.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                currentType = checkedIds.get(0) == R.id.chip_cat_type_income
                        ? Category.TYPE_INCOME
                        : Category.TYPE_EXPENSE;
                loadCategories();
            }
        });

        fab.setOnClickListener(v -> showAddCategoryDialog());
        loadCategories();
    }

    private void loadCategories() {
        viewModel.getCategories(currentType, list -> {
            List<Category> items = list != null ? list : new ArrayList<>();
            adapter.setCategories(items);
            boolean empty = items.isEmpty();
            layoutEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
            rvCategories.setVisibility(empty ? View.GONE : View.VISIBLE);
        });
    }

    private void showAddCategoryDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_category, null);
        TextInputEditText etName = view.findViewById(R.id.et_category_name);
        ChipGroup chipColors = view.findViewById(R.id.chip_group_category_color);

        String title = Category.TYPE_INCOME.equals(currentType)
                ? getString(R.string.manage_categories_add_income)
                : getString(R.string.manage_categories_add_expense);

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setView(view)
                .setPositiveButton(R.string.action_save, (d, w) -> {
                    String name = etName.getText() != null ? etName.getText().toString().trim() : "";
                    if (TextUtils.isEmpty(name)) {
                        Toast.makeText(this, R.string.manage_categories_error_name, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String colorHex = "#10B981";
                    int checkedId = chipColors.getCheckedChipId();
                    if (checkedId != View.NO_ID) {
                        Chip c = chipColors.findViewById(checkedId);
                        if (c != null && c.getTag() != null) {
                            colorHex = c.getTag().toString();
                        }
                    }

                    Category category = new Category(name, currentType, colorHex, "ic_category", false);
                    viewModel.insertCategory(category, id -> {
                        if (id != null && id > 0) {
                            Toast.makeText(this, R.string.manage_categories_added, Toast.LENGTH_SHORT).show();
                            loadCategories();
                        } else {
                            Toast.makeText(this, R.string.manage_categories_duplicate, Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    @Override
    public void onDeleteCategory(Category category) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.manage_categories_delete_title)
                .setMessage(getString(R.string.manage_categories_delete_confirm, category.getName()))
                .setPositiveButton(R.string.action_delete, (d, w) ->
                        viewModel.deleteCategory(category.getId(), count -> loadCategories()))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }
}
