package com.expensetracker.data.dao;

import androidx.room.Dao;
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

    @Query("SELECT COUNT(*) FROM categories WHERE userId = :userId")
    int countForUser(long userId);
}
