package com.smartexpense.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import com.smartexpense.models.Category;
import java.util.List;

@Dao
public interface CategoryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertCategory(Category category);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertDefaultCategories(List<Category> categories);

    @Update
    int updateCategory(Category category);

    @Query("DELETE FROM categories WHERE id = :id AND is_default = 0")
    int deleteCategory(long id);

    @Query("SELECT * FROM categories ORDER BY type ASC, name ASC")
    List<Category> getAllCategories();

    @Query("SELECT * FROM categories WHERE type = :type ORDER BY name ASC")
    List<Category> getCategoriesByType(String type);

    @Query("SELECT * FROM categories WHERE name = :name LIMIT 1")
    Category getCategoryByName(String name);

    @Query("SELECT COUNT(*) FROM categories")
    int getCategoryCount();
}
