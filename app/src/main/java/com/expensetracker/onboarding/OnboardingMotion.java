package com.expensetracker.onboarding;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.expensetracker.ui.Motion;

/** Staggered bouncy entrance for one onboarding page, then a gentle idle float for its art. */
final class OnboardingMotion {

    private ObjectAnimator idle;
    private int order;

    void play(View page, View art) {
        stop();
        if (!Motion.enabled() || !(page instanceof ViewGroup)) {
            return;
        }
        order = 0;
        ViewGroup group = (ViewGroup) page;
        float dp = page.getResources().getDisplayMetrics().density;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child != art) {
                enter(child, dp);
            }
        }
        if (art != null) {
            art.setRotation(-60f);
            art.setTranslationY(-32 * dp);
            art.animate().rotation(-6f).translationY(0f).setDuration(700)
                    .setInterpolator(new OvershootInterpolator(1.6f))
                    .withEndAction(() -> {
                        idle = ObjectAnimator.ofPropertyValuesHolder(art,
                                PropertyValuesHolder.ofFloat(View.ROTATION, -6f, 6f),
                                PropertyValuesHolder.ofFloat(View.TRANSLATION_Y, 0f, -8 * dp));
                        idle.setDuration(1800);
                        idle.setRepeatCount(ValueAnimator.INFINITE);
                        idle.setRepeatMode(ValueAnimator.REVERSE);
                        idle.setInterpolator(new AccelerateDecelerateInterpolator());
                        idle.start();
                    }).start();
        }
    }

    /** Containers slide in, and their rows, chips and icons follow one after another. */
    private void enter(View view, float dp) {
        long delay = 70L * order++;
        boolean icon = !(view instanceof TextView) && !(view instanceof ViewGroup);
        view.setAlpha(0f);
        view.setTranslationY(36 * dp);
        view.setScaleX(icon ? 0.3f : 0.9f);
        view.setScaleY(icon ? 0.3f : 0.9f);
        view.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f)
                .setStartDelay(delay).setDuration(520)
                .setInterpolator(new OvershootInterpolator(1.4f)).start();
        if (view instanceof ProgressBar) {
            ProgressBar bar = (ProgressBar) view;
            if (bar.getTag() == null) {
                bar.setTag(bar.getProgress()); // remember the real value across replays
            }
            ObjectAnimator fill = ObjectAnimator.ofInt(bar, "progress", 0, (int) bar.getTag());
            fill.setStartDelay(delay + 250);
            fill.setDuration(900);
            fill.start();
        } else if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                enter(group.getChildAt(i), dp);
            }
        }
    }

    void stop() {
        if (idle != null) {
            idle.cancel();
            idle = null;
        }
    }
}
