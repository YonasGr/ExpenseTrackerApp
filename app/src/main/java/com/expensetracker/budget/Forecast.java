package com.expensetracker.budget;

/**
 * Where the month is heading. Rent and other large one-off bills are counted once; only everyday
 * spending is assumed to carry on at the same daily rate.
 */
public final class Forecast {
    /** Fewer days than this is too little to project from. */
    public static final int FIRST_DAY = 5;
    private static final double ONE_OFF_SHARE = 0.2;

    private Forecast() {
    }

    public static boolean isOneOff(String category, double amount, double limit) {
        return "Rent".equalsIgnoreCase(category) || (limit > 0 && amount >= limit * ONE_OFF_SHARE);
    }

    public static double monthEnd(double spent, double oneOff, int day, int daysInMonth) {
        if (day <= 0 || day >= daysInMonth) {
            return spent;
        }
        double everyday = Math.max(0, spent - oneOff);
        return spent + everyday / day * (daysInMonth - day);
    }
}
