package com.expensetracker.data.dao;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import com.expensetracker.data.entity.Category;

import java.util.List;

@Dao
public interface CategoryDao {

    @Insert
    long insertCategory(Category category);

    @Insert
    void insertAll(List<Category> categories);

    @Nullable
    @Query("SELECT * FROM categories WHERE id = :id")
    Category findById(long id);

    @Query("SELECT * FROM categories WHERE userId = :userId AND type = :type "
            + "ORDER BY isDefault DESC, name COLLATE NOCASE")
    LiveData<List<Category>> observeByType(long userId, String type);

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

    @Query("UPDATE categories SET name = :name WHERE id = :id")
    int rename(long id, String name);

    @Delete
    int delete(Category category);
}
