package com.expensetracker.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.expensetracker.budget.BudgetMath;
import com.expensetracker.data.entity.Category;
import com.expensetracker.data.entity.Transaction;
import com.expensetracker.data.model.BudgetWarning;
import com.expensetracker.data.model.BudgetWithSpent;
import com.expensetracker.data.model.CategoryTotal;
import com.expensetracker.data.model.DayTypeTotal;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.TransactionWithCategory;
import com.expensetracker.data.model.TypeTotal;
import com.expensetracker.ui.Dates;
import com.expensetracker.ui.MonthPeriod;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

/** Transactions, budgets, categories and report queries against an in-memory database. */
@RunWith(AndroidJUnit4.class)
public class TransactionRepositoryTest {

    private static final MonthPeriod DECEMBER = MonthPeriod.of(2026, 12);

    @Rule
    public InstantTaskExecutorRule instantExecutor = new InstantTaskExecutorRule();

    private AppDatabase db;
    private Repository repository;
    private long userId;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class).allowMainThreadQueries().build();
        repository = new Repository(db);
        userId = repository.register("Test User", "test@example.com", "secret123").getUserId();
    }

    @After
    public void tearDown() {
        db.close();
    }

    // ---- helpers ----

    private static long date(int year, int month, int day) {
        return Dates.startOfDay(year, month - 1, day);
    }

    private long categoryId(String type, String name) throws Exception {
        for (Category c : LiveDataTestUtil.getValue(repository.observeCategories(userId, type))) {
            if (c.name.equals(name)) {
                return c.id;
            }
        }
        throw new AssertionError("No category " + name);
    }

    private Transaction newTransaction(String type, String category, double amount, long date)
            throws Exception {
        Transaction t = new Transaction();
        t.userId = userId;
        t.type = type;
        t.categoryId = categoryId(type, category);
        t.amount = amount;
        t.date = date;
        return t;
    }

    private Transaction saveExpense(String category, double amount, long date) throws Exception {
        Transaction t = newTransaction(EntryType.EXPENSE, category, amount, date);
        repository.saveTransaction(t);
        return t;
    }

    private List<TransactionWithCategory> list(MonthPeriod month, String type, long categoryId)
            throws Exception {
        return LiveDataTestUtil.getValue(repository.observeTransactions(userId, month, type, categoryId));
    }

    // ---- Transactions (T-20 to T-30) ----

    @Test
    public void transactionsAreListedNewestFirst() throws Exception {
        saveExpense("Food", 10, date(2026, 12, 3));
        saveExpense("Food", 20, date(2026, 12, 10));
        saveExpense("Food", 30, date(2026, 12, 7));

        List<TransactionWithCategory> rows = list(DECEMBER, EntryType.EXPENSE, 0);

        assertEquals(3, rows.size());
        assertEquals(20.0, rows.get(0).transaction.amount, 0.0);
        assertEquals(30.0, rows.get(1).transaction.amount, 0.0);
        assertEquals(10.0, rows.get(2).transaction.amount, 0.0);
        assertEquals("Food", rows.get(0).categoryName);
    }

    @Test
    public void filterByMonthIncludesFirstAndLastDayAndExcludesNeighbours() throws Exception {
        saveExpense("Food", 1, date(2026, 11, 30));
        saveExpense("Food", 2, date(2026, 12, 1));
        saveExpense("Transport", 3, date(2026, 12, 31));
        saveExpense("Food", 4, date(2027, 1, 1));

        assertEquals(2, list(DECEMBER, EntryType.EXPENSE, 0).size());
        List<TransactionWithCategory> food =
                list(DECEMBER, EntryType.EXPENSE, categoryId(EntryType.EXPENSE, "Food"));
        assertEquals(1, food.size());
        assertEquals(2.0, food.get(0).transaction.amount, 0.0);
    }

    @Test
    public void incomeAndExpenseAreListedSeparately() throws Exception {
        saveExpense("Food", 50, date(2026, 12, 5));
        repository.saveTransaction(newTransaction(EntryType.INCOME, "Salary", 5000, date(2026, 12, 1)));

        assertEquals(1, list(DECEMBER, EntryType.EXPENSE, 0).size());
        assertEquals(1, list(DECEMBER, EntryType.INCOME, 0).size());
    }

    @Test(expected = IllegalArgumentException.class)
    public void categoryMustMatchTheTransactionType() throws Exception {
        Transaction t = newTransaction(EntryType.EXPENSE, "Food", 10, date(2026, 12, 5));
        t.type = EntryType.INCOME; // an income entry cannot use an expense category
        repository.saveTransaction(t);
    }

    @Test
    public void editedTransactionIsUpdatedNotDuplicated() throws Exception {
        saveExpense("Food", 10, date(2026, 12, 5));
        Transaction stored = list(DECEMBER, EntryType.EXPENSE, 0).get(0).transaction;
        assertNotNull(stored);

        stored.amount = 99.5;
        repository.saveTransaction(stored);

        List<TransactionWithCategory> rows = list(DECEMBER, EntryType.EXPENSE, 0);
        assertEquals(1, rows.size());
        assertEquals(99.5, rows.get(0).transaction.amount, 0.0);
    }

    @Test
    public void deletedTransactionDisappears() throws Exception {
        saveExpense("Food", 10, date(2026, 12, 5));
        Transaction stored = list(DECEMBER, EntryType.EXPENSE, 0).get(0).transaction;

        repository.deleteTransaction(stored);

        assertTrue(list(DECEMBER, EntryType.EXPENSE, 0).isEmpty());
        assertNull(repository.findTransaction(userId, stored.id));
    }

    // ---- Reports (T-50 to T-57) ----

    @Test
    public void monthlyTotalsPerType() throws Exception {
        repository.saveTransaction(newTransaction(EntryType.INCOME, "Salary", 5000, date(2026, 12, 1)));
        saveExpense("Food", 1250.5, date(2026, 12, 2));
        saveExpense("Rent", 800, date(2026, 12, 3));

        double income = 0;
        double expense = 0;
        for (TypeTotal row : LiveDataTestUtil.getValue(repository.observeTotals(userId, DECEMBER))) {
            if (EntryType.INCOME.equals(row.type)) {
                income = row.total;
            } else {
                expense = row.total;
            }
        }
        assertEquals(5000.0, income, 0.0);
        assertEquals(2050.5, expense, 1e-9);
    }

    @Test
    public void emptyMonthHasNoTotals() throws Exception {
        assertTrue(LiveDataTestUtil.getValue(repository.observeTotals(userId, DECEMBER)).isEmpty());
    }

    @Test
    public void expenseByCategoryListsEveryCategoryBiggestFirst() throws Exception {
        saveExpense("Food", 100, date(2026, 12, 2));
        saveExpense("Transport", 300, date(2026, 12, 3));

        List<CategoryTotal> rows = LiveDataTestUtil.getValue(repository.observeExpenseByCategory(userId, DECEMBER));

        assertEquals(7, rows.size()); // all seeded expense categories, including unused ones
        assertEquals("Transport", rows.get(0).name);
        assertEquals(300.0, rows.get(0).total, 0.0);
        assertEquals("Food", rows.get(1).name);
        assertEquals(0.0, rows.get(rows.size() - 1).total, 0.0);
    }

    @Test
    public void dailyTotalsGroupByDayAndType() throws Exception {
        saveExpense("Food", 10, date(2026, 12, 5));
        saveExpense("Transport", 15, date(2026, 12, 5));
        repository.saveTransaction(newTransaction(EntryType.INCOME, "Gift", 40, date(2026, 12, 5)));

        double expenseOnFifth = 0;
        double incomeOnFifth = 0;
        for (DayTypeTotal row : LiveDataTestUtil.getValue(repository.observeDailyTotals(userId, DECEMBER))) {
            assertEquals(5, row.day);
            if (EntryType.EXPENSE.equals(row.type)) {
                expenseOnFifth = row.total;
            } else {
                incomeOnFifth = row.total;
            }
        }
        assertEquals(25.0, expenseOnFifth, 0.0);
        assertEquals(40.0, incomeOnFifth, 0.0);
    }

    // ---- Budgets (T-43 to T-48) ----

    private BudgetWithSpent budgetFor(String category) throws Exception {
        for (BudgetWithSpent b : LiveDataTestUtil.getValue(repository.observeBudgets(userId, DECEMBER))) {
            if (b.categoryName.equals(category)) {
                return b;
            }
        }
        throw new AssertionError("No budget row for " + category);
    }

    @Test
    public void budgetRowsShowLimitAndSpentForTheMonth() throws Exception {
        long food = categoryId(EntryType.EXPENSE, "Food");
        repository.setBudgetLimit(userId, food, DECEMBER, 300);
        saveExpense("Food", 120, date(2026, 12, 4));
        saveExpense("Food", 500, date(2026, 11, 20)); // another month: not counted

        BudgetWithSpent row = budgetFor("Food");

        assertEquals(300.0, row.limitAmount, 0.0);
        assertEquals(120.0, row.spent, 0.0);
        assertEquals(BudgetMath.Level.OK, BudgetMath.level(row.spent, row.limitAmount));
        assertEquals(0.0, budgetFor("Transport").limitAmount, 0.0);
    }

    @Test
    public void spendingAboveTheLimitIsFlaggedOver() throws Exception {
        repository.setBudgetLimit(userId, categoryId(EntryType.EXPENSE, "Food"), DECEMBER, 100);
        saveExpense("Food", 150, date(2026, 12, 4));

        BudgetWithSpent row = budgetFor("Food");

        assertEquals(BudgetMath.Level.OVER, BudgetMath.level(row.spent, row.limitAmount));
    }

    @Test
    public void overallBudgetIsTheSumOfLimits() throws Exception {
        repository.setBudgetLimit(userId, categoryId(EntryType.EXPENSE, "Food"), DECEMBER, 300);
        repository.setBudgetLimit(userId, categoryId(EntryType.EXPENSE, "Rent"), DECEMBER, 1200);

        BudgetMath.Overall overall = BudgetMath.overall(
                LiveDataTestUtil.getValue(repository.observeBudgets(userId, DECEMBER)));

        assertEquals(1500.0, overall.limit, 0.0);
    }

    @Test
    public void settingALimitTwiceKeepsOneRowWithTheNewValue() throws Exception {
        long food = categoryId(EntryType.EXPENSE, "Food");
        repository.setBudgetLimit(userId, food, DECEMBER, 300);
        repository.setBudgetLimit(userId, food, DECEMBER, 450);

        assertEquals(450.0, budgetFor("Food").limitAmount, 0.0);
        assertEquals(450.0, db.budgetDao().limitFor(userId, food, DECEMBER.yearMonth()), 0.0);
    }

    @Test
    public void zeroLimitClearsIt() throws Exception {
        long food = categoryId(EntryType.EXPENSE, "Food");
        repository.setBudgetLimit(userId, food, DECEMBER, 300);
        repository.setBudgetLimit(userId, food, DECEMBER, 0);

        assertNull(db.budgetDao().limitFor(userId, food, DECEMBER.yearMonth()));
    }

    @Test
    public void warnsWhenAnExpenseWouldCrossTheLimitButStillAllowsSaving() throws Exception {
        repository.setBudgetLimit(userId, categoryId(EntryType.EXPENSE, "Food"), DECEMBER, 100);
        saveExpense("Food", 70, date(2026, 12, 2));

        Transaction candidate = newTransaction(EntryType.EXPENSE, "Food", 40, date(2026, 12, 9));
        BudgetWarning warning = repository.budgetWarningFor(candidate, null);

        assertNotNull(warning);
        assertEquals(110.0, warning.projectedSpent, 0.0);
        assertEquals(100.0, warning.limit, 0.0);

        repository.saveTransaction(candidate); // the warning never blocks saving
        assertEquals(2, list(DECEMBER, EntryType.EXPENSE, 0).size());
    }

    @Test
    public void noWarningWithoutALimitOrForIncome() throws Exception {
        assertNull(repository.budgetWarningFor(
                newTransaction(EntryType.EXPENSE, "Food", 9999, date(2026, 12, 9)), null));
        assertNull(repository.budgetWarningFor(
                newTransaction(EntryType.INCOME, "Salary", 9999, date(2026, 12, 9)), null));
    }

    @Test
    public void editingAnExpenseDoesNotCountItsOldAmountTwice() throws Exception {
        repository.setBudgetLimit(userId, categoryId(EntryType.EXPENSE, "Food"), DECEMBER, 100);
        saveExpense("Food", 90, date(2026, 12, 2));
        Transaction original = list(DECEMBER, EntryType.EXPENSE, 0).get(0).transaction;

        Transaction edited = newTransaction(EntryType.EXPENSE, "Food", 95, date(2026, 12, 2));
        edited.id = original.id;

        assertNull(repository.budgetWarningFor(edited, original)); // 95 <= 100
        edited.amount = 101;
        assertNotNull(repository.budgetWarningFor(edited, original));
    }

    // ---- Categories (T-40 to T-42) ----

    @Test
    public void seededCategoriesAreSevenExpenseAndFiveIncome() throws Exception {
        assertEquals(7, LiveDataTestUtil.getValue(repository.observeCategories(userId, EntryType.EXPENSE)).size());
        assertEquals(5, LiveDataTestUtil.getValue(repository.observeCategories(userId, EntryType.INCOME)).size());
    }

    @Test
    public void customCategoryCanBeAddedAndRenamed() throws Exception {
        assertEquals(CategoryResult.OK, repository.addCategory(userId, "  Coffee ", EntryType.EXPENSE));
        long coffee = categoryId(EntryType.EXPENSE, "Coffee");

        assertEquals(CategoryResult.OK, repository.renameCategory(userId, coffee, "Cafe"));

        assertEquals(coffee, categoryId(EntryType.EXPENSE, "Cafe"));
    }

    @Test
    public void duplicateCategoryNameIsRejectedIgnoringCase() throws Exception {
        assertEquals(CategoryResult.NAME_TAKEN, repository.addCategory(userId, "food", EntryType.EXPENSE));
        // The same name is fine under the other type.
        assertEquals(CategoryResult.OK, repository.addCategory(userId, "Food", EntryType.INCOME));
    }

    @Test
    public void deletingACategoryMovesItsTransactionsToOther() throws Exception {
        repository.addCategory(userId, "Coffee", EntryType.EXPENSE);
        long coffee = categoryId(EntryType.EXPENSE, "Coffee");
        Transaction t = newTransaction(EntryType.EXPENSE, "Coffee", 25, date(2026, 12, 6));
        repository.saveTransaction(t);
        repository.setBudgetLimit(userId, coffee, DECEMBER, 100);

        assertEquals(CategoryResult.OK, repository.deleteCategory(userId, coffee));

        List<TransactionWithCategory> rows = list(DECEMBER, EntryType.EXPENSE, 0);
        assertEquals(1, rows.size());
        assertEquals("Other", rows.get(0).categoryName);
        assertNull(db.categoryDao().findById(coffee));
        assertNull(db.budgetDao().limitFor(userId, coffee, DECEMBER.yearMonth()));
    }

    @Test
    public void defaultCategoriesCannotBeDeletedAndOtherCannotBeRenamed() throws Exception {
        assertEquals(CategoryResult.DEFAULT_PROTECTED,
                repository.deleteCategory(userId, categoryId(EntryType.EXPENSE, "Food")));
        assertEquals(CategoryResult.DEFAULT_PROTECTED,
                repository.renameCategory(userId, categoryId(EntryType.EXPENSE, "Other"), "Misc"));
        assertEquals(CategoryResult.OK,
                repository.renameCategory(userId, categoryId(EntryType.EXPENSE, "Food"), "Groceries"));
    }
}
