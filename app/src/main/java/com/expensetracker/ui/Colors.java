package com.expensetracker.ui;

import android.content.Context;

import androidx.core.content.ContextCompat;

import com.expensetracker.R;
import com.expensetracker.budget.BudgetMath;

/** Budget status colors shared by lists and cards. */
public final class Colors {

    private Colors() {
    }

    /** Text color for a budget status; readable on the cards in both themes. */
    public static int forLevel(Context context, BudgetMath.Level level) {
        int res;
        switch (level) {
            case WARNING:
                res = R.color.budget_warn;
                break;
            case OVER:
                res = R.color.negative;
                break;
            default:
                res = R.color.on_surface_variant;
                break;
        }
        return ContextCompat.getColor(context, res);
    }

    /** Softer version of {@link #forLevel} for filling progress bars. */
    public static int barForLevel(Context context, BudgetMath.Level level) {
        int res;
        switch (level) {
            case WARNING:
                res = R.color.bar_warn;
                break;
            case OVER:
                res = R.color.bar_over;
                break;
            default:
                res = R.color.bar_ok;
                break;
        }
        return ContextCompat.getColor(context, res);
    }
}
