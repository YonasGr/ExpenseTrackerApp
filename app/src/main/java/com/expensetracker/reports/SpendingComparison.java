package com.expensetracker.reports;

/** This month's spending against the month before (FR-5.9), as a whole percentage. */
public final class SpendingComparison {

    public enum Trend {
        /** Nothing was spent in the earlier period, so there is nothing to compare with. */
        NONE, LOWER, SAME, HIGHER
    }

    public final Trend trend;
    /** Size of the change, never negative. */
    public final int percent;

    private SpendingComparison(Trend trend, int percent) {
        this.trend = trend;
        this.percent = percent;
    }

    public static SpendingComparison none() {
        return new SpendingComparison(Trend.NONE, 0);
    }

    public static SpendingComparison of(double current, double previous) {
        if (Math.round(previous * 100) <= 0) {
            return none();
        }
        int change = (int) Math.round((current - previous) * 100 / previous);
        if (change == 0) {
            return new SpendingComparison(Trend.SAME, 0);
        }
        return new SpendingComparison(change < 0 ? Trend.LOWER : Trend.HIGHER, Math.abs(change));
    }
}
