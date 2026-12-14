package com.expensetracker.budget;

import com.expensetracker.data.model.BudgetWithSpent;

import java.util.List;

/**
 * Budget rules in one place (FR-4.5 to FR-4.8). Money is compared in whole cents so floating-point
 * noise such as 0.1 + 0.2 never flips a status.
 */
public final class BudgetMath {

    /** Usage state of a category or of the overall budget. */
    public enum Level { NONE, OK, WARNING, OVER }

    /** Overall monthly budget: the sum of limits, and spending in the categories that have one. */
    public static final class Overall {
        public final double limit;
        public final double spent;

        Overall(double limit, double spent) {
            this.limit = limit;
            this.spent = spent;
        }

        public boolean hasBudget() {
            return cents(limit) > 0;
        }
    }

    private BudgetMath() {
    }

    /** Neutral under 75% of the limit, amber from 75% up to and including 100%, red above. */
    public static Level level(double spent, double limit) {
        long limitCents = cents(limit);
        if (limitCents <= 0) {
            return Level.NONE;
        }
        long spentCents = cents(spent);
        if (spentCents > limitCents) {
            return Level.OVER;
        }
        return spentCents * 100 >= limitCents * 75 ? Level.WARNING : Level.OK;
    }

    /** Spending as a percentage of the limit (not capped); 0 when there is no limit. */
    public static int percentUsed(double spent, double limit) {
        long limitCents = cents(limit);
        return limitCents <= 0 ? 0 : (int) Math.round(cents(spent) * 100.0 / limitCents);
    }

    /** Value for a progress bar: {@link #percentUsed} limited to 0-100. */
    public static int progress(double spent, double limit) {
        return Math.max(0, Math.min(100, percentUsed(spent, limit)));
    }

    /** True when adding {@code amount} to what is already spent would exceed a set limit. */
    public static boolean wouldExceed(double limit, double spentExcludingThis, double amount) {
        long limitCents = cents(limit);
        return limitCents > 0 && cents(spentExcludingThis) + cents(amount) > limitCents;
    }

    public static Overall overall(List<BudgetWithSpent> budgets) {
        double limit = 0;
        double spent = 0;
        for (BudgetWithSpent budget : budgets) {
            if (cents(budget.limitAmount) > 0) {
                limit += budget.limitAmount;
                spent += budget.spent;
            }
        }
        return new Overall(limit, spent);
    }

    private static long cents(double amount) {
        return Math.round(amount * 100);
    }
}
