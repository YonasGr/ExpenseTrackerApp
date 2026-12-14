package com.expensetracker.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.os.SystemClock;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.LiveData;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.expensetracker.data.entity.Category;
import com.expensetracker.data.entity.Transaction;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.ui.Dates;
import com.expensetracker.ui.MonthPeriod;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

/** T-61 (NFR-2): with 1,000 transactions every screen's queries answer in under a second. */
@RunWith(AndroidJUnit4.class)
public class PerformanceTest {

    private static final MonthPeriod DECEMBER = MonthPeriod.of(2026, 12);
    private static final long LIMIT_MILLIS = 1000;

    @Rule
    public InstantTaskExecutorRule instantExecutor = new InstantTaskExecutorRule();

    private AppDatabase db;
    private Repository repository;
    private long userId;

    @Before
    public void setUp() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class).allowMainThreadQueries().build();
        repository = new Repository(db);
        userId = repository.register("Perf User", "perf@example.com", "secret123").getUserId();

        List<Category> expense = LiveDataTestUtil.getValue(repository.observeCategories(userId, EntryType.EXPENSE));
        List<Category> income = LiveDataTestUtil.getValue(repository.observeCategories(userId, EntryType.INCOME));
        db.runInTransaction(() -> {
            for (int i = 0; i < 1000; i++) {
                boolean isIncome = i % 10 == 0; // 900 expenses, 100 incomes
                List<Category> pool = isIncome ? income : expense;
                Transaction t = new Transaction();
                t.userId = userId;
                t.type = isIncome ? EntryType.INCOME : EntryType.EXPENSE;
                t.categoryId = pool.get(i % pool.size()).id;
                t.amount = 10 + (i % 90);
                t.date = Dates.startOfDay(2026, 11, 1 + i % 28);
                t.createdAt = i;
                db.transactionDao().insert(t);
            }
        });
        for (Category c : expense) {
            repository.setBudgetLimit(userId, c.id, DECEMBER, 5000);
        }
    }

    @After
    public void tearDown() {
        db.close();
    }

    private <T> T timed(String what, LiveData<T> query) throws Exception {
        long start = SystemClock.elapsedRealtime();
        T result = LiveDataTestUtil.getValue(query);
        long elapsed = SystemClock.elapsedRealtime() - start;
        assertTrue(what + " took " + elapsed + " ms", elapsed < LIMIT_MILLIS);
        return result;
    }

    @Test
    public void everyScreenQueryIsFastWithAThousandTransactions() throws Exception {
        assertEquals(1000, db.transactionDao().countForUser(userId));

        assertEquals(900, timed("expense list", repository.observeTransactions(
                userId, DECEMBER, EntryType.EXPENSE, 0)).size());
        assertEquals(100, timed("income list", repository.observeTransactions(
                userId, DECEMBER, EntryType.INCOME, 0)).size());
        assertEquals(2, timed("totals", repository.observeTotals(userId, DECEMBER)).size());
        assertEquals(7, timed("category chart", repository.observeExpenseByCategory(userId, DECEMBER)).size());
        assertTrue(timed("trend chart", repository.observeDailyTotals(userId, DECEMBER)).size() >= 28);
        assertEquals(7, timed("budgets", repository.observeBudgets(userId, DECEMBER)).size());
        assertEquals(5, timed("recent", repository.observeRecent(userId, DECEMBER, 5)).size());
    }
}
