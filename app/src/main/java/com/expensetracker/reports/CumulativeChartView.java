package com.expensetracker.reports;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.interpolator.view.animation.FastOutSlowInInterpolator;

import com.expensetracker.R;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.Motion;

import java.util.ArrayList;
import java.util.List;

/**
 * Smooth cubic-bezier cumulative spending curve with gradient area, subtle horizontal gridlines,
 * daily activity bars, and interactive touch scrubbing.
 */
public class CumulativeChartView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    private final float sp;
    private List<DayTotal> current = new ArrayList<>();
    private List<DayTotal> previous = new ArrayList<>();
    private int upTo;
    private int picked;
    private float reveal = 1f;
    private ValueAnimator animator;

    public CumulativeChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        sp = getResources().getDisplayMetrics().scaledDensity;
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(1f * density);
        gridPaint.setPathEffect(new DashPathEffect(new float[] {4 * density, 4 * density}, 0));
    }

    public void set(List<DayTotal> current, List<DayTotal> previous, int upTo) {
        this.current = current;
        this.previous = previous;
        this.upTo = upTo;
        if (animator != null) {
            animator.cancel();
        }
        if (!Motion.enabled()) {
            reveal = 1f;
            invalidate();
            return;
        }
        reveal = 0f;
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(550);
        animator.setInterpolator(new FastOutSlowInInterpolator());
        animator.addUpdateListener(a -> {
            reveal = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int days = Math.max(current.size(), previous.size());
        if (days < 2 || upTo < 1) {
            return false;
        }
        getParent().requestDisallowInterceptTouchEvent(
                event.getActionMasked() == MotionEvent.ACTION_DOWN
                        || event.getActionMasked() == MotionEvent.ACTION_MOVE);
        int day = 1 + Math.round(event.getX() / getWidth() * (days - 1));
        picked = Math.max(1, Math.min(upTo, day));
        invalidate();
        return true;
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        int days = Math.max(current.size(), previous.size());
        double max = Math.max(sum(current, upTo), sum(previous, previous.size()));
        if (days < 2 || max <= 0 || upTo < 1) {
            return;
        }
        int day = picked > 0 ? Math.min(picked, upTo) : upTo;
        float inset = 8 * density;
        float step = (getWidth() - 2 * inset) / (days - 1);
        float top = 48 * density;
        float base = getHeight() - 56 * density;
        float barBase = getHeight() - 20 * density;

        int main = ContextCompat.getColor(getContext(), R.color.primary);
        int accent = ContextCompat.getColor(getContext(), R.color.secondary);
        int muted = ContextCompat.getColor(getContext(), R.color.on_surface_variant);
        int gridColor = ContextCompat.getColor(getContext(), R.color.outline_variant);

        // Subtle horizontal gridlines
        gridPaint.setColor(gridColor);
        canvas.drawLine(inset, top, getWidth() - inset, top, gridPaint);
        canvas.drawLine(inset, (top + base) / 2f, getWidth() - inset, (top + base) / 2f, gridPaint);
        canvas.drawLine(inset, base, getWidth() - inset, base, gridPaint);

        // Daily activity bars along the bottom
        double biggest = 0;
        for (int d = 1; d <= upTo; d++) {
            biggest = Math.max(biggest, sum(current, d) - sum(current, d - 1));
        }
        paint.setStyle(Paint.Style.FILL);
        for (int d = 1; d <= upTo && biggest > 0; d++) {
            float x = inset + (d - 1) * step;
            float h = (float) ((sum(current, d) - sum(current, d - 1)) / biggest) * 26 * density * reveal;
            paint.setColor(d == day ? accent : main);
            paint.setAlpha(d == day ? 255 : 70);
            float halfW = Math.max(1.5f * density, step * 0.28f);
            canvas.drawRoundRect(x - halfW, barBase - h, x + halfW, barBase,
                    halfW, halfW, paint);
        }
        paint.setAlpha(255);

        // Previous month dashed curve
        if (!previous.isEmpty()) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(muted);
            paint.setAlpha(150);
            paint.setStrokeWidth(1.5f * density);
            paint.setPathEffect(new DashPathEffect(new float[] {5 * density, 4 * density}, 0));
            canvas.drawPath(smoothPath(previous, previous.size(), inset, step, top, base, max, 1f), paint);
            paint.setPathEffect(null);
            paint.setAlpha(255);
        }

        // Current month smooth curve + gradient fill
        Path now = smoothPath(current, upTo, inset, step, top, base, max, reveal);
        Path area = new Path(now);
        area.lineTo(inset + (upTo - 1) * step, base);
        area.lineTo(inset, base);
        area.close();

        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(0, top, 0, base,
                (main & 0x00FFFFFF) | 0x44000000, main & 0x00FFFFFF, Shader.TileMode.CLAMP));
        canvas.drawPath(area, paint);
        paint.setShader(null);

        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(main);
        paint.setStrokeWidth(2.8f * density);
        paint.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawPath(now, paint);

        // Interactive scrubber indicator
        float x = inset + (day - 1) * step;
        float y = (float) (base - (sum(current, day) / max) * (base - top) * reveal);
        paint.setStrokeWidth(1.2f * density);
        paint.setColor(accent);
        paint.setAlpha(140);
        canvas.drawLine(x, top, x, barBase, paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(55);
        canvas.drawCircle(x, y, 10 * density, paint);
        paint.setAlpha(255);
        canvas.drawCircle(x, y, 4.5f * density, paint);

        // Crisp header readout
        paint.setTextAlign(Paint.Align.LEFT);
        paint.setColor(ContextCompat.getColor(getContext(), R.color.on_surface));
        paint.setTextSize(18 * sp);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        canvas.drawText(MoneyFormatter.format(sum(current, day)), 0, 18 * sp, paint);

        paint.setTypeface(Typeface.DEFAULT);
        paint.setColor(muted);
        paint.setTextSize(11.5f * sp);
        String todaySpend = MoneyFormatter.format(sum(current, day) - sum(current, day - 1));
        canvas.drawText("Day " + day + " · +" + todaySpend, 0, 34 * sp, paint);

        paint.setTextSize(10.5f * sp);
        canvas.drawText("Day 1", inset, getHeight() - 3 * density, paint);
        paint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText("Day " + days, getWidth() - inset, getHeight() - 3 * density, paint);
    }

    private Path smoothPath(List<DayTotal> data, int last, float left, float step,
            float top, float base, double max, float scale) {
        Path path = new Path();
        float prevX = 0;
        float prevY = 0;
        for (int d = 1; d <= last; d++) {
            float x = left + (d - 1) * step;
            float y = (float) (base - (sum(data, d) / max) * (base - top) * scale);
            if (d == 1) {
                path.moveTo(x, y);
            } else {
                float midX = (prevX + x) / 2f;
                path.cubicTo(midX, prevY, midX, y, x, y);
            }
            prevX = x;
            prevY = y;
        }
        return path;
    }

    static double sum(List<DayTotal> days, int count) {
        double total = 0;
        for (int i = 0; i < Math.min(count, days.size()); i++) {
            total += days.get(i).expense;
        }
        return total;
    }
}
