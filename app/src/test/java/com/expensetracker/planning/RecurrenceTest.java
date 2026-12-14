package com.expensetracker.planning;

import static org.junit.Assert.assertEquals;

import com.expensetracker.data.model.Frequency;
import com.expensetracker.ui.Dates;

import org.junit.Test;

/** Due dates of repeating entries (T-80). */
public class RecurrenceTest {

    private static long date(int year, int month, int day) {
        return Dates.startOfDay(year, month - 1, day);
    }

    private static void assertSequence(String frequency, long... dates) {
        for (int i = 1; i < dates.length; i++) {
            assertEquals(Dates.format(dates[i]),
                    Dates.format(Recurrence.next(frequency, dates[0], dates[i - 1])));
            assertEquals(dates[i], Recurrence.next(frequency, dates[0], dates[i - 1]));
        }
    }

    @Test
    public void dailyAndWeeklyCrossMonthsAndYears() {
        assertSequence(Frequency.DAILY, date(2026, 12, 30), date(2026, 12, 31), date(2027, 1, 1));
        assertSequence(Frequency.WEEKLY, date(2026, 12, 21), date(2026, 12, 28), date(2027, 1, 4));
    }

    @Test
    public void monthlyOnThe31stUsesShortMonthEndsAndThenReturnsToThe31st() {
        assertSequence(Frequency.MONTHLY, date(2026, 12, 31), date(2027, 1, 31),
                date(2027, 2, 28), date(2027, 3, 31), date(2027, 4, 30), date(2027, 5, 31));
    }

    @Test
    public void yearlyOnLeapDayReturnsToLeapDay() {
        assertSequence(Frequency.YEARLY, date(2024, 2, 29), date(2025, 2, 28),
                date(2026, 2, 28), date(2027, 2, 28), date(2028, 2, 29));
    }

    @Test
    public void countsOccurrencesUpToAndIncludingTheDay() {
        long start = date(2026, 10, 14);
        assertEquals(3, Recurrence.countUpTo(Frequency.MONTHLY, start, date(2026, 12, 14)));
        assertEquals(2, Recurrence.countUpTo(Frequency.MONTHLY, start, date(2026, 12, 13)));
        assertEquals(0, Recurrence.countUpTo(Frequency.MONTHLY, start, date(2026, 10, 13)));
    }

    @Test
    public void findsTheFirstOccurrenceOnOrAfterADay() {
        long start = date(2026, 9, 1);
        assertEquals(date(2026, 12, 1),
                Recurrence.onOrAfter(Frequency.MONTHLY, start, start, date(2026, 11, 2)));
        assertEquals(date(2026, 11, 1),
                Recurrence.onOrAfter(Frequency.MONTHLY, start, start, date(2026, 11, 1)));
    }
}
