package com.expensetracker.ui;

import android.app.Activity;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;

import com.expensetracker.R;
import com.google.android.material.snackbar.Snackbar;

/**
 * Failure feedback with a way forward. A Toast disappears with no action and cannot be reached by
 * a screen reader in time, so failures use a Snackbar that offers "Try again" when the operation
 * can safely be repeated. It sits above the bottom navigation bar when one is showing.
 */
public final class Feedback {

    private static final int RETRY_MILLIS = 8000;

    private Feedback() {
    }

    public static void error(Activity activity, @StringRes int message, @Nullable Runnable retry) {
        View root = activity.findViewById(android.R.id.content);
        if (root == null) {
            return;
        }
        Snackbar bar = Snackbar.make(root, message,
                retry == null ? Snackbar.LENGTH_LONG : RETRY_MILLIS);
        if (retry != null) {
            bar.setActionTextColor(ContextCompat.getColor(activity, R.color.snackbar_action));
            bar.setAction(R.string.action_retry, v -> retry.run());
        }
        View nav = activity.findViewById(R.id.bottom_nav);
        if (nav != null && nav.getVisibility() == View.VISIBLE) {
            bar.setAnchorView(nav);
        }
        bar.show();
    }
}
