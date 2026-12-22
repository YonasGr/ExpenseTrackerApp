package com.expensetracker.planning;

import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.RecurringWithCategory;

import java.util.List;
import java.util.Set;

/** Money already promised by repeating entries. */
public final class Upcoming {

    private Upcoming() {
    }

    /** Scheduled expenses from each rule's next date up to {@code end}, in the given categories. */
    public static double expenses(List<RecurringWithCategory> rules, Set<Long> categories,
            long end) {
        double total = 0;
        for (RecurringWithCategory item : rules) {
            if (!item.rule.active || !EntryType.EXPENSE.equals(item.rule.type)
                    || !categories.contains(item.rule.categoryId)) {
                continue;
            }
            for (long date = item.rule.nextDate; date <= end;
                    date = Recurrence.next(item.rule.frequency, item.rule.startDate, date)) {
                total += item.rule.amount;
            }
        }
        return total;
    }
}
