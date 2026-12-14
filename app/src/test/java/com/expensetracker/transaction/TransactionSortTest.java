package com.expensetracker.transaction;

import static org.junit.Assert.assertEquals;

import com.expensetracker.data.entity.Transaction;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.TransactionWithCategory;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Sorting the list and the line that sums it up (T-33, T-34). */
public class TransactionSortTest {

    private static TransactionWithCategory row(long id, String type, double amount, long date) {
        TransactionWithCategory row = new TransactionWithCategory();
        row.transaction = new Transaction();
        row.transaction.id = id;
        row.transaction.type = type;
        row.transaction.amount = amount;
        row.transaction.date = date;
        return row;
    }

    /** As the queries return it: newest first. */
    private final List<TransactionWithCategory> rows = Arrays.asList(
            row(4, EntryType.EXPENSE, 50, 300),
            row(3, EntryType.INCOME, 900, 200),
            row(2, EntryType.EXPENSE, 50, 200),
            row(1, EntryType.EXPENSE, 10, 100));

    private void assertOrder(TransactionSort sort, long... ids) {
        List<TransactionWithCategory> sorted = sort.apply(rows);
        assertEquals(ids.length, sorted.size());
        for (int i = 0; i < ids.length; i++) {
            assertEquals(ids[i], sorted.get(i).transaction.id);
        }
    }

    @Test
    public void sortsByDateAndAmountKeepingTiesInOrder() {
        assertOrder(TransactionSort.NEWEST, 4, 3, 2, 1);
        assertOrder(TransactionSort.OLDEST, 1, 3, 2, 4);
        assertOrder(TransactionSort.HIGHEST, 3, 4, 2, 1);
        assertOrder(TransactionSort.LOWEST, 1, 4, 2, 3);
    }

    @Test
    public void totalsCountRowsAndSubtractExpenses() {
        ListTotals totals = ListTotals.of(rows);
        assertEquals(4, totals.count);
        assertEquals(790.0, totals.net, 0.001);
        assertEquals(0, ListTotals.of(Collections.emptyList()).count);
    }
}
