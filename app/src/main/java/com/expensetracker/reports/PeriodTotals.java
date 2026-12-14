package com.expensetracker.reports;

import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.TypeTotal;

import java.util.List;

/** Income, expense and balance for a period (FR-5.1). The balance is derived, never stored. */
public final class PeriodTotals {

    public final double income;
    public final double expense;
    /** False when the period has no transactions at all, which drives the empty state (FR-5.8). */
    public final boolean hasTransactions;

    private PeriodTotals(double income, double expense, boolean hasTransactions) {
        this.income = income;
        this.expense = expense;
        this.hasTransactions = hasTransactions;
    }

    public static PeriodTotals from(List<TypeTotal> rows) {
        double income = 0;
        double expense = 0;
        for (TypeTotal row : rows) {
            if (EntryType.INCOME.equals(row.type)) {
                income += row.total;
            } else if (EntryType.EXPENSE.equals(row.type)) {
                expense += row.total;
            }
        }
        return new PeriodTotals(income, expense, !rows.isEmpty());
    }

    public double balance() {
        return income - expense;
    }
}
