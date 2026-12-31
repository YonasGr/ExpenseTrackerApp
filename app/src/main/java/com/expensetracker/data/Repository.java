package com.expensetracker.data;

import android.database.sqlite.SQLiteConstraintException;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.expensetracker.auth.AuthResult;
import com.expensetracker.auth.AuthValidator;
import com.expensetracker.auth.PasswordHasher;
import com.expensetracker.budget.BudgetMath;
import com.expensetracker.budget.CategoryRules;
import com.expensetracker.data.entity.Budget;
import com.expensetracker.data.entity.Category;
import com.expensetracker.data.entity.Transaction;
import com.expensetracker.data.entity.User;
import com.expensetracker.data.model.BudgetWarning;
import com.expensetracker.data.model.BudgetWithSpent;
import com.expensetracker.data.model.CategoryTotal;
import com.expensetracker.data.model.CategoryUsage;
import com.expensetracker.data.model.DayTypeTotal;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.TransactionExport;
import com.expensetracker.data.model.TransactionWithCategory;
import com.expensetracker.data.model.TypeTotal;
import com.expensetracker.ui.MonthPeriod;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;

/**
 * The only door to the database for the rest of the app. Methods that return an
 * {@link AuthResult} or a plain value block (hashing and disk I/O): call them from a background
 * thread. Methods that return {@link LiveData} are safe on the main thread.
 */
public class Repository {

    /** Used to spend the same hashing time when the email is unknown, so timing reveals nothing. */
    private static final String DUMMY_SALT = "00000000000000000000000000000000";

    private final AppDatabase db;

    /** Answers with the category name the person saved for a payee in this text, or null. */
    public interface PayeeLookup {
        String categoryName(long userId, String type, String text);
    }

    private PayeeLookup payeeLookup = (userId, type, text) -> null;

    public void setPayeeLookup(PayeeLookup lookup) {
        payeeLookup = lookup;
    }

    public Repository(AppDatabase db) {
        this.db = db;
    }

    // ---- Accounts ----

    /** Creates the account and its default categories atomically (FR-1.1, FR-4.1). */
    /** Gives an existing account the categories added since it was created. */
    public void addNewDefaultCategories(long userId) {
        for (Category c : DefaultCategories.forUser(userId)) {
            if (db.categoryDao().findByName(userId, c.type, c.name) == null) {
                db.categoryDao().insertCategory(c);
            }
        }
    }

    public AuthResult register(String fullName, String email, String password) {
        String normalizedEmail = AuthValidator.normalizeEmail(email);
        if (db.userDao().findByEmail(normalizedEmail) != null) {
            return AuthResult.failure(AuthResult.Status.EMAIL_TAKEN);
        }

        String salt = PasswordHasher.generateSalt();
        User user = new User();
        user.fullName = fullName.trim();
        user.email = normalizedEmail;
        user.passwordSalt = salt;
        user.passwordHash = PasswordHasher.hash(password, salt);
        user.createdAt = System.currentTimeMillis();

        try {
            Long userId = db.runInTransaction(() -> {
                long id = db.userDao().insertUser(user);
                db.categoryDao().insertAll(DefaultCategories.forUser(id));
                return id;
            });
            return AuthResult.ok(userId);
        } catch (SQLiteConstraintException raceOnUniqueEmail) {
            return AuthResult.failure(AuthResult.Status.EMAIL_TAKEN);
        }
    }

    public AuthResult signIn(String email, String password) {
        User user = db.userDao().findByEmail(AuthValidator.normalizeEmail(email));
        if (user == null) {
            PasswordHasher.hash(password, DUMMY_SALT);
            return AuthResult.failure(AuthResult.Status.INVALID_CREDENTIALS);
        }
        if (!PasswordHasher.verify(password, user.passwordSalt, user.passwordHash)) {
            return AuthResult.failure(AuthResult.Status.INVALID_CREDENTIALS);
        }
        return AuthResult.ok(user.id);
    }

    public AuthResult updateProfile(long userId, String fullName, String email) {
        try {
            int rows = db.userDao().updateProfile(
                    userId, fullName.trim(), AuthValidator.normalizeEmail(email));
            return rows > 0
                    ? AuthResult.ok(userId)
                    : AuthResult.failure(AuthResult.Status.USER_NOT_FOUND);
        } catch (SQLiteConstraintException emailBelongsToAnotherUser) {
            return AuthResult.failure(AuthResult.Status.EMAIL_TAKEN);
        }
    }

    /** Changes the account email only after confirming the current local password. */
    public AuthResult changeEmail(long userId, String email, String currentPassword) {
        User user = db.userDao().findById(userId);
        if (user == null) {
            return AuthResult.failure(AuthResult.Status.USER_NOT_FOUND);
        }
        if (!PasswordHasher.verify(currentPassword, user.passwordSalt, user.passwordHash)) {
            return AuthResult.failure(AuthResult.Status.WRONG_PASSWORD);
        }
        return updateProfile(userId, user.fullName, email);
    }

    public AuthResult changePassword(long userId, String currentPassword, String newPassword) {
        User user = db.userDao().findById(userId);
        if (user == null) {
            return AuthResult.failure(AuthResult.Status.USER_NOT_FOUND);
        }
        if (!PasswordHasher.verify(currentPassword, user.passwordSalt, user.passwordHash)) {
            return AuthResult.failure(AuthResult.Status.WRONG_PASSWORD);
        }
        String salt = PasswordHasher.generateSalt();
        db.userDao().updatePassword(userId, salt, PasswordHasher.hash(newPassword, salt));
        return AuthResult.ok(userId);
    }

    @Nullable
    public User findUser(long userId) {
        return db.userDao().findById(userId);
    }

    public LiveData<User> observeUser(long userId) {
        return db.userDao().observeById(userId);
    }

    // ---- Categories ----

    /** Categories of {@code type}, or all of them for {@link EntryType#ALL}. */
    public LiveData<List<Category>> observeCategories(long userId, String type) {
        return EntryType.ALL.equals(type)
                ? db.categoryDao().observeAll(userId)
                : db.categoryDao().observeByType(userId, type);
    }

    public LiveData<List<CategoryUsage>> observeCategoryUsage(long userId, String type) {
        return db.categoryDao().observeUsage(userId, type);
    }

    public CategoryResult addCategory(long userId, String name, String type, String iconKey) {
        String trimmed = name.trim();
        if (db.categoryDao().findByName(userId, type, trimmed) != null) {
            return CategoryResult.NAME_TAKEN;
        }
        String color = CategoryRules.colorFor(db.categoryDao().countCustom(userId));
        try {
            db.categoryDao().insertCategory(Category.create(
                    userId, trimmed, type, color, iconKey, false));
            return CategoryResult.OK;
        } catch (SQLiteConstraintException duplicate) {
            return CategoryResult.NAME_TAKEN;
        }
    }

    /** Changes a category's name and icon (FR-4.2, FR-4.9). */
    public CategoryResult editCategory(
            long userId, long categoryId, String newName, String iconKey) {
        Category category = db.categoryDao().findById(categoryId);
        if (category == null || category.userId != userId) {
            return CategoryResult.NOT_FOUND;
        }
        if (category.isDefault && CategoryRules.OTHER.equals(category.name)) {
            return CategoryResult.DEFAULT_PROTECTED;
        }
        String trimmed = newName.trim();
        Category sameName = db.categoryDao().findByName(userId, category.type, trimmed);
        if (sameName != null && sameName.id != categoryId) {
            return CategoryResult.NAME_TAKEN;
        }
        try {
            db.categoryDao().edit(categoryId, trimmed, iconKey);
            return CategoryResult.OK;
        } catch (SQLiteConstraintException duplicate) {
            return CategoryResult.NAME_TAKEN;
        }
    }

    /**
     * Deletes a custom category. Its transactions and recurring entries move to the same type's
     * "Other" category first (FR-4.3, AD-7); its budgets are removed by the cascade. Default
     * categories are protected.
     */
    public CategoryResult deleteCategory(long userId, long categoryId) {
        Category category = db.categoryDao().findById(categoryId);
        if (category == null || category.userId != userId) {
            return CategoryResult.NOT_FOUND;
        }
        if (category.isDefault) {
            return CategoryResult.DEFAULT_PROTECTED;
        }
        Category other = db.categoryDao().findOther(userId, category.type);
        if (other == null) {
            return CategoryResult.ERROR;
        }
        db.runInTransaction(() -> {
            reassign(categoryId, other.id);
            db.categoryDao().delete(category);
        });
        return CategoryResult.OK;
    }

    /**
     * Moves every transaction and recurring entry of one category to another of the same type
     * (FR-4.11). Both categories and their budgets stay.
     */
    public CategoryResult moveCategoryEntries(long userId, long fromId, long toId) {
        Category from = db.categoryDao().findById(fromId);
        Category to = db.categoryDao().findById(toId);
        if (from == null || to == null || from.userId != userId || to.userId != userId
                || !from.type.equals(to.type)) {
            return CategoryResult.NOT_FOUND;
        }
        db.runInTransaction(() -> reassign(fromId, toId));
        return CategoryResult.OK;
    }

    private void reassign(long fromId, long toId) {
        db.transactionDao().reassignCategory(fromId, toId);
        db.recurringDao().reassignCategory(fromId, toId);
    }

    // ---- Transactions ----

    public LiveData<List<TransactionWithCategory>> observeTransactions(
            long userId, MonthPeriod month, String type, long categoryId) {
        return db.transactionDao().observeByPeriod(
                userId, month.startMillis(), month.endMillis(), type, categoryId);
    }

    /** Searches notes, category names and amounts across every month (FR-3.8). */
    public LiveData<List<TransactionWithCategory>> searchTransactions(
            long userId, String query, String type, long categoryId) {
        String pattern = "%" + query.trim()
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        // Amounts are shown as 1,250.50 but compared without the separator.
        return db.transactionDao().observeMatching(
                userId, pattern, pattern.replace(",", ""), type, categoryId);
    }

    public LiveData<List<TransactionWithCategory>> observeRecent(
            long userId, MonthPeriod month, int limit) {
        return db.transactionDao().observeRecent(
                userId, month.startMillis(), month.endMillis(), limit);
    }

    @Nullable
    public Transaction findTransaction(long userId, long transactionId) {
        return db.transactionDao().findById(userId, transactionId);
    }

    /** Inserts when {@code id == 0}, otherwise updates. The category must match the entry type. */
    public void saveTransaction(Transaction transaction) {
        requireMatchingCategory(db, transaction);
        if (transaction.id == 0) {
            transaction.createdAt = System.currentTimeMillis();
            db.transactionDao().insert(transaction);
        } else {
            db.transactionDao().update(transaction);
        }
    }

    /**
     * Adds an entry read from a bank text, creating the "Other" category when the person has none.
     * Safe to call twice with the same message.
     */
    /** Why the last SMS entry failed, for the diagnostics screen. */
    public static volatile String lastSmsError = "";

    public static final int SMS_ADDED = 0;
    public static final int SMS_DUPLICATE = 1;
    public static final int SMS_FAILED = 2;

    public int importSms(long userId, com.expensetracker.sms.SmsParser.Parsed sms, long receivedAt) {
        try {
            return importSmsUnchecked(userId, sms, receivedAt);
        } catch (RuntimeException e) {
            lastSmsError = e.toString();
            return SMS_FAILED;
        }
    }

    private int importSmsUnchecked(long userId, com.expensetracker.sms.SmsParser.Parsed sms, long receivedAt) {
        long when = sms.occurredAt != 0 ? sms.occurredAt : receivedAt;
        String key = sms.source + ":" + (sms.reference != null ? sms.reference
                : sms.amount + ":" + when);
        if (db.transactionDao().countBySmsRef(userId, key) > 0) {
            return SMS_DUPLICATE;
        }
        String type = sms.income ? EntryType.INCOME : EntryType.EXPENSE;
        Category other = db.categoryDao().findByName(userId, type, "Other");
        if (other == null) {
            db.categoryDao().insertCategory(Category.create(userId, "Other", type, "#757575", "other", true));
            other = db.categoryDao().findByName(userId, type, "Other");
        }
        if (other == null) {
            lastSmsError = "No category named Other for this account";
            return SMS_FAILED;
        }
        Transaction t = new Transaction();
        t.userId = userId;
        t.type = type;
        t.amount = sms.amount;
        t.date = when;
        t.note = sms.source + (sms.counterparty != null ? " · " + sms.counterparty : "");
        // Remember the payee: reuse the category the person last filed them under.
        Long remembered = sms.counterparty == null ? null
                : db.transactionDao().lastSmsCategory(userId, type, t.note);
        // A saved person or shop beats what was remembered; "Other" is the last resort.
        String savedName = payeeLookup.categoryName(userId, type, t.note);
        Category saved = savedName == null ? null
                : db.categoryDao().findByName(userId, type, savedName);
        t.categoryId = saved != null ? saved.id : remembered != null ? remembered : other.id;
        t.smsRef = key;
        saveTransaction(t);
        return SMS_ADDED;
    }

    static void requireMatchingCategory(AppDatabase db, Transaction transaction) {
        Category category = db.categoryDao().findById(transaction.categoryId);
        if (category == null || category.userId != transaction.userId
                || !category.type.equals(transaction.type)) {
            throw new IllegalArgumentException("Category does not match the transaction");
        }
    }

    public java.util.List<Transaction> unsortedImports(long userId) {
        return db.transactionDao().unsortedImports(userId);
    }

    public java.util.List<Category> reviewChoices(long userId, String type) {
        return db.categoryDao().listForReview(userId, type);
    }

    public void deleteTransaction(Transaction transaction) {
        db.transactionDao().delete(transaction);
    }

    /** Puts a deleted transaction back exactly as it was, under its old id (FR-3.9). */
    public void restoreTransaction(Transaction transaction) {
        db.transactionDao().insert(transaction);
    }

    /**
     * Returns a warning when saving {@code candidate} would take its category past the monthly
     * limit, or null. When editing, {@code original} is the stored version, whose amount is
     * discounted so an unchanged expense does not count twice (FR-4.8).
     */
    @Nullable
    public BudgetWarning budgetWarningFor(Transaction candidate, @Nullable Transaction original) {
        if (!EntryType.EXPENSE.equals(candidate.type)) {
            return null;
        }
        MonthPeriod month = MonthPeriod.containing(candidate.date);
        Double limit = db.budgetDao().limitFor(
                candidate.userId, candidate.categoryId, month.yearMonth());
        if (limit == null || limit <= 0) {
            return null;
        }
        double spent = db.transactionDao().expenseSum(
                candidate.userId, candidate.categoryId, month.startMillis(), month.endMillis());
        if (original != null
                && EntryType.EXPENSE.equals(original.type)
                && original.categoryId == candidate.categoryId
                && MonthPeriod.containing(original.date).equals(month)) {
            spent -= original.amount;
        }
        if (!BudgetMath.wouldExceed(limit, spent, candidate.amount)) {
            return null;
        }
        Category category = db.categoryDao().findById(candidate.categoryId);
        String name = category == null ? "" : category.name;
        return new BudgetWarning(name, limit, spent + candidate.amount);
    }

    // ---- Summaries ----

    public LiveData<List<TypeTotal>> observeTotals(long userId, MonthPeriod month) {
        return observeTotals(userId, month.startMillis(), month.endMillis());
    }

    public LiveData<List<TypeTotal>> observeTotals(long userId, long start, long end) {
        return db.transactionDao().observeTotals(userId, start, end);
    }

    public LiveData<List<CategoryTotal>> observeExpenseByCategory(long userId, MonthPeriod month) {
        return db.transactionDao().observeExpenseByCategory(
                userId, month.startMillis(), month.endMillis());
    }

    /** Spending per category between two instants, for like-for-like comparisons. */
    public LiveData<List<CategoryTotal>> observeExpenseByCategory(long userId, long start,
            long end) {
        return db.transactionDao().observeExpenseByCategory(userId, start, end);
    }

    public LiveData<List<DayTypeTotal>> observeDailyTotals(long userId, MonthPeriod month) {
        return db.transactionDao().observeDaily(userId, month.startMillis(), month.endMillis());
    }

    /** Every entry between two instants, newest first, with category names. */
    public LiveData<List<com.expensetracker.data.model.TransactionWithCategory>> observeBetween(
            long userId, long start, long end) {
        return db.transactionDao().observeByPeriod(userId, start, end, "", 0);
    }

    /** Total expenses between two instants, inclusive. */
    public LiveData<Double> observeExpenseTotal(long userId, long start, long end) {
        return db.transactionDao().observeExpenseTotal(userId, start, end);
    }

    /** Transactions for an exported file; a null {@code month} means all of them (FR-5.10). */
    public List<TransactionExport> exportRows(long userId, @Nullable MonthPeriod month) {
        return month == null
                ? db.transactionDao().exportRows(userId, Long.MIN_VALUE, Long.MAX_VALUE)
                : db.transactionDao().exportRows(userId, month.startMillis(), month.endMillis());
    }

    // ---- Budgets ----

    public LiveData<List<BudgetWithSpent>> observeBudgets(long userId, MonthPeriod month) {
        return db.budgetDao().observeForMonth(
                userId, month.yearMonth(), month.startMillis(), month.endMillis());
    }

    /** Sets the month's limit for an expense category; a limit of 0 or less clears it (FR-4.4). */
    public void setBudgetLimit(long userId, long categoryId, MonthPeriod month, double limit) {
        if (limit <= 0) {
            db.budgetDao().delete(userId, categoryId, month.yearMonth());
            return;
        }
        Budget budget = new Budget();
        budget.userId = userId;
        budget.categoryId = categoryId;
        budget.yearMonth = month.yearMonth();
        budget.limitAmount = limit;
        db.budgetDao().upsert(budget);
    }

    /** Copies last month's limits into {@code month} where none is set; returns how many. */
    public int copyPreviousLimits(long userId, MonthPeriod month) {
        return db.runInTransaction(() -> {
            int before = db.budgetDao().countForMonth(userId, month.yearMonth());
            db.budgetDao().copyLimits(userId, month.previous().yearMonth(), month.yearMonth());
            return db.budgetDao().countForMonth(userId, month.yearMonth()) - before;
        });
    }
}
