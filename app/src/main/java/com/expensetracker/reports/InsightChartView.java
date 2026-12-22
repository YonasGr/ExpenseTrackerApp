package com.expensetracker.reports;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.expensetracker.R;
import com.expensetracker.ui.MoneyFormatter;

/** A small labelled bar chart or a ring of shares. */
public class InsightChartView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density = getResources().getDisplayMetrics().density;
    private float[] values = new float[0];
    private String[] labels;
    private int[] colors;
    private boolean ring;

    public InsightChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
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
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float max = 0;
        float total = 0;
        for (float value : values) {
            max = Math.max(max, value);
            total += value;
        }
        if (ring) {
            float width = 18 * density;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(width);
            float start = -90;
            for (int i = 0; i < values.length && total > 0; i++) {
                float sweep = values[i] / total * 360;
                paint.setColor(colors[i]);
                canvas.drawArc(width / 2, width / 2, getWidth() - width / 2,
                        getHeight() - width / 2, start, sweep, false, paint);
                start += sweep;
            }
            return;
        }
        float slot = values.length > 0 ? (float) getWidth() / values.length : 0;
        float base = getHeight() - 18 * density;
        float tallest = base - 18 * density;
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < values.length; i++) {
            float x = slot * (i + 0.5f);
            float half = Math.min(slot * 0.32f, 36 * density);
            float top = base - (max > 0 ? values[i] / max * tallest : 0);
            paint.setColor(colors[i % colors.length]);
            paint.setAlpha(colors.length > 1 || values[i] == max ? 255 : 110);
            canvas.drawRoundRect(x - half, top, x + half, base, 6 * density, 6 * density, paint);
            paint.setColor(ContextCompat.getColor(getContext(), R.color.on_surface));
            paint.setTextSize(11 * getResources().getDisplayMetrics().scaledDensity);
            String amount = MoneyFormatter.format(values[i]);
            float wide = paint.measureText(amount);
            if (wide > slot * 0.95f) {
                paint.setTextSize(paint.getTextSize() * slot * 0.95f / wide);
            }
            canvas.drawText(amount, x, top - 4 * density, paint);
            paint.setTextSize(11 * getResources().getDisplayMetrics().scaledDensity);
            canvas.drawText(labels[i], x, getHeight() - 4 * density, paint);
        }
    }
}
