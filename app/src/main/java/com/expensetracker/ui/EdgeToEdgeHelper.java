package com.expensetracker.ui;

import android.content.res.Configuration;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.ComponentActivity;
import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Enables edge-to-edge rendering and applies system bar + IME insets without clobbering XML
 * padding. Activities with a bottom navigation bar keep bottom-nav clearance on the bar itself.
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

    public static void applyBottomNavInsets(@NonNull View navHost) {
        if (!(navHost.getLayoutParams() instanceof ViewGroup.MarginLayoutParams)) {
            return;
        }
        final ViewGroup.MarginLayoutParams initial =
                (ViewGroup.MarginLayoutParams) navHost.getLayoutParams();
        final int baseLeft = initial.leftMargin;
        final int baseRight = initial.rightMargin;
        final int baseBottom = initial.bottomMargin;

        ViewCompat.setOnApplyWindowInsetsListener(navHost, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            if (v.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams lp =
                        (ViewGroup.MarginLayoutParams) v.getLayoutParams();
                lp.leftMargin = baseLeft + bars.left;
                lp.rightMargin = baseRight + bars.right;
                lp.bottomMargin = baseBottom + bars.bottom;
                v.setLayoutParams(lp);
            }
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(navHost);
    }
}
