package com.expensetracker.ui;

import android.content.Context;
import android.graphics.Paint;
import android.util.TypedValue;

import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.expensetracker.R;

/** Small drawing helpers shared by the chart views. */
final class Ink {
    private Ink() {
    }

    static int color(Context c, int res) {
        return ContextCompat.getColor(c, res);
    }

    static float dp(Context c, float v) {
        return v * c.getResources().getDisplayMetrics().density;
    }

    static Paint fill(Context c, int res) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color(c, res));
        return p;
    }

    static Paint text(Context c, int res, float sp) {
        Paint p = fill(c, res);
        p.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp,
                c.getResources().getDisplayMetrics()));
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(ResourcesCompat.getFont(c, R.font.manrope_semibold));
        return p;
    }
}
