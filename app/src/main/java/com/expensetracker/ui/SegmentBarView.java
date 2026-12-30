package com.expensetracker.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.expensetracker.R;

/** A bar of blocks (or one solid bar), with an optional extra part and a pace tick. */
public class SegmentBarView extends View {
    private final Paint track;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint extra;
    private final Paint tick;
    private int segments = 30;
    private double value;
    private double added;
    private double marker = -1;

    public SegmentBarView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        track = Ink.fill(context, R.color.track);
        extra = Ink.fill(context, R.color.amber);
        tick = Ink.fill(context, R.color.on_surface);
        fill.setColor(Ink.color(context, R.color.primary));
    }

    /** Fractions of the whole, 0 to 1; a negative pace hides the tick. */
    public void set(int blocks, double part, double extraPart, double pace, int color) {
        segments = Math.max(1, blocks);
        value = Math.max(0, Math.min(1, part));
        added = Math.max(0, Math.min(1 - value, extraPart));
        marker = pace;
        fill.setColor(color);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float tall = getHeight();
        float inset = marker >= 0 ? tall * 0.2f : 0;
        float radius = segments == 1 ? (tall - inset * 2) / 2 : Ink.dp(getContext(), 2);
        float gap = segments == 1 ? 0 : Ink.dp(getContext(), 2);
        float step = (getWidth() + gap) / segments;
        if (segments == 1) {
            float w = getWidth();
            canvas.drawRoundRect(0, 0, w, tall, radius, radius, track);
            if (added > 0) {
                canvas.drawRoundRect(0, 0, (float) (w * (value + added)), tall,
                        radius, radius, extra);
            }
            if (value > 0) {
                canvas.drawRoundRect(0, 0, (float) (w * value), tall, radius, radius, fill);
            }
            return;
        }
        int on = (int) Math.ceil(value * segments - 1e-6);
        for (int i = 0; i < segments; i++) {
            canvas.drawRoundRect(i * step, inset, i * step + step - gap, tall - inset,
                    radius, radius, i < on ? fill : track);
        }
        if (marker >= 0) {
            float x = (float) Math.min(marker, 1) * (getWidth() - step);
            x = Math.round(x / step) * step;
            canvas.drawRoundRect(x, 0, x + step - gap, tall, radius, radius, tick);
        }
    }
}
