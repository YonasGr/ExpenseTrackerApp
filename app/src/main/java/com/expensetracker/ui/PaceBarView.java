package com.expensetracker.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.expensetracker.R;

/**
 * A thin length bar with an optional tick for "today". The words next to it always say the same
 * thing, so it is hidden from screen readers.
 */
public class PaceBarView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    private float fraction;
    private float marker = -1;
    private boolean attention;
    private boolean onHero;

    public PaceBarView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    /** @param marker 0 to 1 for the tick, or -1 for none */
    public void set(double fraction, double marker, boolean attention) {
        this.fraction = (float) Math.max(0, Math.min(1, fraction));
        this.marker = (float) Math.min(1, marker);
        this.attention = attention;
        invalidate();
    }

    /** Colours for sitting on a filled hero card. */
    public void onHero(boolean over) {
        onHero = !over;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), Math.round(14 * density));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float width = getWidth();
        float top = 4 * density;
        float bottom = 10 * density;
        float radius = 3 * density;
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        if (rtl) {
            canvas.scale(-1, 1, width / 2, 0);
        }
        paint.setColor(ContextCompat.getColor(getContext(), onHero ? R.color.hero_track : R.color.rule));
        canvas.drawRoundRect(0, top, width, bottom, radius, radius, paint);
        if (fraction > 0) {
            paint.setColor(ContextCompat.getColor(getContext(),
                    onHero ? R.color.on_hero
                            : attention ? R.color.negative : R.color.mark));
            canvas.drawRoundRect(0, top, Math.max(2 * radius, width * fraction), bottom,
                    radius, radius, paint);
        }
        if (marker >= 0) {
            float x = Math.max(density, Math.min(width - density, width * marker));
            paint.setColor(ContextCompat.getColor(getContext(), onHero ? R.color.on_hero : R.color.on_surface));
            canvas.drawRect(x - density, 0, x + density, 14 * density, paint);
        }
    }
}
