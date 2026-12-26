package com.expensetracker.sms;

import android.content.Context;

/** Whether the person has turned bank-message sync on. Off until they choose it. */
public final class SmsSyncPrefs {

    private static final String FILE = "sms_sync";
    private static final String ENABLED = "enabled";

    private SmsSyncPrefs() {
    }

    public static boolean isEnabled(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(ENABLED, false);
    }

    public static void setEnabled(Context context, boolean enabled) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(ENABLED, enabled).apply();
    }

    /** Set at registration so the home screen asks for message access once. */
    public static void setAskOnHome(Context context, boolean ask) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean("askOnHome", ask).apply();
    }

    public static boolean shouldAskOnHome(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("askOnHome", false);
    }

    public static long lastSync(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getLong("lastSync", 0L);
    }

    public static void setLastSync(Context context, long time) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putLong("lastSync", time).apply();
    }
}
