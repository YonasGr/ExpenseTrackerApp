package com.expensetracker.reports;

import static org.junit.Assert.assertEquals;

import com.expensetracker.reports.SpendingComparison.Trend;

import org.junit.Test;

/** This month against last month (T-59). */
public class SpendingComparisonTest {

    private static void assertComparison(Trend trend, int percent, double now, double before) {
        SpendingComparison comparison = SpendingComparison.of(now, before);
        assertEquals(trend, comparison.trend);
        assertEquals(percent, comparison.percent);
    }

    @Test
    public void reportsTheSizeAndDirectionOfTheChange() {
        assertComparison(Trend.LOWER, 20, 800, 1000);
        assertComparison(Trend.HIGHER, 150, 2500, 1000);
        assertComparison(Trend.LOWER, 100, 0, 1000);
        assertComparison(Trend.SAME, 0, 1000, 1000);
        assertComparison(Trend.SAME, 0, 1001, 1000); // rounds to zero
    }

    @Test
    public void hasNothingToSayWithoutEarlierSpending() {
        assertComparison(Trend.NONE, 0, 500, 0);
    }
}
