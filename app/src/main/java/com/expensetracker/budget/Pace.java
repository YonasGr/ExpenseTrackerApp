package com.expensetracker.budget;

/**
 * Where a limit stands against the calendar. Pure arithmetic in whole cents, so every screen that
 * says "left" or "a day" agrees.
 */
public final class Pace {

    /** How far above an even pace spending may run before it is pointed out. */
    private static final double SLACK = 0.05;

    public enum Status { OVER, AHEAD, USED_UP, WITHIN }

    private Pace() {
    }

    /**
     * @param day today's day of month for the running month, or 0 for any other month
     */
    public static Status status(double spent, double limit, int day, int daysInMonth) {
        long s = cents(spent);
        long l = cents(limit);
        if (s > l) {
            return Status.OVER;
        }
        if (s == l && l > 0) {
            return Status.USED_UP;
        }
        if (day > 0 && s > cents(evenPace(limit, day, daysInMonth) + limit * SLACK)) {
            return Status.AHEAD;
        }
        return Status.WITHIN;
    }

    /** What would have been spent by the end of {@code day} at the same amount every day. */
    public static double evenPace(double limit, int day, int daysInMonth) {
        return limit * day / daysInMonth;
    }

    /**
     * What can be spent each remaining day, today included, after setting aside entries already
     * scheduled for the rest of the month. Never negative.
     */
    public static double perDay(double limit, double spent, double scheduled,
            int day, int daysInMonth) {
        long free = cents(limit) - cents(spent) - cents(scheduled);
        int days = daysInMonth - day + 1;
        return free <= 0 || days <= 0 ? 0 : (free / days) / 100.0;
    }

    private static long cents(double amount) {
        return Math.round(amount * 100);
    }
}
