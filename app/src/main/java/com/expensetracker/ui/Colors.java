package com.expensetracker.ui;

import android.content.Context;
import android.graphics.Color;

import androidx.core.content.ContextCompat;

import com.expensetracker.R;
import com.expensetracker.budget.BudgetMath;

/** Color lookups shared by lists and charts. */
public final class Colors {

    private Colors() {
    }

    /** Parses a stored {@code #RRGGBB} category color; bad data falls back to gray. */
    public static int parse(String hex) {
        try {
            return Color.parseColor(hex);
        } catch (IllegalArgumentException | NullPointerException e) {
            return Color.GRAY;
        }
    }

    /** Text color for a budget status; readable on the light cards. */
    public static int forLevel(Context context, BudgetMath.Level level) {
        int res;
        switch (level) {
            case OK:
                res = R.color.budget_ok;
                break;
            case WARNING:
                res = R.color.budget_warn;
                break;
            case OVER:
                res = R.color.budget_over;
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
