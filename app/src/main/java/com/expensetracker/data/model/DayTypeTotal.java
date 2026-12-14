package com.expensetracker.data.model;

/** Sum of one type's transactions on one day of a month (query projection). */
public class DayTypeTotal {
    /** Day of month, 1-based. */
    public int day;
    public String type;
    public double total;
}
