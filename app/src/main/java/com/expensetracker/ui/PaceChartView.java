package com.expensetracker.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.expensetracker.R;

/** Running total against the month's limit and an even pace, with a dotted projection. */
public class PaceChartView extends View {
    private final Paint line;
    private final Paint area = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint even;
    private final Paint ahead;
    private final Paint limitLine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot;
    private double[] running = new double[0];
    private double limit;
    private double forecast;
    private int days = 30;

    public PaceChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        line = stroke(R.color.lime, 3);
        even = stroke(R.color.on_green_muted, 1.5f);
        even.setPathEffect(new DashPathEffect(
                new float[] {Ink.dp(context, 4), Ink.dp(context, 5)}, 0));
        ahead = stroke(R.color.lime, 2);
        ahead.setPathEffect(even.getPathEffect());
        area.setColor(0x33C8F169);
        limitLine.setColor(0x66B8CCC2);
        limitLine.setStrokeWidth(Ink.dp(context, 1));
        dot = Ink.fill(context, R.color.on_green);
    }

    private Paint stroke(int color, float width) {
        Paint p = Ink.fill(getContext(), color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Ink.dp(getContext(), width));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        return p;
    }

    /** @param totals running total for each day so far; forecast at most 0 hides the projection. */
    public void set(double[] totals, double monthLimit, int daysInMonth, double monthForecast) {
        running = totals.clone();
        limit = monthLimit;
        days = daysInMonth;
        forecast = monthForecast;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float pad = Ink.dp(getContext(), 7);
        float w = getWidth() - pad * 2;
        float bottom = getHeight() - pad;
        double last = running.length == 0 ? 0 : running[running.length - 1];
        double top = Math.max(Math.max(limit, last), Math.max(forecast, 1));
        float h = bottom - pad;
        if (limit > 0) {
            float y = bottom - (float) (limit / top) * h;
            canvas.drawLine(pad, y, pad + w, y, limitLine);
            canvas.drawLine(pad, bottom, pad + w, y, even);
        }
        if (running.length == 0) {
            return;
        }
        Path path = new Path();
        float x = pad;
        float y = bottom;
        path.moveTo(x, y);
        for (int i = 0; i < running.length; i++) {
            x = pad + w * (i + 1) / days;
            y = bottom - (float) (running[i] / top) * h;
            path.lineTo(x, y);
        }
        Path under = new Path(path);
        under.lineTo(x, bottom);
        under.close();
        canvas.drawPath(under, area);
        canvas.drawPath(path, line);
        if (forecast > last && running.length < days) {
            canvas.drawLine(x, y, pad + w, bottom - (float) (forecast / top) * h, ahead);
        }
        canvas.drawCircle(x, y, Ink.dp(getContext(), 6), dot);
    }
}
