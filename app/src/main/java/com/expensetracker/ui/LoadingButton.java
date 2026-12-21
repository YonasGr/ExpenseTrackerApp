package com.expensetracker.ui;

import android.app.Activity;
import android.os.SystemClock;
import android.view.View;
import android.view.animation.OvershootInterpolator;

/** Squeezes a button into the expressive loading indicator laid over it, and back again. */
public final class LoadingButton {

    private LoadingButton() {
    }

    private static final long MIN_BUSY_MS = 1100;
    private static final long SETTLE_MS = 500;

    /** Time still needed before the indicator has been visible long enough. */
    private static long remaining(View button) {
        Object started = button.getTag();
        return started instanceof Long
                ? Math.max(0, (long) started + MIN_BUSY_MS - SystemClock.uptimeMillis()) : 0;
    }

    public static void show(View button, View indicator, boolean busy) {
        if (busy) {
            button.setTag(SystemClock.uptimeMillis());
            apply(button, indicator, true);
        } else {
            button.postDelayed(() -> apply(button, indicator, false), remaining(button));
        }
    }

    /** After success: finish loading, restore the button, fade the screen, then move on. */
    public static void finish(Activity activity, View button, View indicator, Runnable next) {
        long wait = remaining(button);
        show(button, indicator, false);
        View content = activity.findViewById(android.R.id.content);
        button.postDelayed(() -> {
            button.setEnabled(false); // no second tap while leaving
            content.animate().alpha(0f).setDuration(Motion.enabled() ? 250 : 0)
                    .withEndAction(() -> {
                        if (!activity.isFinishing() && !activity.isDestroyed()) {
                            next.run();
                        }
                    }).start();
        }, wait + SETTLE_MS);
    }

    private static void apply(View button, View indicator, boolean busy) {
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
