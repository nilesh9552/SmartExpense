package com.smartexpense.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import com.smartexpense.models.CategoryBudget;
import java.util.List;

@Dao
public interface CategoryBudgetDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long setCategoryBudget(CategoryBudget budget);

    @Update
    int updateCategoryBudget(CategoryBudget budget);

    @Query("SELECT * FROM category_budgets ORDER BY category ASC")
    List<CategoryBudget> getAllCategoryBudgets();

    @Query("SELECT * FROM category_budgets WHERE category = :category LIMIT 1")
    CategoryBudget getCategoryBudget(String category);

    @Query("DELETE FROM category_budgets WHERE category = :category")
    int deleteCategoryBudget(String category);

    @Query("DELETE FROM category_budgets")
    void deleteAllBudgets();
}
