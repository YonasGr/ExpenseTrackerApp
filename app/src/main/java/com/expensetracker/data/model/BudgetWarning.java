package com.expensetracker.data.model;

/** Raised when saving an expense would push its category past the monthly limit (FR-4.8). */
public final class BudgetWarning {

    public final String categoryName;
    public final double limit;
    public final double projectedSpent;

    public BudgetWarning(String categoryName, double limit, double projectedSpent) {
        this.categoryName = categoryName;
        this.limit = limit;
        this.projectedSpent = projectedSpent;
    }
}
