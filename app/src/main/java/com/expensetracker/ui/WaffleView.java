package com.expensetracker.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.expensetracker.R;

/** A hundred squares; a colour of 0 is an empty (unspent) square. */
public class WaffleView extends View {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint empty;
    private int[] colors = new int[100];

    public WaffleView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        empty = Ink.fill(context, R.color.outline_variant);
        empty.setStyle(Paint.Style.STROKE);
        empty.setStrokeWidth(Ink.dp(context, 1.5f));
    }

    public void set(int[] squares) {
        colors = squares.clone();
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        setMeasuredDimension(w, w);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float step = getWidth() / 10f;
        float gap = step * 0.16f;
        float radius = step * 0.2f;
        for (int i = 0; i < colors.length; i++) {
            float x = (i % 10) * step + gap / 2;
            float y = (i / 10) * step + gap / 2;
            if (colors[i] == 0) {
                canvas.drawRoundRect(x, y, x + step - gap, y + step - gap, radius, radius, empty);
            } else {
                fill.setColor(colors[i]);
                canvas.drawRoundRect(x, y, x + step - gap, y + step - gap, radius, radius, fill);
            }
        }
    }
}
