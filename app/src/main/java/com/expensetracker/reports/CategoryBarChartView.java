package com.expensetracker.reports;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.expensetracker.R;
import com.expensetracker.data.model.CategoryTotal;
import com.expensetracker.ui.Colors;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.Px;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Vertical bar chart of spending per category, drawn directly on a {@link Canvas} (FR-5.3). One
 * bar per category in its own color, the amount above the bar and the name below it. A category
 * with no spending keeps its slot with no bar, so the chart always shows every category.
 */
public class CategoryBarChartView extends View {

    private static final float BAR_FRACTION = 0.6f;

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisPaint = new Paint();
    private final TextPaint labelPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint valuePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final float padding;
    private final float valueGap;

    private List<CategoryTotal> data = Collections.emptyList();

    public CategoryBarChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        padding = Px.dp(context, 8);
        valueGap = Px.dp(context, 4);

        axisPaint.setColor(ContextCompat.getColor(context, R.color.on_surface_variant));
        axisPaint.setStrokeWidth(Px.dp(context, 1));

        labelPaint.setColor(ContextCompat.getColor(context, R.color.on_surface_variant));
        labelPaint.setTextSize(Px.sp(context, 11));
        labelPaint.setTextAlign(Paint.Align.CENTER);

        valuePaint.setColor(ContextCompat.getColor(context, R.color.on_surface));
        valuePaint.setTextSize(Px.sp(context, 10));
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

        float left = padding;
        float right = getWidth() - padding;
        float top = padding + valuePaint.getFontSpacing();
        float baseline = getHeight() - padding - (labelPaint.descent() - labelPaint.ascent());
        float plotHeight = baseline - top;

        double max = 0;
        for (CategoryTotal category : data) {
            max = Math.max(max, category.total);
        }

        float slot = (right - left) / count;
        float barWidth = slot * BAR_FRACTION;
        canvas.drawLine(left, baseline, right, baseline, axisPaint);

        for (int i = 0; i < count; i++) {
            CategoryTotal category = data.get(i);
            float slotLeft = left + slot * i;
            float centerX = slotLeft + slot / 2f;
            float barHeight = max > 0 ? (float) (category.total / max * plotHeight) : 0f;

            if (barHeight > 0) {
                float barLeft = slotLeft + (slot - barWidth) / 2f;
                barPaint.setColor(Colors.parse(category.colorHex));
                canvas.drawRect(barLeft, baseline - barHeight, barLeft + barWidth, baseline, barPaint);
                canvas.drawText(MoneyFormatter.formatCompact(category.total),
                        centerX, baseline - barHeight - valueGap, valuePaint);
            }

            CharSequence name = TextUtils.ellipsize(
                    category.name, labelPaint, slot - valueGap, TextUtils.TruncateAt.END);
            canvas.drawText(name.toString(), centerX, baseline - labelPaint.ascent() + valueGap, labelPaint);
        }
    }
}
