package com.expensetracker.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import com.expensetracker.R;

import java.util.ArrayList;
import java.util.List;

/** Fourteen days: one dot per payment, dot area follows the amount, hollow ring = no spending. */
public class DotChartView extends View {
    public interface OnDayClick {
        void onDay(long day);
    }

    public static final class Day {
        final long start;
        final String label;
        final List<double[]> dots = new ArrayList<>(); // {amount, colour}

        public Day(long start, String label) {
            this.start = start;
            this.label = label;
        }

        public void add(double amount, int color) {
            dots.add(new double[] {amount, color});
        }
    }

    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring;
    private final Paint selected = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label;
    private final Paint labelNow;
    private List<Day> days = new ArrayList<>();
    @Nullable
    private OnDayClick listener;
    private int picked = -1;

    public DotChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        ring = Ink.fill(context, R.color.lime);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(Ink.dp(context, 2));
        selected.setColor(0x24FFFFFF);
        label = Ink.text(context, R.color.on_green_muted, 11);
        labelNow = Ink.text(context, R.color.on_green, 11);
        setClickable(true);
    }

    public void set(List<Day> newDays) {
        days = newDays;
        picked = days.size() - 1;
        invalidate();
    }

    public void setOnDayClick(OnDayClick click) {
        listener = click;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int n = days.size();
        if (n == 0) {
            return;
        }
        double max = 0;
        for (Day d : days) {
            for (double[] p : d.dots) {
                max = Math.max(max, p[0]);
            }
        }
        float step = getWidth() / (float) n;
        float labelHeight = label.getTextSize() * 1.8f;
        float floor = getHeight() - labelHeight;
        float maxRadius = Math.min(step * 0.46f, Ink.dp(getContext(), 13));
        float minRadius = Ink.dp(getContext(), 3);
        float gap = Ink.dp(getContext(), 3);
        for (int i = 0; i < n; i++) {
            Day day = days.get(i);
            float x = i * step + step / 2;
            if (i == picked) {
                canvas.drawRoundRect(x - step / 2 + 1, 0, x + step / 2 - 1, floor,
                        step / 2, step / 2, selected);
            }
            float y = floor - gap * 2;
            if (day.dots.isEmpty()) {
                canvas.drawCircle(x, y - minRadius * 2, minRadius * 1.6f, ring);
            }
            for (double[] p : day.dots) {
                float r = max <= 0 ? minRadius
                        : (float) Math.max(minRadius, maxRadius * Math.sqrt(p[0] / max));
                if (y - r * 2 < 0) {
                    break;
                }
                dot.setColor((int) p[1]);
                canvas.drawCircle(x, y - r, r, dot);
                y -= r * 2 + gap;
            }
            canvas.drawText(day.label, x, getHeight() - label.descent(),
                    i == picked ? labelNow : label);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_UP && !days.isEmpty()) {
            picked = Math.max(0, Math.min(days.size() - 1,
                    (int) (event.getX() / getWidth() * days.size())));
            invalidate();
            performClick();
            if (listener != null) {
                listener.onDay(days.get(picked).start);
            }
        }
        return super.onTouchEvent(event) || true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
