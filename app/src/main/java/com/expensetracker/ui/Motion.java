package com.expensetracker.ui;

import android.animation.ValueAnimator;
import android.os.Build;

/**
 * One answer to "may this screen animate?". It follows the system "remove animations" setting
 * (the Android counterpart of prefers-reduced-motion). Decorative motion checks this first and,
 * when it is false, applies the end state immediately.
 */
public final class Motion {

    private Motion() {
    }

    public static boolean enabled() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled();
    }
}
