package com.expensetracker.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.expensetracker.R;

/** Last month over this month as two 100% bars, joined by ribbons. */
public class ShiftView extends View {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label;
    private double[] before = new double[0];
    private double[] now = new double[0];
    private int[] colors = new int[0];

    public ShiftView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        label = Ink.text(context, R.color.on_green, 12);
        label.setTextAlign(Paint.Align.LEFT);
    }

    /** Shares are fractions of each month's total, in the same category order. */
    public void set(double[] earlier, double[] current, int[] categoryColors) {
        before = earlier.clone();
        now = current.clone();
        colors = categoryColors.clone();
        invalidate();
    }

    public static int[] percentages(double[] shares) {
        int[] result = new int[shares.length];
        double total = 0;
        for (double share : shares) {
            total += Math.max(0, share);
        }
        if (total <= 0) {
            return result;
        }
        double[] remainder = new double[shares.length];
        int allocated = 0;
        for (int i = 0; i < shares.length; i++) {
            double exact = Math.max(0, shares[i]) * 100 / total;
            result[i] = (int) Math.floor(exact);
            remainder[i] = exact - result[i];
            allocated += result[i];
        }
        for (int i = 0; i < 100 - allocated; i++) {
            int best = -1;
            for (int j = 0; j < remainder.length; j++) {
                if (remainder[j] >= 0
                        && (best < 0 || remainder[j] > remainder[best])) {
                    best = j;
                }
            }
            if (best < 0) {
                break;
            }
            result[best]++;
            remainder[best] = -1;
        }
        return result;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float bar = Ink.dp(getContext(), 40);
        float gap = Ink.dp(getContext(), 2);
        float radius = Ink.dp(getContext(), 4);
        float bottomTop = getHeight() - bar;
        float a = 0;
        float b = 0;
        int[] beforePercent = percentages(before);
        int[] currentPercent = percentages(now);
        for (int i = 0; i < colors.length; i++) {
            float wa = (float) before[i] * getWidth();
            float wb = (float) now[i] * getWidth();
            fill.setColor(colors[i]);
            fill.setAlpha(48);
            Path ribbon = new Path();
            float mid = (bar + bottomTop) / 2;
            ribbon.moveTo(a, bar);
            ribbon.cubicTo(a, mid, b, mid, b, bottomTop);
            ribbon.lineTo(b + wb, bottomTop);
            ribbon.cubicTo(b + wb, mid, a + wa, mid, a + wa, bar);
            ribbon.close();
            canvas.drawPath(ribbon, fill);
            fill.setAlpha(255);
            if (wa > gap) {
                canvas.drawRoundRect(a, 0, a + wa - gap, bar, radius, radius, fill);
                drawPercentLabel(canvas, beforePercent[i], a, 0, bar, wa);
            }
            if (wb > gap) {
                canvas.drawRoundRect(b, bottomTop, b + wb - gap, getHeight(), radius, radius, fill);
                drawPercentLabel(canvas, currentPercent[i], b, bottomTop, bar, wb);
            }
            a += wa;
            b += wb;
        }
    }

    private void drawPercentLabel(Canvas canvas, int percent, float left, float top, float bar,
            float width) {
        String text = percent + "%";
        if (label.measureText(text) + Ink.dp(getContext(), 14) >= width) {
            return;
        }
        boolean darkText = androidx.core.graphics.ColorUtils.calculateLuminance(fill.getColor())
                > 0.25;
        label.setColor(darkText ? 0xFF14201B : 0xFFFFFFFF);
        canvas.drawText(text, left + Ink.dp(getContext(), 8),
                top + bar / 2 + label.getTextSize() / 3, label);
    }
}
