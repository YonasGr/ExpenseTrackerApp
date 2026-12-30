package com.expensetracker.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.expensetracker.R;

/** One bar per day; the highlighted bar is today. A day with nothing is a low stub. */
public class DailyBarsView extends View {
    private final Paint bar;
    private final Paint now;
    private double[] values = new double[0];
    private int highlight = -1;

    public DailyBarsView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        // android:tag="ink" draws dark bars on white (Reports sparkline).
        boolean ink = "ink".equals(getTag());
        bar = Ink.fill(context, ink ? R.color.primary : R.color.green_bar);
        now = Ink.fill(context, ink ? R.color.primary : R.color.lime);
    }

    public void set(double[] days, int highlightIndex) {
        values = days.clone();
        highlight = highlightIndex;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int n = values.length;
        if (n == 0) {
            return;
        }
        double max = 0;
        for (double v : values) {
            max = Math.max(max, v);
        }
        float step = getWidth() / (float) n;
        float width = step * 0.72f;
        float stub = Ink.dp(getContext(), 4);
        float radius = Math.min(width / 2, Ink.dp(getContext(), 3));
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        for (int i = 0; i < n; i++) {
            float h = max <= 0 ? stub
                    : Math.max(stub, (float) (values[i] / max * getHeight()));
            float left = (rtl ? n - 1 - i : i) * step + (step - width) / 2;
            canvas.drawRoundRect(left, getHeight() - h, left + width, getHeight(),
                    radius, radius, i == highlight ? now : bar);
        }
    }
}
