package com.expensetracker.budget;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.expensetracker.R;
import com.expensetracker.data.model.BudgetWithSpent;
import com.expensetracker.ui.CategoryIcons;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.RingView;

/**
 * Category budgets as cards: over the limit takes a full-width tinted card, the rest sit two to a
 * row, and a category without a limit has a dashed outline.
 */
public final class BudgetTiles {

    private static final String PAIR = "pair";

    private BudgetTiles() {
    }

    /** @param today day of month in the running month, otherwise 0 */
    public static void add(LinearLayout parent, BudgetWithSpent budget, int today, int days,
            Runnable onClick) {
        Context context = parent.getContext();
        LayoutInflater inflater = LayoutInflater.from(context);
        boolean limited = budget.limitAmount > 0;
        double left = budget.limitAmount - budget.spent;
        boolean over = limited
                && Pace.status(budget.spent, budget.limitAmount, today, days) == Pace.Status.OVER;

        int columns = context.getResources().getConfiguration().screenWidthDp >= 600 ? 2 : 1;
        LinearLayout pair = pair(parent, columns);
        View card = inflater.inflate(R.layout.item_budget_tile, pair, false);
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) card.getLayoutParams();
        params.width = 0;
        params.weight = 1;
        params.setMarginStart(pair.getChildCount() == 0 ? 0 : context.getResources()
                .getDimensionPixelSize(R.dimen.space_sm));
        pair.addView(card, params);
        if (over) {
            card.setBackgroundResource(R.drawable.lg_budget_over);
        }

        RingView ring = card.findViewById(R.id.ring);
        ring.set(limited ? budget.spent / budget.limitAmount : 0,
                limited && today > 0 ? (double) today / days : -1, over);
        CategoryIcons.show((ImageView) card.findViewById(R.id.iv_icon), budget.iconKey);
        ((TextView) card.findViewById(R.id.tv_title)).setText(budget.categoryName);
        TextView value = card.findViewById(R.id.tv_value);
        TextView sub = card.findViewById(R.id.tv_sub);
        if (!limited) {
            card.setBackgroundResource(R.drawable.lg_budget_none);
            value.setText(MoneyFormatter.format(budget.spent));
            sub.setText(R.string.ledger_set_limit);
        } else {
            value.setText(context.getString(over
                    ? R.string.ledger_over_by : R.string.ledger_left_amount,
                    MoneyFormatter.format(Math.abs(left))));
            sub.setText(context.getString(R.string.ledger_row_of,
                    MoneyFormatter.format(budget.spent),
                    MoneyFormatter.format(budget.limitAmount)));
        }
        card.setOnClickListener(v -> onClick.run());
    }

    /** The last row if it still has room, otherwise a new one. */
    private static LinearLayout pair(LinearLayout parent, int columns) {
        View last = parent.getChildCount() == 0
                ? null : parent.getChildAt(parent.getChildCount() - 1);
        if (last != null && PAIR.equals(last.getTag())
                && ((LinearLayout) last).getChildCount() < columns) {
            return (LinearLayout) last;
        }
        LinearLayout pair = new LinearLayout(parent.getContext());
        pair.setTag(PAIR);
        pair.setWeightSum(columns);
        pair.setBaselineAligned(false);
        parent.addView(pair, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return pair;
    }
}
