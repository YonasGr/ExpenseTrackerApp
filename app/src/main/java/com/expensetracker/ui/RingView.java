package com.expensetracker.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.expensetracker.R;

/** A three-quarter gauge with an optional tick for today. Text beside it says the same. */
public class RingView extends View {

    private static final float START = 135;
    private static final float SWEEP = 270;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    private float fraction;
    private float marker = -1;
    private boolean attention;

    public RingView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    /** @param marker 0 to 1 for the tick, or -1 for none */
    public void set(double fraction, double marker, boolean attention) {
        this.fraction = (float) Math.max(0, Math.min(1, fraction));
        this.marker = (float) Math.min(1, marker);
        this.attention = attention;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float stroke = Math.min(getWidth(), getHeight()) * 0.11f;
        float inset = stroke / 2 + 2 * density;
        float right = getWidth() - inset;
        float bottom = getHeight() - inset;
        paint.setStrokeWidth(stroke);
        paint.setColor(ContextCompat.getColor(getContext(), R.color.rule));
        canvas.drawArc(inset, inset, right, bottom, START, SWEEP, false, paint);
        if (fraction > 0) {
            paint.setColor(ContextCompat.getColor(getContext(),
                    attention ? R.color.negative : R.color.primary));
            canvas.drawArc(inset, inset, right, bottom, START, SWEEP * fraction, false, paint);
        }
        if (marker >= 0) {
            paint.setStrokeWidth(stroke + 4 * density);
            paint.setColor(ContextCompat.getColor(getContext(), R.color.on_surface));
            canvas.drawArc(inset, inset, right, bottom, START + SWEEP * marker - 1, 2,
                    false, paint);
        }
    }
}
