package com.expensetracker.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.expensetracker.data.entity.Category;
import com.expensetracker.data.entity.Goal;
import com.expensetracker.data.entity.Transaction;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.Frequency;
import com.expensetracker.data.model.RecurringWithCategory;
import com.expensetracker.data.model.TransactionWithCategory;
import com.expensetracker.ui.Dates;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

/** Repeating entries and savings goals against an in-memory database (T-81 to T-86). */
@RunWith(AndroidJUnit4.class)
public class PlanningRepositoryTest {

    @Rule
    public InstantTaskExecutorRule instantExecutor = new InstantTaskExecutorRule();

    private AppDatabase db;
    private Repository repository;
    private PlanningRepository planning;
    private long userId;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries().build();
        repository = new Repository(db);
        planning = new PlanningRepository(db);
        userId = repository.register("Test User", "test@example.com", "secret123").getUserId();
    }

    @After
    public void tearDown() {
        db.close();
    }

    private static long date(int year, int month, int day) {
        return Dates.startOfDay(year, month - 1, day);
    }

    private void startMonthlyRent(long firstDate, long today) {
        Category rent = db.categoryDao().findByName(userId, EntryType.EXPENSE, "Rent");
        Transaction first = new Transaction();
        first.userId = userId;
        first.type = EntryType.EXPENSE;
        first.categoryId = rent.id;
        first.amount = 1000;
        first.date = firstDate;
        first.note = "Flat";
        planning.startRecurring(first, Frequency.MONTHLY, today);
    }

    private List<TransactionWithCategory> entries() throws Exception {
        return LiveDataTestUtil.getValue(
                repository.searchTransactions(userId, "", EntryType.ALL, 0));
    }

    private RecurringWithCategory rule() throws Exception {
        return LiveDataTestUtil.getValue(planning.observeRecurring(userId)).get(0);
    }

    // ---- Repeating entries ----

    @Test
    public void startingInThePastAddsEveryDateSoFar() throws Exception {
        startMonthlyRent(date(2026, 10, 14), date(2026, 12, 14));

        List<TransactionWithCategory> rows = entries();
        assertEquals(3, rows.size());
        assertEquals(date(2026, 12, 14), rows.get(0).transaction.date);
        assertEquals("Flat", rows.get(0).transaction.note);
        assertEquals(date(2027, 1, 14), rule().rule.nextDate);
    }

    @Test
    public void futureStartAddsNothingUntilItIsDueAndNeverAddsTwice() throws Exception {
        startMonthlyRent(date(2027, 1, 1), date(2026, 12, 14));
        assertEquals(0, entries().size());

        assertEquals(1, planning.postDue(userId, date(2027, 1, 1)));
        assertEquals(0, planning.postDue(userId, date(2027, 1, 1)));
        assertEquals(1, entries().size());
    }

    @Test
    public void pausedRulesAddNothingAndSkipTheDatesTheyMissed() throws Exception {
        startMonthlyRent(date(2026, 10, 1), date(2026, 10, 1));
        long id = rule().rule.id;

        planning.setRecurringActive(userId, id, false, date(2026, 10, 2));
        assertEquals(0, planning.postDue(userId, date(2026, 12, 14)));
        planning.setRecurringActive(userId, id, true, date(2026, 12, 14));

        assertTrue(rule().rule.active);
        assertEquals(date(2027, 1, 1), rule().rule.nextDate);
        assertEquals(1, entries().size());
    }

    @Test
    public void changingTheAmountOnlyAffectsLaterEntries() throws Exception {
        startMonthlyRent(date(2026, 11, 1), date(2026, 11, 1));

        planning.changeRecurringAmount(userId, rule().rule.id, 1100);
        planning.postDue(userId, date(2026, 12, 1));

        assertEquals(1100.0, entries().get(0).transaction.amount, 0.0);
        assertEquals(1000.0, entries().get(1).transaction.amount, 0.0);
    }

    @Test
    public void stoppingKeepsTheEntriesAlreadyAdded() throws Exception {
        startMonthlyRent(date(2026, 12, 1), date(2026, 12, 1));

        planning.deleteRecurring(userId, rule().rule.id);

        assertEquals(1, entries().size());
        assertEquals(0, planning.postDue(userId, date(2027, 3, 1)));
    }

    @Test
    public void deletingACategoryMovesItsRulesToOther() throws Exception {
        repository.addCategory(userId, "Gym", EntryType.EXPENSE, "fitness");
        long gym = db.categoryDao().findByName(userId, EntryType.EXPENSE, "Gym").id;
        Transaction first = new Transaction();
        first.userId = userId;
        first.type = EntryType.EXPENSE;
        first.categoryId = gym;
        first.amount = 300;
        first.date = date(2027, 1, 1);
        planning.startRecurring(first, Frequency.MONTHLY, date(2026, 12, 14));

        assertEquals(CategoryResult.OK, repository.deleteCategory(userId, gym));

        assertEquals("Other", rule().categoryName);
    }

    @Test
    public void anotherUsersRulesAreLeftAlone() throws Exception {
        startMonthlyRent(date(2027, 1, 1), date(2026, 12, 14));
        long other = repository.register("Other", "other@example.com", "secret123").getUserId();

        assertEquals(0, planning.postDue(other, date(2027, 2, 1)));
        planning.deleteRecurring(other, rule().rule.id);
        assertFalse(LiveDataTestUtil.getValue(planning.observeRecurring(userId)).isEmpty());
    }

    // ---- Savings goals ----

    private Goal goal() throws Exception {
        return LiveDataTestUtil.getValue(planning.observeGoals(userId)).get(0);
    }

    @Test
    public void goalsCanBeAddedEditedAndDeleted() throws Exception {
        planning.addGoal(userId, "  Bike ", 5000);
        assertEquals("Bike", goal().name);
        assertEquals(0.0, goal().savedAmount, 0.0);

        planning.editGoal(userId, goal().id, "New bike", 6000);
        assertEquals("New bike", goal().name);
        assertEquals(6000.0, goal().targetAmount, 0.0);

        planning.deleteGoal(userId, goal().id);
        assertTrue(LiveDataTestUtil.getValue(planning.observeGoals(userId)).isEmpty());
    }

    @Test
    public void savedMoneyAddsUpExactlyAndNeverGoesBelowZero() throws Exception {
        planning.addGoal(userId, "Bike", 5000);
        long id = goal().id;

        planning.changeSaved(userId, id, 0.1);
        planning.changeSaved(userId, id, 0.2);
        assertEquals(0.3, goal().savedAmount, 0.0);

        planning.changeSaved(userId, id, -50);
        assertEquals(0.0, goal().savedAmount, 0.0);
        assertEquals(0, entries().size()); // goals never create transactions
    }
}
