package com.expensetracker.reports;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.expensetracker.data.model.DayTypeTotal;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.TypeTotal;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

public class ReportsMathTest {

    private static TypeTotal typeTotal(String type, double total) {
        TypeTotal t = new TypeTotal();
        t.type = type;
        t.total = total;
        return t;
    }

    private static DayTypeTotal dayTotal(int day, String type, double total) {
        DayTypeTotal d = new DayTypeTotal();
        d.day = day;
        d.type = type;
        d.total = total;
        return d;
    }

    @Test
    public void totalsAndBalance() {
        PeriodTotals totals = PeriodTotals.from(Arrays.asList(
                typeTotal(EntryType.INCOME, 5000), typeTotal(EntryType.EXPENSE, 1250.5)));

        assertEquals(5000.0, totals.income, 0.0);
        assertEquals(1250.5, totals.expense, 0.0);
        assertEquals(3749.5, totals.balance(), 1e-9);
        assertTrue(totals.hasTransactions);
    }

    @Test
    public void balanceCanBeNegative() {
        PeriodTotals totals = PeriodTotals.from(
                Collections.singletonList(typeTotal(EntryType.EXPENSE, 80)));

        assertEquals(-80.0, totals.balance(), 0.0);
    }

    @Test
    public void emptyPeriodHasNoTransactions() {
        PeriodTotals totals = PeriodTotals.from(Collections.<TypeTotal>emptyList());

        assertFalse(totals.hasTransactions);
        assertEquals(0.0, totals.balance(), 0.0);
    }

    @Test
    public void trendHasOneEntryPerDayAndAccumulatesSameDayRows() {
        List<DayTotal> days = TrendBuilder.build(Arrays.asList(
                dayTotal(1, EntryType.INCOME, 1000),
                dayTotal(1, EntryType.EXPENSE, 40),
                dayTotal(31, EntryType.EXPENSE, 60),
                dayTotal(31, EntryType.EXPENSE, 15)), 31);

        assertEquals(31, days.size());
        assertEquals(1, days.get(0).day);
        assertEquals(1000.0, days.get(0).income, 0.0);
        assertEquals(40.0, days.get(0).expense, 0.0);
        assertEquals(0.0, days.get(14).income, 0.0);
        assertEquals(75.0, days.get(30).expense, 0.0);
    }

    @Test
    public void trendIgnoresRowsOutsideTheMonth() {
        List<DayTotal> days = TrendBuilder.build(
                Collections.singletonList(dayTotal(31, EntryType.EXPENSE, 9)), 28);

        assertEquals(28, days.size());
        assertEquals(0.0, days.get(27).expense, 0.0);
    }
}
