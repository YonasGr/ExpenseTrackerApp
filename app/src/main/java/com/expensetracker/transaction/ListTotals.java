package com.expensetracker.transaction;

import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.TransactionWithCategory;

import java.util.List;

/** Count and signed sum of the rows on screen, for the line above the list. */
public final class ListTotals {

    public final int count;
    /** Income minus expenses, so a list of expenses only has a negative total. */
    public final double net;

    private ListTotals(int count, double net) {
        this.count = count;
        this.net = net;
    }

    public static ListTotals of(List<TransactionWithCategory> rows) {
        double net = 0;
        for (TransactionWithCategory row : rows) {
            boolean income = EntryType.INCOME.equals(row.transaction.type);
            net += income ? row.transaction.amount : -row.transaction.amount;
        }
        return new ListTotals(rows.size(), net);
    }
}
