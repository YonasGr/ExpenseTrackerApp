package com.expensetracker.budget;

import android.widget.LinearLayout;
import android.view.View;

import com.expensetracker.R;
import com.expensetracker.data.model.BudgetWithSpent;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.Rows;

/** Renders category limits as comparable ledger rows instead of isolated dashboard tiles. */
public final class BudgetTiles {

    private BudgetTiles() {
    }

    /** @param today day of month in the running month, otherwise 0 */
    public static void add(LinearLayout parent, BudgetWithSpent budget, int today, int days,
            Runnable onClick) {
        boolean limited = budget.limitAmount > 0;
        Pace.Status status = limited
                ? Pace.status(budget.spent, budget.limitAmount, today, days) : null;
        boolean over = status == Pace.Status.OVER;

        String detail;
        String value;
        if (limited) {
            detail = parent.getContext().getString(R.string.budget_amounts,
                    MoneyFormatter.format(budget.spent), MoneyFormatter.format(budget.limitAmount));
            double difference = Math.abs(budget.limitAmount - budget.spent);
            value = parent.getContext().getString(over
                    ? R.string.ledger_over_by : R.string.ledger_left_amount,
                    MoneyFormatter.format(difference));
        } else {
            detail = parent.getContext().getString(R.string.budget_no_limit);
            value = MoneyFormatter.format(budget.spent);
        }

        View row = Rows.add(parent, budget.categoryName, detail, value, onClick);
        Rows.icon(row, budget.iconKey, false);
        if (over) {
            Rows.color(row, R.id.tv_value, R.color.negative);
        }
        if (limited) {
            Rows.bar(row, budget.spent / budget.limitAmount,
                    today > 0 ? (double) today / days : -1, over);
        }
    }
}
