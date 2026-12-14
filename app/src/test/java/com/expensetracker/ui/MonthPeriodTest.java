package com.expensetracker.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.TimeZone;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class MonthPeriodTest {

    private TimeZone original;

    @Before
    public void useAddisAbabaTime() {
        original = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("Africa/Addis_Ababa"));
    }

    @After
    public void restoreTimeZone() {
        TimeZone.setDefault(original);
    }

    @Test
    public void yearMonthAndLabel() {
        MonthPeriod december = MonthPeriod.of(2026, 12);
        assertEquals("2026-12", december.yearMonth());
        assertEquals("December 2026", december.label());
        assertEquals("2026-03", MonthPeriod.of(2026, 3).yearMonth());
    }

    @Test
    public void navigatesAcrossYearBoundaries() {
        assertEquals(MonthPeriod.of(2027, 1), MonthPeriod.of(2026, 12).next());
        assertEquals(MonthPeriod.of(2025, 12), MonthPeriod.of(2026, 1).previous());
    }

    @Test
    public void daysInMonthHandlesLeapYears() {
        assertEquals(31, MonthPeriod.of(2026, 12).daysInMonth());
        assertEquals(28, MonthPeriod.of(2026, 2).daysInMonth());
        assertEquals(29, MonthPeriod.of(2028, 2).daysInMonth());
    }

    @Test
    public void rangeIncludesFirstAndLastDayAndExcludesNeighbours() {
        MonthPeriod month = MonthPeriod.of(2026, 12);
        long firstDay = Dates.startOfDay(2026, 11, 1);
        long lastDay = Dates.startOfDay(2026, 11, 31);
        long previousMonthLastDay = Dates.startOfDay(2026, 10, 30);
        long nextMonthFirstDay = Dates.startOfDay(2027, 0, 1);

        assertTrue(firstDay >= month.startMillis() && firstDay <= month.endMillis());
        assertTrue(lastDay >= month.startMillis() && lastDay <= month.endMillis());
        assertTrue(previousMonthLastDay < month.startMillis());
        assertTrue(nextMonthFirstDay > month.endMillis());
        assertEquals(month.next().startMillis(), month.endMillis() + 1);
    }

    @Test
    public void containingFindsTheMonthOfAnInstant() {
        assertEquals(MonthPeriod.of(2026, 12), MonthPeriod.containing(Dates.startOfDay(2026, 11, 14)));
        assertEquals(MonthPeriod.of(2027, 1), MonthPeriod.containing(Dates.startOfDay(2027, 0, 1)));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsInvalidMonth() {
        MonthPeriod.of(2026, 13);
    }

    @Test
    public void endOfDayIsTheLastInstantOfThatDayAndNeverLeavesTheMonth() {
        MonthPeriod november = MonthPeriod.of(2026, 11);
        assertEquals(Dates.startOfDay(2026, 10, 15) - 1, november.endOfDay(14));
        assertEquals(november.endMillis(), november.endOfDay(30));
        assertEquals(november.endMillis(), november.endOfDay(31));
    }
}
