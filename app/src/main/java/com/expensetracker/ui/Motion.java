package com.expensetracker.ui;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.os.Build;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.interpolator.view.animation.FastOutSlowInInterpolator;

/**
 * Motion and tactile feedback helpers. Respects the system "remove animations" setting
 * ({@link ValueAnimator#areAnimatorsEnabled()}) so reduced-motion users never get forced motion.
 */
public final class Motion {

    private static final float PRESSED_SCALE = 0.96f;
    private static final long PRESS_DURATION_MS = 90L;
    private static final long RELEASE_DURATION_MS = 180L;
    private static final long COUNT_DURATION_MS = 450L;
    private static long lastHapticAt;

    private Motion() {
    }

    public static boolean enabled() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled();
    }

    /** Subtle scale-down on press for interactive cards and primary buttons. */
    @SuppressLint("ClickableViewAccessibility")
    public static void attachTactilePress(@NonNull View view) {
        view.setOnTouchListener((v, event) -> {
            if (!enabled()) {
                return false;
            }
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                v.animate().cancel();
                v.animate().scaleX(PRESSED_SCALE).scaleY(PRESSED_SCALE)
                        .setDuration(PRESS_DURATION_MS)
                        .setInterpolator(new DecelerateInterpolator())
                        .start();
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                v.animate().cancel();
                v.animate().scaleX(1f).scaleY(1f)
                        .setDuration(RELEASE_DURATION_MS)
                        .setInterpolator(new DecelerateInterpolator())
                        .start();
            }
            return false;
        });
    }

    /** Smoothly counts up a currency amount on a TextView, falling back immediately when motion is off. */
    public static void animateMoney(@NonNull TextView view, double targetAmount) {
        Object tag = view.getTag(com.expensetracker.R.id.tv_hero);
        double from = tag instanceof Double ? (Double) tag : 0.0;
        view.setTag(com.expensetracker.R.id.tv_hero, targetAmount);
        if (!enabled() || Math.abs(targetAmount - from) < 0.01) {
            view.setText(MoneyFormatter.format(targetAmount));
            return;
        }
        ValueAnimator animator = ValueAnimator.ofFloat((float) from, (float) targetAmount);
        animator.setDuration(COUNT_DURATION_MS);
        animator.setInterpolator(new FastOutSlowInInterpolator());
        animator.addUpdateListener(a -> {
            float current = (float) a.getAnimatedValue();
            view.setText(MoneyFormatter.format(current));
        });
        animator.start();
    }

    public static void tapHaptic(@NonNull View view) {
        feedback(view, HapticFeedbackConstants.KEYBOARD_TAP);
    }

    /** Plays one tactile response, suppressing a second callback from the same physical tap. */
    public static void feedback(@NonNull View view, int constant) {
        long now = SystemClock.uptimeMillis();
        if (now - lastHapticAt < 100L) {
            return;
        }
        lastHapticAt = now;
        view.performHapticFeedback(constant);
    }

    public static void confirmHaptic(@NonNull View view) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM);
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        }
    }
}
