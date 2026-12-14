package com.expensetracker.data.dao;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.expensetracker.data.entity.Transaction;
import com.expensetracker.data.model.CategoryTotal;
import com.expensetracker.data.model.DayTypeTotal;
import com.expensetracker.data.model.TransactionWithCategory;
import com.expensetracker.data.model.TypeTotal;

import java.util.List;

/** All aggregation happens in SQL; the UI never sums rows itself. Ranges are inclusive millis. */
@Dao
public interface TransactionDao {

    @Insert
    long insert(Transaction transaction);

    @Update
    int update(Transaction transaction);

    @Delete
    int delete(Transaction transaction);

    @Nullable
    @Query("SELECT * FROM transactions WHERE id = :id AND userId = :userId")
    Transaction findById(long userId, long id);

    /** Newest first. A {@code categoryId} of 0 means every category of the type. */
    @Query("SELECT t.*, c.name AS categoryName, c.colorHex AS categoryColor "
            + "FROM transactions t JOIN categories c ON c.id = t.categoryId "
            + "WHERE t.userId = :userId AND t.type = :type "
            + "AND t.date BETWEEN :start AND :end "
            + "AND (:categoryId = 0 OR t.categoryId = :categoryId) "
            + "ORDER BY t.date DESC, t.id DESC")
    LiveData<List<TransactionWithCategory>> observeByPeriod(
            long userId, long start, long end, String type, long categoryId);

    @Query("SELECT t.*, c.name AS categoryName, c.colorHex AS categoryColor "
            + "FROM transactions t JOIN categories c ON c.id = t.categoryId "
            + "WHERE t.userId = :userId AND t.date BETWEEN :start AND :end "
            + "ORDER BY t.date DESC, t.id DESC LIMIT :limit")
    LiveData<List<TransactionWithCategory>> observeRecent(
            long userId, long start, long end, int limit);

    @Query("SELECT type, SUM(amount) AS total FROM transactions "
            + "WHERE userId = :userId AND date BETWEEN :start AND :end GROUP BY type")
    LiveData<List<TypeTotal>> observeTotals(long userId, long start, long end);

    /** Every expense category, including those with no spending (total 0), biggest first. */
    @Query("SELECT c.id AS categoryId, c.name AS name, c.colorHex AS colorHex, "
            + "COALESCE(SUM(t.amount), 0) AS total "
            + "FROM categories c LEFT JOIN transactions t ON t.categoryId = c.id "
            + "AND t.type = 'EXPENSE' AND t.date BETWEEN :start AND :end "
            + "WHERE c.userId = :userId AND c.type = 'EXPENSE' "
            + "GROUP BY c.id ORDER BY total DESC, c.name COLLATE NOCASE")
    LiveData<List<CategoryTotal>> observeExpenseByCategory(long userId, long start, long end);

    @Query("SELECT CAST(strftime('%d', date / 1000, 'unixepoch', 'localtime') AS INTEGER) AS day, "
            + "type, SUM(amount) AS total FROM transactions "
            + "WHERE userId = :userId AND date BETWEEN :start AND :end GROUP BY day, type")
    LiveData<List<DayTypeTotal>> observeDaily(long userId, long start, long end);

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions "
            + "WHERE userId = :userId AND categoryId = :categoryId AND type = 'EXPENSE' "
            + "AND date BETWEEN :start AND :end")
    double expenseSum(long userId, long categoryId, long start, long end);

    @Query("SELECT COUNT(*) FROM transactions WHERE userId = :userId")
    int countForUser(long userId);

    /** Moves every transaction of one category to another (used when a category is deleted). */
    @Query("UPDATE transactions SET categoryId = :toCategoryId WHERE categoryId = :fromCategoryId")
    int reassignCategory(long fromCategoryId, long toCategoryId);
}
