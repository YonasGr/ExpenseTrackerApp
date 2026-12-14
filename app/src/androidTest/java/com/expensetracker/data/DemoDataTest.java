package com.expensetracker.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.expensetracker.auth.DemoAccount;
import com.expensetracker.budget.BudgetMath;
import com.expensetracker.data.model.BudgetWithSpent;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.TransactionWithCategory;
import com.expensetracker.ui.Dates;
import com.expensetracker.ui.MonthPeriod;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

/** The demo account's sample data matches the test plan's seed set (section 5). */
@RunWith(AndroidJUnit4.class)
public class DemoDataTest {

    @Rule
    public InstantTaskExecutorRule instantExecutor = new InstantTaskExecutorRule();

    private AppDatabase db;
    private Repository repository;
    private long demoUserId;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class).allowMainThreadQueries().build();
        repository = new Repository(db);
        repository.ensureDemoAccount();
        repository.seedDemoDataIfEmpty();
        demoUserId = db.userDao().findByEmail(DemoAccount.EMAIL).id;
    }

    @After
    public void tearDown() {
        db.close();
    }

    private List<TransactionWithCategory> thisMonth(String type) throws Exception {
        return LiveDataTestUtil.getValue(repository.observeTransactions(
                demoUserId, MonthPeriod.current(), type, 0));
    }

    private BudgetWithSpent budget(String category) throws Exception {
        for (BudgetWithSpent b : LiveDataTestUtil.getValue(
                repository.observeBudgets(demoUserId, MonthPeriod.current()))) {
            if (b.categoryName.equals(category)) {
                return b;
            }
        }
        throw new AssertionError("No budget row for " + category);
    }

    @Test
    public void seedsThisMonthAndLastMonth() throws Exception {
        assertFalse(thisMonth(EntryType.EXPENSE).isEmpty());
        assertFalse(thisMonth(EntryType.INCOME).isEmpty());
        assertFalse(LiveDataTestUtil.getValue(repository.observeTransactions(
                demoUserId, MonthPeriod.current().previous(), EntryType.EXPENSE, 0)).isEmpty());
    }

    @Test
    public void foodIsOverBudgetRentIsExactlyAtItsLimitAndHealthIsUntouched() throws Exception {
        BudgetWithSpent food = budget("Food");
        assertEquals(BudgetMath.Level.OVER, BudgetMath.level(food.spent, food.limitAmount));

        BudgetWithSpent rent = budget("Rent");
        assertEquals(BudgetMath.Level.WARNING, BudgetMath.level(rent.spent, rent.limitAmount));

        BudgetWithSpent health = budget("Health");
        assertEquals(0.0, health.spent, 0.0);
        assertEquals(0.0, health.limitAmount, 0.0);
    }

    @Test
    public void includesTheEdgeValuesFromTheTestPlan() throws Exception {
        boolean hasOneCent = false;
        for (TransactionWithCategory row : thisMonth(EntryType.INCOME)) {
            hasOneCent |= row.transaction.amount == 0.01;
        }
        boolean hasEmoji = false;
        for (TransactionWithCategory row : thisMonth(EntryType.EXPENSE)) {
            hasEmoji |= row.transaction.note != null && row.transaction.note.contains("\uD83C\uDF55");
        }
        assertTrue("one-cent amount", hasOneCent);
        assertTrue("emoji in a note", hasEmoji);
    }

    @Test
    public void nothingIsDatedInTheFuture() throws Exception {
        for (TransactionWithCategory row : thisMonth(EntryType.EXPENSE)) {
            assertTrue(row.transaction.date <= Dates.today());
        }
    }

    @Test
    public void seedingTwiceDoesNotDuplicate() {
        int before = db.transactionDao().countForUser(demoUserId);

        repository.seedDemoDataIfEmpty();

        assertEquals(before, db.transactionDao().countForUser(demoUserId));
    }

    @Test
    public void seedsRepeatingEntriesAndGoalsOnce() throws Exception {
        repository.seedDemoDataIfEmpty();
        PlanningRepository planning = new PlanningRepository(db);

        assertEquals(2, LiveDataTestUtil.getValue(planning.observeRecurring(demoUserId)).size());
        assertEquals(2, LiveDataTestUtil.getValue(planning.observeGoals(demoUserId)).size());
        // This month is already in the sample, so nothing may be added on top of it.
        assertEquals(0, planning.postDue(demoUserId, Dates.today()));
    }
}
