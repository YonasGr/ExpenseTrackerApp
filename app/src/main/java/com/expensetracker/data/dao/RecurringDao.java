package com.expensetracker.data.dao;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.expensetracker.data.entity.RecurringRule;
import com.expensetracker.data.model.RecurringWithCategory;

import java.util.List;

@Dao
public interface RecurringDao {

    @Insert
    long insert(RecurringRule rule);

    @Update
    int update(RecurringRule rule);

    @Nullable
    @Query("SELECT * FROM recurring_rules WHERE id = :id AND userId = :userId")
    RecurringRule findById(long userId, long id);

    /** Active rules with at least one occurrence on or before {@code today}. */
    @Query("SELECT * FROM recurring_rules "
            + "WHERE userId = :userId AND active = 1 AND nextDate <= :today ORDER BY nextDate")
    List<RecurringRule> due(long userId, long today);

    /** Active rules first, soonest first. */
    @Query("SELECT r.*, c.name AS categoryName, c.iconKey AS categoryIcon "
            + "FROM recurring_rules r JOIN categories c ON c.id = r.categoryId "
            + "WHERE r.userId = :userId ORDER BY r.active DESC, r.nextDate, r.id")
    LiveData<List<RecurringWithCategory>> observeAll(long userId);

    @Query("DELETE FROM recurring_rules WHERE id = :id AND userId = :userId")
    int delete(long userId, long id);

    @Query("SELECT COUNT(*) FROM recurring_rules WHERE userId = :userId")
    int countForUser(long userId);

    /** Moves every rule of one category to another, together with its transactions. */
    @Query("UPDATE recurring_rules SET categoryId = :toCategoryId "
            + "WHERE categoryId = :fromCategoryId")
    int reassignCategory(long fromCategoryId, long toCategoryId);
}
