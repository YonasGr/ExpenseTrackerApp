package com.expensetracker.data;

import androidx.lifecycle.LiveData;

import com.expensetracker.data.entity.Goal;
import com.expensetracker.data.entity.RecurringRule;
import com.expensetracker.data.entity.Transaction;
import com.expensetracker.data.model.RecurringWithCategory;
import com.expensetracker.planning.Recurrence;

import java.util.List;

/**
 * Recurring entries and savings goals. Like {@link Repository}, methods that return LiveData are
 * safe on the main thread and everything else must be called from a background thread.
 */
public class PlanningRepository {

    private final AppDatabase db;

    public PlanningRepository(AppDatabase db) {
        this.db = db;
    }

    // ---- Recurring entries ----

    public LiveData<List<RecurringWithCategory>> observeRecurring(long userId) {
        return db.recurringDao().observeAll(userId);
    }

    /**
     * Repeats {@code first} from its own date onwards. Occurrences up to {@code today}, including
     * the first, are added at once; later ones are added by {@link #postDue} when they fall due.
     */
    public void startRecurring(Transaction first, String frequency, long today) {
        Repository.requireMatchingCategory(db, first);
        RecurringRule rule = new RecurringRule();
        rule.userId = first.userId;
        rule.categoryId = first.categoryId;
        rule.type = first.type;
        rule.amount = first.amount;
        rule.note = first.note;
        rule.frequency = frequency;
        rule.startDate = first.date;
        rule.nextDate = first.date;
        db.runInTransaction(() -> {
            db.recurringDao().insert(rule);
            postDue(first.userId, today);
        });
    }

    /**
     * Adds a transaction for every occurrence up to {@code today} and returns how many were added.
     * The rules are read inside the transaction, so two calls at once can never add one twice.
     */
    public int postDue(long userId, long today) {
        return db.runInTransaction(() -> {
            int added = 0;
            for (RecurringRule rule : db.recurringDao().due(userId, today)) {
                while (rule.nextDate <= today) {
                    db.transactionDao().insert(occurrence(rule));
                    rule.nextDate = Recurrence.next(rule.frequency, rule.startDate, rule.nextDate);
                    added++;
                }
                db.recurringDao().update(rule);
            }
            return added;
        });
    }

    private static Transaction occurrence(RecurringRule rule) {
        Transaction t = new Transaction();
        t.userId = rule.userId;
        t.categoryId = rule.categoryId;
        t.type = rule.type;
        t.amount = rule.amount;
        t.note = rule.note;
        t.date = rule.nextDate;
        t.createdAt = System.currentTimeMillis();
        return t;
    }

    /** Pauses or resumes a rule. Dates missed while paused are skipped, not added afterwards. */
    public void setRecurringActive(long userId, long ruleId, boolean active, long today) {
        db.runInTransaction(() -> {
            RecurringRule rule = db.recurringDao().findById(userId, ruleId);
            if (rule == null || rule.active == active) {
                return;
            }
            if (active) {
                rule.nextDate = Recurrence.onOrAfter(
                        rule.frequency, rule.startDate, rule.nextDate, today);
            }
            rule.active = active;
            db.recurringDao().update(rule);
        });
        postDue(userId, today);
    }

    /** Changes the amount of future occurrences; transactions already added keep theirs. */
    public void changeRecurringAmount(long userId, long ruleId, double amount) {
        db.runInTransaction(() -> {
            RecurringRule rule = db.recurringDao().findById(userId, ruleId);
            if (rule != null) {
                rule.amount = amount;
                db.recurringDao().update(rule);
            }
        });
    }

    /** Stops a rule for good. Transactions it already added stay in the list. */
    public void deleteRecurring(long userId, long ruleId) {
        db.recurringDao().delete(userId, ruleId);
    }

    // ---- Savings goals ----

    public LiveData<List<Goal>> observeGoals(long userId) {
        return db.goalDao().observeAll(userId);
    }

    public void addGoal(long userId, String name, double target) {
        Goal goal = new Goal();
        goal.userId = userId;
        goal.name = name.trim();
        goal.targetAmount = target;
        goal.createdAt = System.currentTimeMillis();
        db.goalDao().insert(goal);
    }

    public void editGoal(long userId, long goalId, String name, double target) {
        db.goalDao().edit(userId, goalId, name.trim(), target);
    }

    /** Adds to the saved amount, or takes out when {@code change} is negative; never below zero. */
    public void changeSaved(long userId, long goalId, double change) {
        db.goalDao().changeSaved(userId, goalId, change);
    }

    public void deleteGoal(long userId, long goalId) {
        db.goalDao().delete(userId, goalId);
    }
}
