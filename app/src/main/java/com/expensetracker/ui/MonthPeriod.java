package com.expensetracker.ui;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;

/**
 * A calendar month in the device time zone: the unit every summary, budget and filter works in.
 * Boundaries are inclusive millisecond ranges, so a transaction at the first instant of the month
 * or on its last day is always included.
 */
public final class MonthPeriod {

    private static final String[] NAMES = {
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"};

    private final int year;
    /** 1 to 12. */
    private final int month;

    private MonthPeriod(int year, int month) {
        this.year = year;
        this.month = month;
    }

    public static MonthPeriod of(int year, int month) {
        if (month < 1 || month > 12) {
            throw new IllegalArgumentException("month must be 1-12: " + month);
        }
        return new MonthPeriod(year, month);
    }

    public static MonthPeriod containing(long epochMillis) {
        Calendar c = new GregorianCalendar();
        c.setTimeInMillis(epochMillis);
        return new MonthPeriod(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1);
    }

    public static MonthPeriod current() {
        return containing(System.currentTimeMillis());
    }

    public int startYear() {
        return year;
    }

    /** The month as {@link Calendar#MONTH} expects it: 0 for January. */
    public int startMonthZeroBased() {
        return month - 1;
    }

    public MonthPeriod previous() {
        return month == 1 ? new MonthPeriod(year - 1, 12) : new MonthPeriod(year, month - 1);
    }

    public MonthPeriod next() {
        return month == 12 ? new MonthPeriod(year + 1, 1) : new MonthPeriod(year, month + 1);
    }

    /** First millisecond of the month. */
    public long startMillis() {
        Calendar c = new GregorianCalendar();
        c.clear();
        c.set(year, month - 1, 1, 0, 0, 0);
        return c.getTimeInMillis();
    }

    /** Last millisecond of the month (inclusive). */
    public long endMillis() {
        return next().startMillis() - 1;
    }

    /** Last millisecond of a day of this month; days past the end mean the month's last day. */
    public long endOfDay(int day) {
        return Dates.startOfDay(year, month - 1, Math.min(day, daysInMonth()) + 1) - 1;
    }

    public int daysInMonth() {
        Calendar c = new GregorianCalendar(year, month - 1, 1);
        return c.getActualMaximum(Calendar.DAY_OF_MONTH);
    }

    /** Storage key such as {@code 2026-12}. */
    public String yearMonth() {
        return String.format(Locale.US, "%04d-%02d", year, month);
    }

    /** Display text such as {@code December 2026}. */
    public String label() {
        return NAMES[month - 1] + " " + year;
    }

    /** The month alone, such as {@code December}, for where the year is obvious. */
    public String monthName() {
        return NAMES[month - 1];
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof MonthPeriod)) {
            return false;
        }
        MonthPeriod that = (MonthPeriod) other;
        return year == that.year && month == that.month;
    }

    @Override
    public int hashCode() {
        return 31 * year + month;
    }

    @Override
    public String toString() {
        return yearMonth();
    }
}
