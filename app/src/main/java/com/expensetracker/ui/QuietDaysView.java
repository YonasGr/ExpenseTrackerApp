package com.expensetracker.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.expensetracker.R;

/** A tidy seven-column calendar of days the user has confirmed as quiet. */
public class QuietDaysView extends View {
    private static final int COLUMNS = 7;
    private static final int CELL_DP = 8;

    private final Paint unconfirmed;
    private final Paint confirmed;
    private boolean[] quiet = new boolean[0];

    public QuietDaysView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        unconfirmed = Ink.fill(context, R.color.outline_variant);
        confirmed = Ink.fill(context, R.color.lime);
    }

    public void setDays(boolean[] confirmedDays) {
        quiet = confirmedDays.clone();
        requestLayout();
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int rows = (quiet.length + COLUMNS - 1) / COLUMNS;
        int height = Math.round(Ink.dp(getContext(), rows * CELL_DP));
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), height);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float cell = Ink.dp(getContext(), CELL_DP);
        float radius = Ink.dp(getContext(), 2.4f);
        float gridWidth = cell * COLUMNS;
        float startX = Math.max(0, (getWidth() - gridWidth) / 2);
        for (int day = 0; day < quiet.length; day++) {
            int column = day % COLUMNS;
            int row = day / COLUMNS;
            canvas.drawCircle(startX + column * cell + cell / 2,
                    row * cell + cell / 2, radius, quiet[day] ? confirmed : unconfirmed);
        }
    }
}
