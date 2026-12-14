package com.expensetracker.reports;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.expensetracker.R;
import com.expensetracker.data.model.CategoryTotal;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.Px;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Vertical bar chart of spending per category, drawn directly on a {@link Canvas} (FR-5.3). One
 * rounded bar per category with the amount above it and the name below it. The biggest category is
 * striped and its amount sits in a bubble. A category with no spending keeps its slot with no bar,
 * so the chart always shows every category.
 */
public class CategoryBarChartView extends View {

    private static final float BAR_FRACTION = 0.6f;

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisPaint = new Paint();
    private final TextPaint labelPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint valuePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hatchPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bar = new RectF();
    private final RectF bubble = new RectF();
    private final Path barShape = new Path();
    private final float padding;
    private final float valueGap;
    private final float cornerRadius;
    private final float hatchStep;
    private final int barColor;
    private final int topColor;

    private List<CategoryTotal> data = Collections.emptyList();

    public CategoryBarChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        padding = Px.dp(context, 8);
        valueGap = Px.dp(context, 4);

        cornerRadius = Px.dp(context, 10);
        hatchStep = Px.dp(context, 7);
        barColor = ContextCompat.getColor(context, R.color.chart_bar);
        topColor = ContextCompat.getColor(context, R.color.peach_light);

        hatchPaint.setColor(ContextCompat.getColor(context, R.color.chart_hatch));
        hatchPaint.setStyle(Paint.Style.STROKE);
        hatchPaint.setStrokeWidth(Px.dp(context, 2));

        axisPaint.setColor(ContextCompat.getColor(context, R.color.track));
        axisPaint.setStrokeWidth(Px.dp(context, 1));

        labelPaint.setColor(ContextCompat.getColor(context, R.color.on_surface_variant));
        labelPaint.setTextSize(Px.sp(context, 10));
        labelPaint.setTextAlign(Paint.Align.CENTER);

        valuePaint.setColor(ContextCompat.getColor(context, R.color.on_surface));
        valuePaint.setTextSize(Px.sp(context, 11));
        valuePaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setData(List<CategoryTotal> totals) {
        data = new ArrayList<>(totals);
        setContentDescription(describe(data));
        invalidate();
    }

    /** A spoken summary for TalkBack, since the chart itself is only pixels (NFR-6). */
    private String describe(List<CategoryTotal> totals) {
        StringBuilder spoken = new StringBuilder();
        for (CategoryTotal category : totals) {
            if (category.total > 0) {
                if (spoken.length() > 0) {
                    spoken.append(", ");
                }
                spoken.append(category.name).append(' ').append(MoneyFormatter.format(category.total));
            }
        }
        return spoken.length() == 0
                ? getContext().getString(R.string.cd_chart_no_data)
                : getContext().getString(R.string.cd_category_chart_summary, spoken.toString());
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int count = data.size();
        if (count == 0 || getWidth() == 0) {
            return;
        }

        float left = 0;
        float right = getWidth();
        // Room above the tallest bar for its bubble.
        float top = valuePaint.getFontSpacing() + padding * 2;
        float baseline = getHeight() - padding - (labelPaint.descent() - labelPaint.ascent());
        float plotHeight = baseline - top;

        double max = 0;
        int topIndex = 0;
        for (int i = 0; i < count; i++) {
            if (data.get(i).total > max) {
                max = data.get(i).total;
                topIndex = i;
            }
        }

        float slot = (right - left) / count;
        float barWidth = slot * BAR_FRACTION;
        canvas.drawLine(left, baseline, right, baseline, axisPaint);

        for (int i = 0; i < count; i++) {
            CategoryTotal category = data.get(i);
            float centerX = left + slot * i + slot / 2f;
            float barHeight = max > 0 ? (float) (category.total / max * plotHeight) : 0f;

            if (barHeight > 0) {
                bar.set(centerX - barWidth / 2f, baseline - barHeight,
                        centerX + barWidth / 2f, baseline);
                boolean isTop = i == topIndex;
                drawBar(canvas, isTop);
                drawValue(canvas, MoneyFormatter.formatCompact(category.total), centerX, isTop);
            }

            CharSequence name = TextUtils.ellipsize(
                    category.name, labelPaint, slot - valueGap / 2f, TextUtils.TruncateAt.END);
            canvas.drawText(name.toString(), centerX,
                    baseline - labelPaint.ascent() + valueGap, labelPaint);
        }
    }

    private void drawBar(Canvas canvas, boolean isTop) {
        float radius = Math.min(cornerRadius, bar.height() / 2f);
        barPaint.setColor(isTop ? topColor : barColor);
        canvas.drawRoundRect(bar, radius, radius, barPaint);
        if (!isTop) {
            return;
        }
        barShape.reset();
        barShape.addRoundRect(bar, radius, radius, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(barShape);
        for (float y = bar.top; y < bar.bottom + bar.width(); y += hatchStep) {
            canvas.drawLine(bar.left, y, bar.right, y - bar.width(), hatchPaint);
        }
        canvas.restore();
    }

    private void drawValue(Canvas canvas, String text, float centerX, boolean isTop) {
        float textY = bar.top - valueGap - valuePaint.descent();
        if (isTop) {
            textY -= valueGap;
            float halfWidth = valuePaint.measureText(text) / 2f + padding;
            bubble.set(centerX - halfWidth, textY + valuePaint.ascent() - valueGap / 2f,
                    centerX + halfWidth, textY + valuePaint.descent() + valueGap / 2f);
            // Keep the bubble inside the view when the first or last bar is the biggest.
            float shift = Math.max(0, -bubble.left) - Math.max(0, bubble.right - getWidth());
            bubble.offset(shift, 0);
            centerX += shift;
            barPaint.setColor(hatchPaint.getColor());
            canvas.drawRoundRect(bubble, bubble.height() / 2f, bubble.height() / 2f, barPaint);
        }
        canvas.drawText(text, centerX, textY, valuePaint);
    }
}
