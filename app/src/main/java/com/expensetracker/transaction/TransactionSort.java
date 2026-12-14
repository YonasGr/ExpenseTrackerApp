package com.expensetracker.transaction;

import com.expensetracker.data.model.TransactionWithCategory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Orders for the transaction list (FR-3.10). Entries that tie keep the newest-first order. */
public enum TransactionSort {

    NEWEST((a, b) -> 0),
    OLDEST(Comparator.comparingLong(row -> row.transaction.date)),
    HIGHEST(Comparator.<TransactionWithCategory>comparingDouble(
            row -> row.transaction.amount).reversed()),
    LOWEST(Comparator.comparingDouble(row -> row.transaction.amount));

    private final Comparator<TransactionWithCategory> order;

    TransactionSort(Comparator<TransactionWithCategory> order) {
        this.order = order;
    }

    /** Returns a sorted copy of {@code newestFirst}, the order every query returns. */
    public List<TransactionWithCategory> apply(List<TransactionWithCategory> newestFirst) {
        List<TransactionWithCategory> sorted = new ArrayList<>(newestFirst);
        sorted.sort(order);
        return sorted;
    }
}
