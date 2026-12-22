package com.expensetracker.reports;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.expensetracker.R;
import com.expensetracker.ui.MoneyFormatter;

import java.util.ArrayList;
import java.util.List;

/**
 * Spending added up day by day: this month as a solid line, last month dashed. The two are told
 * apart by line style, not colour.
 */
public class CumulativeChartView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    private List<DayTotal> current = new ArrayList<>();
    private List<DayTotal> previous = new ArrayList<>();
    /** Last day of the current line; the running month stops at today. */
    private int upTo;

    public CumulativeChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
    }

    public void set(List<DayTotal> current, List<DayTotal> previous, int upTo) {
        this.current = current;
        this.previous = previous;
        this.upTo = upTo;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int days = Math.max(current.size(), previous.size());
        double max = Math.max(sum(current, upTo), sum(previous, previous.size()));
        if (days < 2 || max <= 0) {
            return;
        }
        float top = 22 * density;
        float bottom = getHeight() - 22 * density;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(ContextCompat.getColor(getContext(), R.color.rule));
        canvas.drawRect(0, top, getWidth(), top + density, paint);
        canvas.drawRect(0, bottom, getWidth(), bottom + density, paint);
        paint.setColor(ContextCompat.getColor(getContext(), R.color.on_surface_variant));
        paint.setTextSize(12 * getResources().getDisplayMetrics().scaledDensity);
        paint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(MoneyFormatter.format(max), 0, top - 6 * density, paint);
        canvas.drawText("1", 0, getHeight() - 4 * density, paint);
        paint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(String.valueOf(days), getWidth(), getHeight() - 4 * density, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2 * density);
        paint.setPathEffect(new DashPathEffect(new float[] {6 * density, 5 * density}, 0));
        canvas.drawPath(line(previous, previous.size(), days, max, top, bottom), paint);
        paint.setPathEffect(null);
        paint.setStrokeWidth(3 * density);
        paint.setColor(ContextCompat.getColor(getContext(), R.color.mark));
        canvas.drawPath(line(current, upTo, days, max, top, bottom), paint);
    }

    private Path line(List<DayTotal> points, int count, int days, double max,
            float top, float bottom) {
        Path path = new Path();
        double total = 0;
        for (int i = 0; i < Math.min(count, points.size()); i++) {
            total += points.get(i).expense;
            float x = getWidth() * i / (float) (days - 1);
            float y = (float) (bottom - (bottom - top) * total / max);
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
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
