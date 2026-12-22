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

    /** A plain-language note on what the last import or incoming message did. */
    public static void setReport(Context context, String report) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString("report", report).apply();
    }

    public static String getReport(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("report", "");
    }

    public static long lastSync(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getLong("lastSync", 0L);
    }

    public static void setLastSync(Context context, long time) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putLong("lastSync", time).apply();
    }
}
