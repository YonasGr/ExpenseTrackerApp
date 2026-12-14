package com.expensetracker.reports;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.expensetracker.R;
import com.expensetracker.ui.ChartScale;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.Px;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Line chart of income and expense for each day of the month, drawn directly on a
 * {@link Canvas} (FR-5.4). The vertical axis uses a rounded maximum so gridline labels are
 * readable, and days with activity get a dot so sparse data stays visible. Lines are smoothed
 * between days without ever rising above or falling below the real values.
 */
public class TrendChartView extends View {

    private static final int GRID_LINES = 4;
    /** Opacity of the shading at the top of the plot, out of 255; it fades out downwards. */
    private static final int FILL_ALPHA = 0x40;

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint();
    private final TextPaint labelPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Path fillPath = new Path();
    private final int incomeColor;
    private final int expenseColor;
    private final float padding;
    private final float dotRadius;
    private final String incomeLegend;
    private final String expenseLegend;

    private Shader incomeFill;
    private Shader expenseFill;
    private List<DayTotal> days = Collections.emptyList();

    public TrendChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        incomeColor = ContextCompat.getColor(context, R.color.chart_income);
        expenseColor = ContextCompat.getColor(context, R.color.chart_expense);
        padding = Px.dp(context, 8);
        dotRadius = Px.dp(context, 3);
        incomeLegend = context.getString(R.string.legend_income);
        expenseLegend = context.getString(R.string.legend_expense);

        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(Px.dp(context, 2.5f));
        linePaint.setStrokeJoin(Paint.Join.ROUND);

        gridPaint.setColor(ContextCompat.getColor(context, R.color.track));
        gridPaint.setStrokeWidth(Px.dp(context, 1));

        labelPaint.setColor(ContextCompat.getColor(context, R.color.on_surface_variant));
        labelPaint.setTextSize(Px.sp(context, 11));
    }

    public void setData(List<DayTotal> totals) {
        days = new ArrayList<>(totals);
        double income = 0;
        double expense = 0;
        for (DayTotal day : days) {
            income += day.income;
            expense += day.expense;
        }
        setContentDescription(income == 0 && expense == 0
                ? getContext().getString(R.string.cd_chart_no_data)
                : getContext().getString(R.string.cd_trend_chart_summary,
                        MoneyFormatter.format(income), MoneyFormatter.format(expense)));
        invalidate();
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        incomeFill = fill(incomeColor, height);
        expenseFill = fill(expenseColor, height);
    }

    private static Shader fill(int color, int height) {
        return new LinearGradient(0, 0, 0, height,
                ColorUtils.setAlphaComponent(color, FILL_ALPHA),
                ColorUtils.setAlphaComponent(color, 0), Shader.TileMode.CLAMP);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int count = days.size();
        if (count < 2 || getWidth() == 0) {
            return;
        }

        double dataMax = 0;
        for (DayTotal day : days) {
            dataMax = Math.max(dataMax, Math.max(day.income, day.expense));
        }
        double axisMax = ChartScale.niceMax(dataMax);

        float legendHeight = labelPaint.getFontSpacing() + padding;
        float left = padding + labelPaint.measureText(MoneyFormatter.formatCompact(axisMax)) + padding;
        float right = getWidth() - padding;
        float top = legendHeight + padding;
        float bottom = getHeight() - padding - labelPaint.getFontSpacing();
        float plotHeight = bottom - top;

        drawLegend(canvas);
        drawGrid(canvas, axisMax, left, right, top, bottom, plotHeight);
        drawDayLabels(canvas, count, left, right, bottom);

        float stepX = (right - left) / (count - 1);
        drawSeries(canvas, true, incomeColor, axisMax, left, stepX, bottom, plotHeight);
        drawSeries(canvas, false, expenseColor, axisMax, left, stepX, bottom, plotHeight);
    }

    private void drawLegend(Canvas canvas) {
        float size = labelPaint.getTextSize() * 0.8f;
        float y = padding + labelPaint.getTextSize();
        float x = padding;
        labelPaint.setTextAlign(Paint.Align.LEFT);

        dotPaint.setColor(incomeColor);
        canvas.drawCircle(x + size / 2, y - size / 2, size / 2, dotPaint);
        x += size + padding / 2;
        canvas.drawText(incomeLegend, x, y, labelPaint);
        x += labelPaint.measureText(incomeLegend) + padding * 2;

        dotPaint.setColor(expenseColor);
        canvas.drawCircle(x + size / 2, y - size / 2, size / 2, dotPaint);
        x += size + padding / 2;
        canvas.drawText(expenseLegend, x, y, labelPaint);
    }

    private void drawGrid(Canvas canvas, double axisMax, float left, float right, float top,
            float bottom, float plotHeight) {
        labelPaint.setTextAlign(Paint.Align.RIGHT);
        float textOffset = (labelPaint.descent() - labelPaint.ascent()) / 2f - labelPaint.descent();
        for (int i = 0; i <= GRID_LINES; i++) {
            float y = bottom - plotHeight * i / GRID_LINES;
            canvas.drawLine(left, y, right, y, gridPaint);
            canvas.drawText(MoneyFormatter.formatCompact(axisMax * i / GRID_LINES),
                    left - padding / 2, y + textOffset, labelPaint);
        }
    }

    private void drawDayLabels(Canvas canvas, int count, float left, float right, float bottom) {
        labelPaint.setTextAlign(Paint.Align.CENTER);
        float stepX = (right - left) / (count - 1);
        float y = bottom - labelPaint.ascent() + padding / 2;
        for (DayTotal day : days) {
            if (day.day == 1 || day.day % 5 == 0) {
                canvas.drawText(String.valueOf(day.day), left + stepX * (day.day - 1), y, labelPaint);
            }
        }
    }

    private void drawSeries(Canvas canvas, boolean income, int color, double axisMax, float left,
            float stepX, float bottom, float plotHeight) {
        linePaint.setColor(color);
        dotPaint.setColor(color);
        fillPaint.setShader(income ? incomeFill : expenseFill);
        path.reset();
        float previousX = left;
        float previousY = bottom;
        for (int i = 0; i < days.size(); i++) {
            float x = left + stepX * i;
            float y = yFor(days.get(i), income, axisMax, bottom, plotHeight);
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                float middleX = (previousX + x) / 2;
                path.cubicTo(middleX, previousY, middleX, y, x, y);
            }
            previousX = x;
            previousY = y;
        }

        fillPath.set(path);
        fillPath.lineTo(previousX, bottom);
        fillPath.lineTo(left, bottom);
        fillPath.close();
        canvas.drawPath(fillPath, fillPaint);
        canvas.drawPath(path, linePaint);

        for (int i = 0; i < days.size(); i++) {
            DayTotal day = days.get(i);
            if ((income ? day.income : day.expense) > 0) {
                canvas.drawCircle(left + stepX * i,
                        yFor(day, income, axisMax, bottom, plotHeight), dotRadius, dotPaint);
            }
        }
    }

    private static float yFor(DayTotal day, boolean income, double axisMax, float bottom,
            float plotHeight) {
        double value = income ? day.income : day.expense;
        return bottom - (float) (value / axisMax * plotHeight);
    }
}
