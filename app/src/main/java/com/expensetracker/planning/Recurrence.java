package com.expensetracker.planning;

import com.expensetracker.data.model.Frequency;

import java.util.Calendar;
import java.util.GregorianCalendar;

/** Date rules for recurring entries. Works on local midnights, like every transaction date. */
public final class Recurrence {

    private Recurrence() {
    }

    /**
     * The occurrence that follows {@code current}. Months and years are counted from
     * {@code start}, so a rule that begins on the 31st falls on the last day of shorter months and
     * returns to the 31st afterwards.
     */
    public static long next(String frequency, long start, long current) {
        Calendar date = new GregorianCalendar();
        switch (frequency) {
            case Frequency.DAILY:
                date.setTimeInMillis(current);
                date.add(Calendar.DAY_OF_MONTH, 1);
                break;
            case Frequency.WEEKLY:
                date.setTimeInMillis(current);
                date.add(Calendar.DAY_OF_MONTH, 7);
                break;
            case Frequency.YEARLY:
                date.setTimeInMillis(start);
                date.add(Calendar.YEAR, monthsBetween(start, current) / 12 + 1);
                break;
            case Frequency.MONTHLY:
                date.setTimeInMillis(start);
                date.add(Calendar.MONTH, monthsBetween(start, current) + 1);
                break;
            default:
                throw new IllegalArgumentException("Unknown frequency " + frequency);
        }
        return date.getTimeInMillis();
    }

    /** The first occurrence on or after {@code day}, starting the search at {@code next}. */
    public static long onOrAfter(String frequency, long start, long next, long day) {
        long date = next;
        while (date < day) {
            date = next(frequency, start, date);
        }
        return date;
    }

    /** How many occurrences fall from {@code start} up to and including {@code day}. */
    public static int countUpTo(String frequency, long start, long day) {
        int count = 0;
        for (long date = start; date <= day; date = next(frequency, start, date)) {
            count++;
        }
        return count;
    }

    private static int monthsBetween(long from, long to) {
        Calendar a = new GregorianCalendar();
        a.setTimeInMillis(from);
        Calendar b = new GregorianCalendar();
        b.setTimeInMillis(to);
        return (b.get(Calendar.YEAR) - a.get(Calendar.YEAR)) * 12
                + b.get(Calendar.MONTH) - a.get(Calendar.MONTH);
    }
}
