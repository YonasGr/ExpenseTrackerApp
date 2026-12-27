package com.expensetracker.ui;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.Locale;

/** Date helpers. Manual entries use local midnight; imported entries can keep their exact time. */
public final class Dates {

    private Dates() {
    }

    /** Local midnight of the given day; {@code monthZeroBased} follows {@link Calendar#MONTH}. */
    public static long startOfDay(int year, int monthZeroBased, int day) {
        Calendar c = new GregorianCalendar();
        c.clear();
        c.set(year, monthZeroBased, day, 0, 0, 0);
        return c.getTimeInMillis();
    }

    public static long today() {
        Calendar c = new GregorianCalendar();
        return startOfDay(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
    }

    /** Local midnight for any transaction timestamp, including messages with an exact time. */
    public static long startOfDay(long epochMillis) {
        Calendar c = new GregorianCalendar();
        c.setTimeInMillis(epochMillis);
        return startOfDay(c.get(Calendar.YEAR), c.get(Calendar.MONTH),
                c.get(Calendar.DAY_OF_MONTH));
    }

    /** Text such as {@code Dec 14, 2026}. */
    public static String format(long epochMillis) {
        return new SimpleDateFormat("MMM d, yyyy", Locale.US).format(new Date(epochMillis));
    }
}
