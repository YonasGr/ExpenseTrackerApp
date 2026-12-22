package com.expensetracker.reports;

import android.view.MotionEvent;
import android.graphics.Shader;
import android.graphics.LinearGradient;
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

    /** Day being touched, or 0 when the chart shows the latest day. */
    private int picked;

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

    /** Running totals as an area and a dashed line, each day's own spending as bars below. */
    @Override
    protected void onDraw(Canvas canvas) {
        int days = Math.max(current.size(), previous.size());
        double max = Math.max(sum(current, upTo), sum(previous, previous.size()));
        if (days < 2 || max <= 0 || upTo < 1) {
            return;
        }
        int day = picked > 0 ? Math.min(picked, upTo) : upTo;
        float inset = 5 * density;
        float step = (getWidth() - 2 * inset) / (days - 1);
        float top = 44 * density;
        float base = getHeight() - 58 * density;
        float barBase = getHeight() - 18 * density;
        int main = ContextCompat.getColor(getContext(), R.color.primary);
        int muted = ContextCompat.getColor(getContext(), R.color.on_surface_variant);

        double biggest = 0;
        for (int d = 1; d <= upTo; d++) {
            biggest = Math.max(biggest, sum(current, d) - sum(current, d - 1));
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(main);
        for (int d = 1; d <= upTo && biggest > 0; d++) {
            float x = inset + (d - 1) * step;
            float h = (float) ((sum(current, d) - sum(current, d - 1)) / biggest) * 30 * density;
            paint.setAlpha(d == day ? 255 : 90);
            canvas.drawRect(x - step * 0.3f, barBase - h, x + step * 0.3f, barBase, paint);
        }
        paint.setAlpha(255);

        Path now = path(current, upTo, inset, step, top, base, max);
        Path area = new Path(now);
        area.lineTo(inset + (upTo - 1) * step, base);
        area.lineTo(inset, base);
        area.close();
        paint.setShader(new LinearGradient(0, top, 0, base,
                (main & 0x00FFFFFF) | 0x66000000, main & 0x00FFFFFF, Shader.TileMode.CLAMP));
        canvas.drawPath(area, paint);
        paint.setShader(null);

        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(muted);
        paint.setStrokeWidth(1.5f * density);
        paint.setPathEffect(new DashPathEffect(new float[] {5 * density, 4 * density}, 0));
        if (!previous.isEmpty()) {
            canvas.drawPath(path(previous, previous.size(), inset, step, top, base, max), paint);
        }
        paint.setPathEffect(null);
        paint.setColor(main);
        paint.setStrokeWidth(3 * density);
        canvas.drawPath(now, paint);

        float x = inset + (day - 1) * step;
        float y = (float) (base - sum(current, day) / max * (base - top));
        paint.setStrokeWidth(density);
        canvas.drawLine(x, top, x, barBase, paint);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(x, y, 5 * density, paint);

        float sp = getResources().getDisplayMetrics().scaledDensity;
        paint.setTextAlign(Paint.Align.LEFT);
        paint.setColor(ContextCompat.getColor(getContext(), R.color.on_surface));
        paint.setTextSize(18 * sp);
        paint.setFakeBoldText(true);
        canvas.drawText(MoneyFormatter.format(sum(current, day)), 0, 18 * sp, paint);
        paint.setFakeBoldText(false);
        paint.setColor(muted);
        paint.setTextSize(11 * sp);
        String today = MoneyFormatter.format(sum(current, day) - sum(current, day - 1));
        canvas.drawText("Day " + day + ": +" + today, 0, 34 * sp, paint);
        canvas.drawText("1", 0, getHeight() - 3 * density, paint);
        paint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(String.valueOf(days), getWidth(), getHeight() - 3 * density, paint);
    }

    private Path path(List<DayTotal> data, int last, float left, float step,
            float top, float base, double max) {
        Path path = new Path();
        for (int d = 1; d <= last; d++) {
            float x = left + (d - 1) * step;
            float y = (float) (base - sum(data, d) / max * (base - top));
            if (d == 1) {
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
