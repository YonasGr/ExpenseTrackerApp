package com.expensetracker.reports;

import com.expensetracker.data.model.DayTypeTotal;
import com.expensetracker.data.model.EntryType;

import java.util.ArrayList;
import java.util.List;

/** Turns per-day, per-type query rows into one {@link DayTotal} for every day of the month. */
public final class TrendBuilder {

    private TrendBuilder() {
    }

    public static List<DayTotal> build(List<DayTypeTotal> rows, int daysInMonth) {
        double[] income = new double[daysInMonth + 1];
        double[] expense = new double[daysInMonth + 1];
        for (DayTypeTotal row : rows) {
            if (row.day < 1 || row.day > daysInMonth) {
                continue;
            }
            if (EntryType.INCOME.equals(row.type)) {
                income[row.day] += row.total;
            } else if (EntryType.EXPENSE.equals(row.type)) {
                expense[row.day] += row.total;
            }
        }
        List<DayTotal> days = new ArrayList<>(daysInMonth);
        for (int day = 1; day <= daysInMonth; day++) {
            days.add(new DayTotal(day, income[day], expense[day]));
        }
        return days;
    }
}
