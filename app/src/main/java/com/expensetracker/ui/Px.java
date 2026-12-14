package com.expensetracker.ui;

import android.content.Context;
import android.util.TypedValue;

/** Unit conversion for custom drawing. */
public final class Px {

    private Px() {
    }

    public static float dp(Context context, float dp) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, context.getResources().getDisplayMetrics());
    }

    public static float sp(Context context, float sp) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, sp, context.getResources().getDisplayMetrics());
    }
}
