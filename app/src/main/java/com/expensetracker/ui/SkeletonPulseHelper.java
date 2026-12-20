package com.expensetracker.ui;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Lightweight, reduced-motion-safe skeleton pulse controller for loading states.
 * Always call {@link #stop()} in {@code onStop()} or {@code onDestroyView()}.
 */
public final class SkeletonPulseHelper {

    private final View target;
    @Nullable
    private ObjectAnimator pulse;

    public SkeletonPulseHelper(@NonNull View target) {
        this.target = target;
    }

    public void start() {
        target.setVisibility(View.VISIBLE);
        if (!Motion.enabled()) {
            target.setAlpha(0.75f);
            return;
        }
        stopAnimator();
        pulse = ObjectAnimator.ofFloat(target, View.ALPHA, 0.45f, 1.0f);
        pulse.setDuration(850L);
        pulse.setRepeatMode(ValueAnimator.REVERSE);
        pulse.setRepeatCount(ValueAnimator.INFINITE);
        pulse.setInterpolator(new AccelerateDecelerateInterpolator());
        pulse.start();
    }

    public void hide() {
        stopAnimator();
        target.setVisibility(View.GONE);
        target.setAlpha(1f);
    }

    public void stop() {
        stopAnimator();
    }

    private void stopAnimator() {
        if (pulse != null) {
            pulse.cancel();
            pulse = null;
        }
    }
}
