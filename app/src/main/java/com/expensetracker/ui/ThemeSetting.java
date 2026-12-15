package com.expensetracker.ui;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

/**
 * Light, dark, or automatic (FR-1.12). The choice belongs to the device, not to an account, so it
 * stays the same after signing out and is used on the sign-in screen too.
 */
public final class ThemeSetting {

    /** Follows the phone's dark theme setting; light on versions that have none. */
    public static final String AUTO = "auto";
    public static final String LIGHT = "light";
    public static final String DARK = "dark";

    private static final String PREFS_NAME = "settings";
    private static final String KEY_THEME = "theme";

    private ThemeSetting() {
    }

    public static String load(Context context) {
        return normalize(prefs(context).getString(KEY_THEME, AUTO));
    }

    /** Stores the choice and applies it; open screens are redrawn in the new theme. */
    public static void save(Context context, String choice) {
        String value = normalize(choice);
        prefs(context).edit().putString(KEY_THEME, value).apply();
        AppCompatDelegate.setDefaultNightMode(nightModeFor(value));
    }

    /** Applies the stored choice; called once when the app starts. */
    public static void apply(Context context) {
        AppCompatDelegate.setDefaultNightMode(nightModeFor(load(context)));
    }

    /** The AppCompat night mode for a stored choice; anything unknown counts as automatic. */
    public static int nightModeFor(String choice) {
        switch (normalize(choice)) {
            case LIGHT:
                return AppCompatDelegate.MODE_NIGHT_NO;
            case DARK:
                return AppCompatDelegate.MODE_NIGHT_YES;
            default:
                return AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        }
    }

    static String normalize(String choice) {
        return LIGHT.equals(choice) || DARK.equals(choice) ? choice : AUTO;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
