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
import com.expensetracker.data.model.TransactionExport;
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

    /**
     * Newest first. A {@code categoryId} of 0 means every category, an empty {@code type} means
     * both types.
     */
    @Query("SELECT t.*, c.name AS categoryName, c.iconKey AS categoryIcon "
            + "FROM transactions t JOIN categories c ON c.id = t.categoryId "
            + "WHERE t.userId = :userId AND (:type = '' OR t.type = :type) "
            + "AND t.date BETWEEN :start AND :end "
            + "AND (:categoryId = 0 OR t.categoryId = :categoryId) "
            + "ORDER BY t.date DESC, t.id DESC")
    LiveData<List<TransactionWithCategory>> observeByPeriod(
            long userId, long start, long end, String type, long categoryId);

    /**
     * Every month's transactions whose note or category matches a LIKE {@code pattern}, or whose
     * amount such as 1250.50 matches {@code amountPattern}; a backslash escapes wildcards. Other
     * filters work as in {@link #observeByPeriod}.
     */
    @Query("SELECT t.*, c.name AS categoryName, c.iconKey AS categoryIcon "
            + "FROM transactions t JOIN categories c ON c.id = t.categoryId "
            + "WHERE t.userId = :userId AND (:type = '' OR t.type = :type) "
            + "AND (:categoryId = 0 OR t.categoryId = :categoryId) "
            + "AND (t.note LIKE :pattern ESCAPE '\\' OR c.name LIKE :pattern ESCAPE '\\' "
            + "OR PRINTF('%.2f', t.amount) LIKE :amountPattern ESCAPE '\\') "
            + "ORDER BY t.date DESC, t.id DESC")
    LiveData<List<TransactionWithCategory>> observeMatching(
            long userId, String pattern, String amountPattern, String type, long categoryId);

    @Query("SELECT t.*, c.name AS categoryName, c.iconKey AS categoryIcon "
            + "FROM transactions t JOIN categories c ON c.id = t.categoryId "
            + "WHERE t.userId = :userId AND t.date BETWEEN :start AND :end "
            + "ORDER BY t.date DESC, t.id DESC LIMIT :limit")
    LiveData<List<TransactionWithCategory>> observeRecent(
            long userId, long start, long end, int limit);

    @Query("SELECT type, SUM(amount) AS total FROM transactions "
            + "WHERE userId = :userId AND date BETWEEN :start AND :end" + com.expensetracker.data.CategoryFamilies.COUNTED + "GROUP BY type")
    LiveData<List<TypeTotal>> observeTotals(long userId, long start, long end);

    /** Every expense category, including those with no spending (total 0), biggest first. */
    @Query("SELECT c.id AS categoryId, c.name AS name, "
            + "COALESCE(SUM(t.amount), 0) AS total "
            + "FROM categories c LEFT JOIN transactions t ON t.categoryId = c.id "
            + "AND t.type = 'EXPENSE' AND t.date BETWEEN :start AND :end "
            + "WHERE c.userId = :userId AND c.type = 'EXPENSE' AND c.name NOT IN "
            + com.expensetracker.data.CategoryFamilies.NEUTRAL + " "
            + "GROUP BY c.id ORDER BY total DESC, c.name COLLATE NOCASE")
    LiveData<List<CategoryTotal>> observeExpenseByCategory(long userId, long start, long end);

    @Query("SELECT CAST(strftime('%d', date / 1000, 'unixepoch', 'localtime') AS INTEGER) AS day, "
            + "type, SUM(amount) AS total FROM transactions "
            + "WHERE userId = :userId AND date BETWEEN :start AND :end" + com.expensetracker.data.CategoryFamilies.COUNTED + "GROUP BY day, type")
    LiveData<List<DayTypeTotal>> observeDaily(long userId, long start, long end);

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions "
            + "WHERE userId = :userId AND type = 'EXPENSE' AND date BETWEEN :start AND :end" + com.expensetracker.data.CategoryFamilies.COUNTED)
    LiveData<Double> observeExpenseTotal(long userId, long start, long end);

    /** Oldest first, for the exported file. */
    @Query("SELECT t.date AS date, t.type AS type, c.name AS category, t.amount AS amount, "
            + "t.note AS note FROM transactions t JOIN categories c ON c.id = t.categoryId "
            + "WHERE t.userId = :userId AND t.date BETWEEN :start AND :end ORDER BY t.date, t.id")
    List<TransactionExport> exportRows(long userId, long start, long end);

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions "
            + "WHERE userId = :userId AND categoryId = :categoryId AND type = 'EXPENSE' "
            + "AND date BETWEEN :start AND :end")
    double expenseSum(long userId, long categoryId, long start, long end);

    @Query("SELECT COUNT(*) FROM transactions WHERE userId = :userId")
    int countForUser(long userId);

    /** Moves every transaction of one category to another (used when a category is deleted). */
    @Query("UPDATE transactions SET categoryId = :toCategoryId WHERE categoryId = :fromCategoryId")
    int reassignCategory(long fromCategoryId, long toCategoryId);

    @Query("SELECT COUNT(*) FROM transactions WHERE userId = :userId AND smsRef = :ref")
    int countBySmsRef(long userId, String ref);

    @Query("SELECT * FROM transactions WHERE userId = :userId AND smsRef IS NOT NULL "
            + "AND smsRef NOT LIKE '%:manual:%' ORDER BY date DESC")
    java.util.List<Transaction> smsImports(long userId);

    /** Imported entries still filed under the fallback category, newest first. */
    @Query("SELECT t.* FROM transactions t JOIN categories c ON c.id = t.categoryId "
            + "WHERE t.userId = :userId AND t.smsRef IS NOT NULL AND c.isDefault = 1 "
            + "AND t.smsRef NOT LIKE '%:manual:%' "
            + "AND c.name = 'Other' ORDER BY t.date DESC")
    java.util.List<Transaction> unsortedImports(long userId);

    /** The category last used for imported entries with this note, or null. */
    @Query("SELECT categoryId FROM transactions WHERE userId = :userId AND type = :type "
            + "AND note = :note AND smsRef IS NOT NULL "
            + "AND smsRef NOT LIKE '%:manual:%' ORDER BY date DESC, id DESC LIMIT 1")
    Long lastSmsCategory(long userId, String type, String note);
}
