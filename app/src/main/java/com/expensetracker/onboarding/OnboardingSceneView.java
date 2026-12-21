package com.expensetracker.onboarding;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.NonNull;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.content.ContextCompat;

import com.expensetracker.R;
import com.expensetracker.ui.Motion;

/** Original looping art. android:tag picks the scene: 0 tracking, 1 budgets, 2 goals. */
public final class OnboardingSceneView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final ValueAnimator clock = ValueAnimator.ofFloat(0f, 1f);
    private long start = SystemClock.uptimeMillis();

    public OnboardingSceneView(Context context, AttributeSet attrs) {
        super(context, attrs);
        clock.setDuration(1000);
        clock.setRepeatCount(ValueAnimator.INFINITE);
        clock.setInterpolator(new LinearInterpolator());
        clock.addUpdateListener(a -> invalidate());
    }

    void replay() {
        start = SystemClock.uptimeMillis();
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (Motion.enabled()) {
            clock.start();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        clock.cancel();
        super.onDetachedFromWindow();
    }

    /** 0 to 1 with a springy overshoot, starting after the given delay in seconds. */
    private float pop(float t, float delay) {
        float p = Math.max(0f, Math.min(1f, (t - delay) / 0.7f)) - 1f;
        return 1f + p * p * (2.7f * p + 1.7f);
    }

    private int color(int id) {
        return ContextCompat.getColor(getContext(), id);
    }

    private void circle(Canvas c, float x, float y, float r, int colorId) {
        paint.setColor(color(colorId));
        c.drawCircle(x, y, Math.max(0f, r), paint);
    }

    private void box(Canvas c, float l, float t, float r, float b, float corner, int colorId) {
        paint.setColor(color(colorId));
        c.drawRoundRect(l, t, r, b, corner, corner, paint);
    }

    private void icon(Canvas c, int res, float x, float y, float half, int tint) {
        Drawable d = AppCompatResources.getDrawable(getContext(), res);
        if (d == null || half < 1f) {
            return;
        }
        d = d.mutate();
        d.setTint(color(tint));
        d.setBounds((int) (x - half), (int) (y - half), (int) (x + half), (int) (y + half));
        d.draw(c);
    }

    @Override
    protected void onDraw(@NonNull Canvas c) {
        // With system animations off, show the finished picture.
        float t = Motion.enabled() ? (SystemClock.uptimeMillis() - start) / 1000f : 10f;
        int scene = Integer.parseInt(String.valueOf(getTag()));
        float scale = Math.min(getWidth(), getHeight()) / 300f;
        c.translate(getWidth() / 2f, getHeight() / 2f);
        c.scale(scale, scale);
        blob(c, t, scene);
        if (scene == 0) {
            tracking(c, t);
        } else if (scene == 1) {
            budgets(c, t);
        } else {
            goals(c, t);
        }
    }

    /** A slowly turning, breathing scalloped shape behind every scene. */
    private void blob(Canvas c, float t, int scene) {
        path.reset();
        for (int i = 0; i <= 120; i++) {
            double a = Math.PI * 2 * i / 120;
            double r = pop(t, 0f) * (118 + (7 + 3 * Math.sin(t * 2)) * Math.cos(9 * a + t));
            float x = (float) (r * Math.cos(a));
            float y = (float) (r * Math.sin(a));
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        paint.setColor(color(scene == 0 ? R.color.warm
                : scene == 1 ? R.color.tertiary_container : R.color.income_container));
        c.drawPath(path, paint);
    }

    /** Coins drop into a wallet. */
    private void tracking(Canvas c, float t) {
        for (int i = 0; i < 3; i++) {
            float p = (t * 0.6f + i / 3f) % 1f;
            float x = -34 + i * 34;
            float y = -125 + 125 * p * p;
            circle(c, x, y, 17, R.color.bar_warn);
            circle(c, x, y, 10, R.color.warm_light);
        }
        float s = pop(t, 0.15f);
        box(c, -78 * s, -18 * s, 78 * s, 82 * s, 24, R.color.curve_bar);
        box(c, 22 * s, 14 * s, 86 * s, 50 * s, 18, R.color.curve_bubble);
        circle(c, 42 * s, 32 * s, 6 * s, R.color.curve_bar);
    }

    /** A budget ring fills while category bubbles orbit it. */
    private void budgets(Canvas c, float t) {
        float sweep = Math.min(1f, pop(t, 0.2f));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(28);
        paint.setStrokeCap(Paint.Cap.ROUND);
        int[] colors = {R.color.chart_expense, R.color.chart_income, R.color.curve_bubble};
        float[] from = {-90, 60, 170};
        float[] size = {122, 82, 72};
        for (int i = 0; i < 3; i++) {
            paint.setColor(color(colors[i]));
            c.drawArc(-60, -60, 60, 60, from[i], size[i] * sweep, false, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        int[] icons = {R.drawable.ic_cat_food, R.drawable.ic_cat_transport, R.drawable.ic_cat_utilities};
        for (int i = 0; i < 3; i++) {
            double a = t * 0.5 + i * Math.PI * 2 / 3;
            float x = (float) (108 * Math.cos(a));
            float y = (float) (108 * Math.sin(a));
            float s = pop(t, 0.4f + i * 0.15f);
            circle(c, x, y, 27 * s, R.color.curve_bar);
            icon(c, icons[i], x, y, 14 * s, R.color.curve_bubble);
        }
    }

    /** Bars climb to a goal, then confetti bursts. */
    private void goals(Canvas c, float t) {
        for (int i = 0; i < 3; i++) {
            float h = (45 + i * 35) * pop(t, 0.2f + i * 0.2f);
            box(c, -72 + i * 52, 72 - h, -32 + i * 52, 72, 14, R.color.curve_bar);
        }
        float s = pop(t, 0.9f);
        float bob = (float) Math.sin(t * 3) * 5;
        circle(c, 52, -74 + bob, 27 * s, R.color.curve_bubble);
        icon(c, R.drawable.ic_check, 52, -74 + bob, 16 * s, R.color.curve_bar);
        if (t > 1.1f) {
            for (int i = 0; i < 10; i++) {
                float p = (t * 0.5f + i * 0.13f) % 1f;
                double a = i * Math.PI / 5;
                circle(c, 52 + (float) Math.cos(a) * 80 * p, -74 + (float) Math.sin(a) * 80 * p,
                        6 * (1 - p), i % 2 == 0 ? R.color.chart_expense : R.color.chart_income);
            }
        }
    }
}
