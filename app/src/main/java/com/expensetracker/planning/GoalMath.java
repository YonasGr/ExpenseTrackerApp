package com.expensetracker.planning;

/** Progress towards a savings goal, in whole cents so rounding never claims a goal early. */
public final class GoalMath {

    private GoalMath() {
    }

    /** Saved share of the target, rounded down and limited to 0-100. */
    public static int percent(double saved, double target) {
        long targetCents = cents(target);
        if (targetCents <= 0) {
            return 0;
        }
        return (int) Math.max(0, Math.min(100, cents(saved) * 100 / targetCents));
    }

    public static boolean isReached(double saved, double target) {
        return cents(target) > 0 && cents(saved) >= cents(target);
    }

    /** What is still missing, never negative. */
    public static double remaining(double saved, double target) {
        return Math.max(0, cents(target) - cents(saved)) / 100.0;
    }

    private static long cents(double amount) {
        return Math.round(amount * 100);
    }
}
