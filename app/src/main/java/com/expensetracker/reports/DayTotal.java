package com.expensetracker.reports;

/** Income and expense totals for one day of a month, the points of the trend chart. */
public final class DayTotal {

    /** Day of month, 1-based. */
    public final int day;
    public final double income;
    public final double expense;

    public DayTotal(int day, double income, double expense) {
        this.day = day;
        this.income = income;
        this.expense = expense;
    }
}
