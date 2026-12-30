package com.expensetracker.auth;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.expensetracker.R;

/** The brand emblem lands as a big "E", steps back into place, the rest of the name writes itself, then the slogan. */
final class SplashView extends View {

    static final int DURATION_MS = 2800;

    private final Paint name = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint slogan = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String word = getResources().getString(R.string.app_name);
    private final String line = getResources().getString(R.string.splash_slogan);
    private final Paint mark = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path body = emblemBody();
    private final Path cut = emblemCut();
    private ValueAnimator clock;
    private float time;

    SplashView(Context context) {
        super(context);
        setBackgroundColor(ContextCompat.getColor(context, R.color.splash_background));
        setContentDescription(word + ". " + line);
        name.setTypeface(ResourcesCompat.getFont(context, R.font.manrope_extrabold));
        slogan.setTypeface(ResourcesCompat.getFont(context, R.font.manrope_semibold));
        name.setColor(0xFFFFFFFF);
        slogan.setColor(ContextCompat.getColor(context, R.color.brand_mint));
        slogan.setTextAlign(Paint.Align.CENTER);
    }

    void play(Runnable done) {
        clock = ValueAnimator.ofFloat(0f, DURATION_MS / 1000f);
        clock.setDuration(DURATION_MS);
        clock.setInterpolator(new LinearInterpolator());
        clock.addUpdateListener(a -> {
            time = (float) a.getAnimatedValue();
            invalidate();
        });
        clock.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                done.run();
            }
        });
        clock.start();
    }

    /** Ends early, for a tap or when the screen goes away. */
    void finishNow() {
        if (clock != null) {
            clock.end();
        }
    }

    private float phase(float from, float length) {
        return Math.max(0f, Math.min(1f, (time - from) / length));
    }

    private static float ease(float p) {
        return 1f - (1f - p) * (1f - p) * (1f - p);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        float dp = getResources().getDisplayMetrics().density;
        name.setTextSize(100f);
        name.setTextSize(Math.min(112 * dp, 8400f * (getWidth() / 100f) / name.measureText(word)));
        float base = name.getTextSize();
        android.graphics.Rect cap = new android.graphics.Rect();
        name.getTextBounds("T", 0, 1, cap);
        float mono = cap.height(); // emblem is as tall as the capitals
        float initial = mono + 6 * dp;
        float full = initial + name.measureText(word, 1, word.length());
        float left = (getWidth() - full) / 2f;
        float baseline = getHeight() / 2f;

        float land = phase(0.05f, 0.45f) - 1f;
        float pop = 1f + land * land * (2.7f * land + 1.7f); // springy overshoot
        float back = ease(phase(0.75f, 0.45f));
        float scale = pop * (2.6f - 1.6f * back);
        float x = (getWidth() - mono * 2.6f) / 2f * (1f - back) + left * back;
        float y = baseline + mono * 0.8f * (1f - back);
        canvas.save();
        canvas.translate(x, y);
        canvas.scale(Math.max(0f, scale) * mono / 44f, Math.max(0f, scale) * mono / 44f);
        canvas.translate(-10, -54); // emblem's bottom-left corner sits on the baseline
        mark.setColor(ContextCompat.getColor(getContext(), R.color.brand_teal));
        canvas.drawPath(body, mark);
        float slide = 1f - ease(phase(0.35f, 0.4f)); // the growth cut flies into place
        mark.setColor(ContextCompat.getColor(getContext(), R.color.brand_mint));
        mark.setAlpha((int) (255 * (1f - slide)));
        canvas.translate(24 * slide, -24 * slide);
        canvas.drawPath(cut, mark);
        canvas.restore();

        float at = left + initial;
        for (int i = 1; i < word.length(); i++) {
            float p = ease(phase(1.15f + (i - 1) * 0.1f, 0.25f));
            name.setAlpha((int) (255 * p));
            canvas.drawText(word, i, i + 1, at, baseline + (1f - p) * 18 * dp, name);
            at += name.measureText(word, i, i + 1);
        }
        name.setAlpha(255);

        float s = ease(phase(1.85f, 0.45f));
        slogan.setTextSize(Math.min(24 * dp, getWidth() / 17f));
        slogan.setAlpha((int) (220 * s));
        canvas.drawText(line, getWidth() / 2f, baseline + 64 * dp + (1f - s) * 16 * dp, slogan);
    }

    /** The "Structural E" from the brand system, on its 64 unit grid. */
    private static Path emblemBody() {
        Path p = new Path();
        p.moveTo(10, 16);
        p.cubicTo(10, 12.69f, 12.69f, 10, 16, 10);
        float[] points = {36.5f, 10, 30.5f, 21, 21, 21, 21, 27, 42, 27, 42, 37, 21, 37,
                21, 43, 54, 43, 54, 54, 16, 54};
        for (int i = 0; i < points.length; i += 2) {
            p.lineTo(points[i], points[i + 1]);
        }
        p.cubicTo(12.69f, 54, 10, 51.31f, 10, 48);
        p.close();
        return p;
    }

    private static Path emblemCut() {
        Path p = new Path();
        p.moveTo(39.5f, 10);
        p.lineTo(54, 10);
        p.lineTo(54, 21);
        p.lineTo(33.5f, 21);
        p.close();
        return p;
    }
}
