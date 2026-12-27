package com.expensetracker.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.interpolator.view.animation.FastOutSlowInInterpolator;

import com.expensetracker.R;

/**
 * A rounded progress bar with an optional tick for "today" and smooth fill animation.
 */
public class PaceBarView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    private float fraction;
    private float animatedFraction;
    private float marker = -1;
    private boolean attention;
    private boolean onHero;
    private ValueAnimator animator;

    public PaceBarView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    /** @param marker 0 to 1 for the tick, or -1 for none */
    public void set(double fraction, double marker, boolean attention) {
        float target = (float) Math.max(0, Math.min(1, fraction));
        this.marker = (float) Math.min(1, marker);
        this.attention = attention;
        if (animator != null) {
            animator.cancel();
        }
        if (!Motion.enabled() || Math.abs(target - this.fraction) < 0.005f) {
            this.fraction = target;
            this.animatedFraction = target;
            invalidate();
            return;
        }
        float start = this.animatedFraction;
        this.fraction = target;
        animator = ValueAnimator.ofFloat(start, target);
        animator.setDuration(480);
        animator.setInterpolator(new FastOutSlowInInterpolator());
        animator.addUpdateListener(a -> {
            animatedFraction = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    /** Colours for sitting on a filled hero card. */
    public void onHero(boolean over) {
        onHero = !over;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), Math.round(16 * density));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float width = getWidth();
        float top = 4 * density;
        float bottom = 12 * density;
        float radius = 4 * density;
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        if (rtl) {
            canvas.scale(-1, 1, width / 2, 0);
        }
        paint.setColor(ContextCompat.getColor(getContext(), onHero ? R.color.hero_track : R.color.track));
        canvas.drawRoundRect(0, top, width, bottom, radius, radius, paint);
        if (animatedFraction > 0) {
            paint.setColor(ContextCompat.getColor(getContext(),
                    onHero ? R.color.warm_deep
                            : attention ? R.color.negative : R.color.primary));
            canvas.drawRoundRect(0, top, Math.max(2 * radius, width * animatedFraction), bottom,
                    radius, radius, paint);
        }
        if (marker >= 0) {
            float x = Math.max(1.5f * density, Math.min(width - 1.5f * density, width * marker));
            paint.setColor(ContextCompat.getColor(getContext(), onHero ? R.color.on_hero : R.color.on_surface));
            canvas.drawRoundRect(x - density, 1 * density, x + density, 15 * density, density, density, paint);
        }
    }
}
