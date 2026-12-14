package com.expensetracker.data;

import com.expensetracker.data.entity.Budget;
import com.expensetracker.data.entity.Category;
import com.expensetracker.data.entity.Goal;
import com.expensetracker.data.entity.RecurringRule;
import com.expensetracker.data.entity.Transaction;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.ui.Dates;
import com.expensetracker.ui.MonthPeriod;

/**
 * Sample data for the demo account, matching the test plan's seed set: a month spanning every
 * expense category but one (Health is left untouched to exercise the empty-bar case), one category
 * well over its budget (Food), one exactly at its limit (Rent), a one-cent amount and a note with
 * an emoji. Entries are never dated after today so the list reads as real history.
 */
final class DemoData {

    private static final String I = EntryType.INCOME;
    private static final String E = EntryType.EXPENSE;

    /** {type, category, amount, day of month, note}. */
    private static final Object[][] THIS_MONTH = {
            {I, "Salary", 12000.0, 1, "Monthly salary"},
            {E, "Rent", 3500.0, 1, "Room rent"},
            {I, "Gift", 0.01, 2, "Smallest possible amount"},
            {E, "Food", 350.0, 2, "Weekly groceries"},
            {E, "Transport", 120.0, 4, null},
            {E, "Food", 180.0, 5, "Lunch with friends \uD83C\uDF55"},
            {E, "Utilities", 640.0, 6, "Electricity and water"},
            {E, "Education", 1200.0, 8, "Course materials"},
            {E, "Food", 420.0, 9, null},
            {E, "Transport", 95.0, 11, null},
            {I, "Freelance", 2500.0, 12, "Website project"},
            {E, "Food", 275.5, 14, "Dinner out"},
            {E, "Transport", 140.0, 16, null},
            {E, "Other", 75.0, 17, "Miscellaneous"},
            {E, "Food", 60.0, 18, null},
    };

    private static final Object[][] LAST_MONTH = {
            {I, "Salary", 12000.0, 1, "Monthly salary"},
            {E, "Rent", 3500.0, 1, "Room rent"},
            {E, "Food", 900.0, 10, "Groceries"},
            {E, "Transport", 300.0, 15, null},
            {E, "Utilities", 590.0, 20, null},
    };

    /** {category, monthly limit}: Food is over, Utilities and Rent are in the amber zone. */
    private static final Object[][] LIMITS = {
            {"Food", 1000.0},
            {"Rent", 3500.0},
            {"Utilities", 700.0},
            {"Transport", 500.0},
            {"Education", 2000.0},
    };

    private DemoData() {
    }

    /**
     * Inserts the sample month, last month, this month's budgets, two recurring
     * entries and two goals in one transaction.
     */
    static void seed(AppDatabase db, long userId, MonthPeriod thisMonth, int todayDayOfMonth) {
        db.runInTransaction(() -> {
            insert(db, userId, thisMonth, THIS_MONTH, todayDayOfMonth);
            insert(db, userId, thisMonth.previous(), LAST_MONTH, Integer.MAX_VALUE);
            for (Object[] limit : LIMITS) {
                Budget budget = new Budget();
                budget.userId = userId;
                budget.categoryId = category(db, userId, E, (String) limit[0]).id;
                budget.yearMonth = thisMonth.yearMonth();
                budget.limitAmount = (Double) limit[1];
                db.budgetDao().upsert(budget);
            }
            if (db.recurringDao().countForUser(userId) == 0) {
                recurring(db, userId, thisMonth, I, "Salary", 12000.0, "Monthly salary");
                recurring(db, userId, thisMonth, E, "Rent", 3500.0, "Room rent");
            }
            if (db.goalDao().countForUser(userId) == 0) {
                goal(db, userId, "New laptop", 30000.0, 11500.0);
                goal(db, userId, "Emergency fund", 10000.0, 10000.0);
            }
        });
    }

    /** Repeats on the 1st; this month's entry is already in the sample, so it starts next month. */
    private static void recurring(AppDatabase db, long userId, MonthPeriod thisMonth, String type,
            String category, double amount, String note) {
        RecurringRule rule = new RecurringRule();
        rule.userId = userId;
        rule.categoryId = category(db, userId, type, category).id;
        rule.type = type;
        rule.amount = amount;
        rule.note = note;
        rule.startDate = thisMonth.startMillis();
        rule.nextDate = thisMonth.next().startMillis();
        db.recurringDao().insert(rule);
    }

    private static void goal(AppDatabase db, long userId, String name, double target,
            double saved) {
        Goal goal = new Goal();
        goal.userId = userId;
        goal.name = name;
        goal.targetAmount = target;
        goal.savedAmount = saved;
        goal.createdAt = System.currentTimeMillis();
        db.goalDao().insert(goal);
    }

    private static void insert(AppDatabase db, long userId, MonthPeriod month, Object[][] rows,
            int lastDay) {
        int maxDay = Math.min(lastDay, month.daysInMonth());
        long now = System.currentTimeMillis();
        for (Object[] row : rows) {
            Transaction t = new Transaction();
            t.userId = userId;
            t.type = (String) row[0];
            t.categoryId = category(db, userId, t.type, (String) row[1]).id;
            t.amount = (Double) row[2];
            int day = Math.max(1, Math.min((Integer) row[3], maxDay));
            t.date = Dates.startOfDay(month.startYear(), month.startMonthZeroBased(), day);
            t.note = (String) row[4];
            t.createdAt = now;
            db.transactionDao().insert(t);
        }
    }

    private static Category category(AppDatabase db, long userId, String type, String name) {
        Category category = db.categoryDao().findByName(userId, type, name);
        if (category == null) {
            throw new IllegalStateException("Missing default category " + name);
        }
        return category;
    }
}
