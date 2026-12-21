package com.expensetracker.ui;

import android.view.View;
import android.view.animation.OvershootInterpolator;

/** Squeezes a button into the expressive loading indicator laid over it, and back again. */
public final class LoadingButton {

    private LoadingButton() {
    }

    public static void show(View button, View indicator, boolean busy) {
        button.setEnabled(!busy);
        button.animate().cancel();
        indicator.animate().cancel();
        long duration = Motion.enabled() ? 280 : 0;
        float squeezed = button.getWidth() > 0
                ? (float) button.getHeight() / button.getWidth() : 1f;
        if (busy) {
            indicator.setVisibility(View.VISIBLE);
            indicator.setAlpha(0f);
            indicator.setScaleX(0.6f);
            indicator.setScaleY(0.6f);
            indicator.animate().alpha(1f).scaleX(1f).scaleY(1f)
                    .setStartDelay(duration / 2).setDuration(duration)
                    .setInterpolator(new OvershootInterpolator()).start();
        } else {
            indicator.setVisibility(View.GONE);
        }
        button.animate().scaleX(busy ? squeezed : 1f).alpha(busy ? 0f : 1f)
                .setDuration(duration).start();
    }
}
