package com.expensetracker.auth;

import android.content.Context;
import android.content.SharedPreferences;

/** Per-user preference for unlocking the app with device biometrics alongside App PIN. */
public final class BiometricLockPrefs {

    private static final String PREFS = "app_biometric";
    private static final String KEY_ENABLED = "enabled";

    private BiometricLockPrefs() {
    }

    public static boolean isEnabled(Context context, long userId) {
        return preferences(context).getBoolean(key(userId), false);
    }

    public static void setEnabled(Context context, long userId, boolean enabled) {
        preferences(context).edit().putBoolean(key(userId), enabled).apply();
    }

    private static String key(long userId) {
        return KEY_ENABLED + "_" + userId;
    }

    private static SharedPreferences preferences(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
