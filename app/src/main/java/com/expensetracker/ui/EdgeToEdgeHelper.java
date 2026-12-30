package com.expensetracker.ui;

import android.content.res.Configuration;
import android.graphics.Color;
import android.view.View;

import androidx.activity.ComponentActivity;
import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Enables edge-to-edge rendering and applies system bar + IME insets without clobbering XML
 * padding. Material navigation components handle their own system-bar insets.
 */
public final class EdgeToEdgeHelper {

    private EdgeToEdgeHelper() {
    }

    public static void enable(@NonNull ComponentActivity activity) {
        boolean isNight = (activity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        SystemBarStyle style = isNight
                ? SystemBarStyle.dark(Color.TRANSPARENT)
                : SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT);
        EdgeToEdge.enable(activity, style, style);
    }

    public static void applyRootInsets(@NonNull View root) {
        applyRootInsets(root, true, true);
    }

    public static void applyRootInsets(@NonNull View root, boolean applyTop, boolean applyBottom) {
        final int initialLeft = root.getPaddingLeft();
        final int initialTop = root.getPaddingTop();
        final int initialRight = root.getPaddingRight();
        final int initialBottom = root.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            int bottom = applyBottom ? Math.max(bars.bottom, ime.bottom) : 0;
            v.setPadding(
                    initialLeft + bars.left,
                    initialTop + (applyTop ? bars.top : 0),
                    initialRight + bars.right,
                    initialBottom + bottom);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    /** Adds the system navigation bar inset to a FAB's XML bottom margin so it clears the dock. */
    public static void applyFabBottomInset(@NonNull View fab) {
        if (!(fab.getLayoutParams() instanceof android.view.ViewGroup.MarginLayoutParams)) {
            return;
        }
        final int initialBottom =
                ((android.view.ViewGroup.MarginLayoutParams) fab.getLayoutParams()).bottomMargin;
        ViewCompat.setOnApplyWindowInsetsListener(fab, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            android.view.ViewGroup.MarginLayoutParams lp =
                    (android.view.ViewGroup.MarginLayoutParams) v.getLayoutParams();
            lp.bottomMargin = initialBottom + bars.bottom;
            v.setLayoutParams(lp);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(fab);
    }


    /**
     * The painted header of the sign-in screens: it runs under the status bar and takes the given
     * share of the screen, growing further if large text needs it.
     */
    public static void paintedHeader(android.app.Activity activity, android.view.View header,
            float share) {
        header.setMinimumHeight(Math.round(
                activity.getResources().getDisplayMetrics().heightPixels * share));
        androidx.core.view.WindowCompat.getInsetsController(activity.getWindow(),
                activity.getWindow().getDecorView()).setAppearanceLightStatusBars(false);
        int top = header.getPaddingTop();
        android.view.View content = activity.findViewById(android.R.id.content);
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(content, (v, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(
                    androidx.core.view.WindowInsetsCompat.Type.systemBars()
                            | androidx.core.view.WindowInsetsCompat.Type.ime());
            header.setPadding(header.getPaddingLeft(), top + bars.top,
                    header.getPaddingRight(), header.getPaddingBottom());
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            return insets;
        });
        androidx.core.view.ViewCompat.requestApplyInsets(content);
    }
}
