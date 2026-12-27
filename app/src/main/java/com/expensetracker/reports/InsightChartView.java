package com.expensetracker.reports;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.interpolator.view.animation.FastOutSlowInInterpolator;

import com.expensetracker.R;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.Motion;

/**
 * Animated studio chart supporting rounded-cap segmented donuts and rounded-top bar charts
 * with subtle gridlines.
 */
public class InsightChartView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcRect = new RectF();
    private final RectF barRect = new RectF();
    private final Path barPath = new Path();
    private final float density = getResources().getDisplayMetrics().density;
    private final float sp = getResources().getDisplayMetrics().scaledDensity;

    private float[] values = new float[0];
    private String[] labels;
    private int[] colors;
    private boolean ring;
    private float progress = 1f;
    private ValueAnimator animator;

    public InsightChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(1f * density);
        gridPaint.setPathEffect(new DashPathEffect(new float[] {4 * density, 4 * density}, 0));
    }

    void bars(float[] values, String[] labels, int... colors) {
        this.labels = labels;
        show(values, colors, false);
        StringBuilder spoken = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            spoken.append(labels[i]).append(' ')
                    .append(MoneyFormatter.format(values[i])).append(". ");
        }
        setContentDescription(spoken);
    }

    void donut(float[] values, int[] colors) {
        show(values, colors, true);
    }

    private void show(float[] values, int[] colors, boolean ring) {
        this.values = values;
        this.colors = colors;
        this.ring = ring;
        if (animator != null) {
            animator.cancel();
        }
        if (!Motion.enabled()) {
            progress = 1f;
            invalidate();
            return;
        }
        progress = 0f;
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(520);
        animator.setInterpolator(new FastOutSlowInInterpolator());
        animator.addUpdateListener(a -> {
            progress = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        float max = 0;
        float total = 0;
        for (float value : values) {
            max = Math.max(max, value);
            total += value;
        }
        if (ring) {
            drawDonut(canvas, total);
        } else {
            drawBars(canvas, max);
        }
    }

    private void drawDonut(Canvas canvas, float total) {
        float stroke = 15 * density;
        float pad = stroke / 2f + 2 * density;
        arcRect.set(pad, pad, getWidth() - pad, getHeight() - pad);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(ContextCompat.getColor(getContext(), R.color.track));
        canvas.drawArc(arcRect, 0, 360, false, paint);

        int nonZero = 0;
        float topSlice = 0;
        for (float v : values) {
            if (v > 0) {
                nonZero++;
                topSlice = Math.max(topSlice, v);
            }
        }
        float gapDeg = nonZero > 1 ? 7f : 0f;
        float start = -90f;
        for (int i = 0; i < values.length && total > 0; i++) {
            if (values[i] <= 0) {
                continue;
            }
            float rawSweep = (values[i] / total) * 360f * progress;
            float sweep = Math.max(2f, rawSweep - gapDeg);
            paint.setColor(colors[i % colors.length]);
            canvas.drawArc(arcRect, start + gapDeg / 2f, sweep, false, paint);
            start += (values[i] / total) * 360f;
        }

        if (total > 0) {
            int topPct = Math.round((topSlice / total) * 100f);
            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextSize(18 * sp);
            paint.setColor(ContextCompat.getColor(getContext(), R.color.on_surface));
            canvas.drawText(topPct + "%", getWidth() / 2f, getHeight() / 2f + 2 * density, paint);

            paint.setTypeface(Typeface.DEFAULT);
            paint.setTextSize(10 * sp);
            paint.setColor(ContextCompat.getColor(getContext(), R.color.on_surface_variant));
            canvas.drawText("TOP", getWidth() / 2f, getHeight() / 2f + 15 * density, paint);
        }
    }

    private void drawBars(Canvas canvas, float max) {
        if (values.length == 0) {
            return;
        }
        float slot = (float) getWidth() / values.length;
        float base = getHeight() - 22 * density;
        float topPad = 20 * density;
        float tallest = Math.max(1f, base - topPad);

        gridPaint.setColor(ContextCompat.getColor(getContext(), R.color.outline_variant));
        float midY = topPad + tallest * 0.5f;
        canvas.drawLine(0, midY, getWidth(), midY, gridPaint);
        canvas.drawLine(0, base, getWidth(), base, gridPaint);

        paint.setTextAlign(Paint.Align.CENTER);
        float radius = 10 * density;

        for (int i = 0; i < values.length; i++) {
            float x = slot * (i + 0.5f);
            float half = Math.min(slot * 0.28f, 26 * density);
            float height = max > 0 ? (values[i] / max) * tallest * progress : 0;
            float top = base - height;

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(colors[i % colors.length]);
            if (colors.length == 1 && values[i] < max) {
                paint.setAlpha(135);
            } else {
                paint.setAlpha(255);
            }

            if (height > 2 * density) {
                barRect.set(x - half, top, x + half, base);
                barPath.reset();
                barPath.addRoundRect(barRect,
                        new float[] {radius, radius, radius, radius, 0, 0, 0, 0},
                        Path.Direction.CW);
                canvas.drawPath(barPath, paint);
            }

            paint.setAlpha(255);
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setColor(ContextCompat.getColor(getContext(), R.color.on_surface));
            paint.setTextSize(10.5f * sp);
            String amount = MoneyFormatter.format(values[i]);
            float wide = paint.measureText(amount);
            if (wide > slot * 0.92f) {
                paint.setTextSize(paint.getTextSize() * slot * 0.92f / wide);
            }
            canvas.drawText(amount, x, Math.max(12 * sp, top - 6 * density), paint);

            paint.setTypeface(Typeface.DEFAULT);
            paint.setColor(ContextCompat.getColor(getContext(), R.color.on_surface_variant));
            paint.setTextSize(11 * sp);
            canvas.drawText(labels[i], x, getHeight() - 4 * density, paint);
        }
    }
}
