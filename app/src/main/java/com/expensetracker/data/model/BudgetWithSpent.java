package com.expensetracker.data.model;

/** One expense category with its limit and spending for a month (query projection). */
public class BudgetWithSpent {
    public long categoryId;
    public String categoryName;
    public String colorHex;
    /** Zero when no limit is set for the month. */
    public double limitAmount;
    public double spent;
}
