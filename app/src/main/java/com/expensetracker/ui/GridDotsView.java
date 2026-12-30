package com.expensetracker.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.expensetracker.R;

/** A tidy grid of days, lit ones in lime. android:tag="green" for use on a green header. */
public class GridDotsView extends View {
    private final Paint on;
    private final Paint off;
    private final boolean green;
    private boolean[] lit = new boolean[0];
    private int columns = 7;

    public GridDotsView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        green = "green".equals(getTag());
        on = Ink.fill(context, green ? R.color.lime : R.color.green_bar);
        off = Ink.fill(context, green ? R.color.green_bar : R.color.track);
    }

    public void set(boolean[] days, int gridColumns) {
        lit = days.clone();
        columns = gridColumns;
        requestLayout();
        invalidate();
    }

    private float cellHeight(int width) {
        return green ? Ink.dp(getContext(), 12) : Math.min(width / (float) columns,
                Ink.dp(getContext(), 14));
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int rows = (lit.length + columns - 1) / columns;
        setMeasuredDimension(w, Math.round(rows * cellHeight(w)));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float stepY = cellHeight(getWidth());
        float stepX = green ? getWidth() / (float) columns : stepY;
        float gap = Ink.dp(getContext(), green ? 4 : 3);
        for (int i = 0; i < lit.length; i++) {
            float x = (i % columns) * stepX;
            float y = (i / columns) * stepY;
            float r = green ? Ink.dp(getContext(), 3) : (stepY - gap) / 2;
            canvas.drawRoundRect(x, y, x + stepX - gap, y + stepY - gap, r, r,
                    lit[i] ? on : off);
        }
    }
}
