package com.expensetracker.onboarding;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.expensetracker.R;

/** Draws a distinct, number-free money visualization for each welcome page. */
public final class OnboardingIllustrationView extends View {

    static final int DAILY_ACTIVITY = 0;
    static final int CATEGORIES = 1;
    static final int BUDGETS = 2;
    private static final float[] DAILY_HEIGHTS = {
            0.28f, 0.48f, 0.38f, 0.68f, 0.52f, 0.76f, 0.58f, 0.88f, 0.70f
    };

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    private int illustrationType;
    private final int lime;
    private final int mutedBar;
    private final int track;
    private final int[] categoryColors;

    public OnboardingIllustrationView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        TypedArray values = context.obtainStyledAttributes(attrs,
                R.styleable.OnboardingIllustrationView);
        illustrationType = values.getInt(
                R.styleable.OnboardingIllustrationView_illustrationType, DAILY_ACTIVITY);
        values.recycle();

        lime = color(context, R.color.lime);
        mutedBar = color(context, R.color.green_bar);
        track = color(context, R.color.hero_track);
        categoryColors = new int[] {
                lime,
                color(context, R.color.cat_groceries),
                color(context, R.color.amber),
                color(context, R.color.on_green_muted)
        };
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    void setIllustrationType(int type) {
        if (type < DAILY_ACTIVITY || type > BUDGETS) {
            throw new IllegalArgumentException("Unknown illustration type: " + type);
        }
        if (illustrationType != type) {
            illustrationType = type;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        switch (illustrationType) {
            case CATEGORIES:
                drawCategoryWaffle(canvas);
                break;
            case BUDGETS:
                drawBudgetBars(canvas);
                break;
            case DAILY_ACTIVITY:
            default:
                drawDailyBars(canvas);
                break;
        }
    }

    private void drawDailyBars(Canvas canvas) {
        float left = dp(24);
        float right = getWidth() - left;
        float top = dp(32);
        float baseline = getHeight() - dp(36);
        float plotHeight = baseline - top;

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1));
        paint.setColor(track);
        for (int line = 0; line < 4; line++) {
            float y = top + plotHeight * line / 3f;
            canvas.drawLine(left, y, right, y, paint);
        }

        float gap = dp(8);
        float width = Math.min(dp(24),
                (right - left - gap * (DAILY_HEIGHTS.length - 1)) / DAILY_HEIGHTS.length);
        float total = width * DAILY_HEIGHTS.length + gap * (DAILY_HEIGHTS.length - 1);
        float start = (getWidth() - total) / 2f;
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < DAILY_HEIGHTS.length; i++) {
            float barHeight = plotHeight * DAILY_HEIGHTS[i];
            float x = start + i * (width + gap);
            paint.setColor(i == DAILY_HEIGHTS.length - 2 ? lime : mutedBar);
            canvas.drawRoundRect(new RectF(x, baseline - barHeight, x + width, baseline),
                    dp(8), dp(8), paint);
        }
    }

    private void drawCategoryWaffle(Canvas canvas) {
        int columns = 10;
        int rows = 7;
        float gap = dp(7);
        float availableWidth = getWidth() - dp(40) - gap * (columns - 1);
        float availableHeight = getHeight() - dp(40) - gap * (rows - 1);
        float cell = Math.max(dp(8), Math.min(availableWidth / columns,
                availableHeight / rows));
        float totalWidth = columns * cell + (columns - 1) * gap;
        float totalHeight = rows * cell + (rows - 1) * gap;
        float startX = (getWidth() - totalWidth) / 2f;
        float startY = (getHeight() - totalHeight) / 2f;
        paint.setStyle(Paint.Style.FILL);

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                paint.setColor(categoryColors[(column / 3 + row / 2) % categoryColors.length]);
                float x = startX + column * (cell + gap);
                float y = startY + row * (cell + gap);
                canvas.drawRoundRect(x, y, x + cell, y + cell, dp(4), dp(4), paint);
            }
        }
    }

    private void drawBudgetBars(Canvas canvas) {
        float trackWidth = getWidth() * 0.76f;
        float left = (getWidth() - trackWidth) / 2f;
        float barHeight = dp(18);
        float gap = dp(36);
        float groupHeight = barHeight * 3 + gap * 2;
        float top = (getHeight() - groupHeight) / 2f;
        float[] progress = {0.58f, 0.76f, 0.90f};
        int[] fills = {lime, mutedBar, color(getContext(), R.color.amber)};
        paint.setStyle(Paint.Style.FILL);

        for (int i = 0; i < progress.length; i++) {
            float y = top + i * (barHeight + gap);
            canvas.drawRoundRect(left, y, left + trackWidth, y + barHeight,
                    barHeight / 2f, barHeight / 2f, setColor(track));
            canvas.drawRoundRect(left, y, left + trackWidth * progress[i], y + barHeight,
                    barHeight / 2f, barHeight / 2f, setColor(fills[i]));
        }
    }

    private Paint setColor(int color) {
        paint.setColor(color);
        return paint;
    }

    private int color(Context context, int resourceId) {
        return ContextCompat.getColor(context, resourceId);
    }

    private float dp(float value) {
        return value * density;
    }
}
