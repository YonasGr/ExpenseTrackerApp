package com.expensetracker.onboarding;

import android.animation.ObjectAnimator;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.expensetracker.ui.Motion;

/** Staggered bouncy entrance for one onboarding page, then replays its art. */
final class OnboardingMotion {

    private int order;

    void play(View page, View art) {
        if (!Motion.enabled() || !(page instanceof ViewGroup)) {
            return;
        }
        order = 0;
        ViewGroup group = (ViewGroup) page;
        if (group instanceof android.widget.ScrollView && group.getChildCount() > 0) {
            group = (ViewGroup) group.getChildAt(0);
        }
        float dp = page.getResources().getDisplayMetrics().density;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child != art) {
                enter(child, dp);
            }
        }
        if (art instanceof ViewGroup) {
            ViewGroup pieces = (ViewGroup) art;
            for (int i = 0; i < pieces.getChildCount(); i++) {
                enter(pieces.getChildAt(i), dp);
            }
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
}
