package com.expensetracker.data.dao;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.expensetracker.data.entity.Budget;
import com.expensetracker.data.model.BudgetWithSpent;

import java.util.List;

@Dao
public interface BudgetDao {

    /** Replaces the existing limit for the same user, category and month (unique index). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long upsert(Budget budget);

    @Query("DELETE FROM budgets WHERE userId = :userId AND categoryId = :categoryId "
            + "AND yearMonth = :yearMonth")
    int delete(long userId, long categoryId, String yearMonth);

    @Nullable
    @Query("SELECT limitAmount FROM budgets WHERE userId = :userId AND categoryId = :categoryId "
            + "AND yearMonth = :yearMonth")
    Double limitFor(long userId, long categoryId, String yearMonth);

    /**
     * Copies limits from one month to another for categories that have none there yet. Limits
     * already set are left alone.
     */
    @Query("INSERT OR IGNORE INTO budgets (userId, categoryId, yearMonth, limitAmount) "
            + "SELECT userId, categoryId, :toMonth, limitAmount FROM budgets "
            + "WHERE userId = :userId AND yearMonth = :fromMonth")
    void copyLimits(long userId, String fromMonth, String toMonth);

    @Query("SELECT COUNT(*) FROM budgets WHERE userId = :userId AND yearMonth = :yearMonth")
    int countForMonth(long userId, String yearMonth);

    /** One row per expense category with its limit (0 if unset) and spending in the month. */
    @Query("SELECT c.id AS categoryId, c.name AS categoryName, c.iconKey AS iconKey, "
            + "COALESCE(b.limitAmount, 0) AS limitAmount, "
            + "COALESCE((SELECT SUM(t.amount) FROM transactions t WHERE t.categoryId = c.id "
            + "AND t.type = 'EXPENSE' AND t.date BETWEEN :start AND :end), 0) AS spent "
            + "FROM categories c LEFT JOIN budgets b ON b.categoryId = c.id "
            + "AND b.yearMonth = :yearMonth AND b.userId = c.userId "
            + "WHERE c.userId = :userId AND c.type = 'EXPENSE' "
            + "ORDER BY c.name COLLATE NOCASE")
    LiveData<List<BudgetWithSpent>> observeForMonth(
            long userId, String yearMonth, long start, long end);
}
