package com.expensetracker.data.dao;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import com.expensetracker.data.entity.Category;
import com.expensetracker.data.model.CategoryUsage;

import java.util.List;

@Dao
public interface CategoryDao {
    @androidx.room.Query("SELECT * FROM categories WHERE userId = :userId AND type = :type ORDER BY name")
    java.util.List<com.expensetracker.data.entity.Category> categoriesForPayees(long userId, String type);


    @Insert
    long insertCategory(Category category);

    @Insert
    void insertAll(List<Category> categories);

    @Nullable
    @Query("SELECT * FROM categories WHERE id = :id")
    Category findById(long id);

    @Query("SELECT * FROM categories WHERE userId = :userId AND type = :type AND name != 'Other' "
            + "ORDER BY name COLLATE NOCASE")
    List<Category> listForReview(long userId, String type);

    @Query("SELECT * FROM categories WHERE userId = :userId AND type = :type "
            + "ORDER BY isDefault DESC, name COLLATE NOCASE")
    LiveData<List<Category>> observeByType(long userId, String type);

    /** Income and expense categories together, expenses first. */
    @Query("SELECT * FROM categories WHERE userId = :userId "
            + "ORDER BY type, isDefault DESC, name COLLATE NOCASE")
    LiveData<List<Category>> observeAll(long userId);

    /** Categories of a type with how much they are used, over all time. */
    @Query("SELECT c.*, COUNT(t.id) AS entryCount, COALESCE(SUM(t.amount), 0) AS total "
            + "FROM categories c LEFT JOIN transactions t ON t.categoryId = c.id "
            + "WHERE c.userId = :userId AND c.type = :type "
            + "GROUP BY c.id ORDER BY c.isDefault DESC, c.name COLLATE NOCASE")
    LiveData<List<CategoryUsage>> observeUsage(long userId, String type);

    @Nullable
    @Query("SELECT * FROM categories WHERE userId = :userId AND type = :type "
            + "AND name = :name COLLATE NOCASE LIMIT 1")
    Category findByName(long userId, String type, String name);

    /** The undeletable fallback that receives transactions of a deleted category. */
    @Nullable
    @Query("SELECT * FROM categories WHERE userId = :userId AND type = :type "
            + "AND isDefault = 1 AND name = 'Other'")
    Category findOther(long userId, String type);

    @Query("SELECT COUNT(*) FROM categories WHERE userId = :userId AND isDefault = 0")
    int countCustom(long userId);

    @Query("SELECT COUNT(*) FROM categories WHERE userId = :userId")
    int countForUser(long userId);

    @Query("UPDATE categories SET name = :name, iconKey = :iconKey WHERE id = :id")
    int edit(long id, String name, String iconKey);

    @Delete
    int delete(Category category);
}
