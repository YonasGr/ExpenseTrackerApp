package com.expensetracker.reports;

import android.view.View;
import android.widget.TextView;

import com.expensetracker.R;
import com.expensetracker.ui.MonthPeriod;

/** Puts a {@link SpendingComparison} into words on the totals card. */
final class ComparisonText {

    private ComparisonText() {
    }

    /** @param month the month on screen; the current one is only compared up to today */
    static void show(TextView view, SpendingComparison comparison, MonthPeriod month) {
        boolean soFar = month.equals(MonthPeriod.current());
        String previous = month.previous().monthName();
        view.setVisibility(View.VISIBLE);
        switch (comparison.trend) {
            case LOWER:
                view.setText(view.getResources().getString(soFar
                        ? R.string.comparison_lower_so_far : R.string.comparison_lower,
                        comparison.percent, previous));
                break;
            case HIGHER:
                view.setText(view.getResources().getString(soFar
                        ? R.string.comparison_higher_so_far : R.string.comparison_higher,
                        comparison.percent, previous));
                break;
            case SAME:
                view.setText(view.getResources().getString(soFar
                        ? R.string.comparison_same_so_far : R.string.comparison_same, previous));
                break;
            default:
                view.setVisibility(View.GONE);
                break;
        }
    }
}
