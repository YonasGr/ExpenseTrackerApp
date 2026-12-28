package com.expensetracker.notifications;

import android.content.Context;
import android.content.SharedPreferences;

/** Per-user notification preferences and budget alert deduplication state. */
public final class NotificationPrefs {

    private static final String PREFS = "app_notifications";
    private static final String KEY_BUDGET = "budget_alerts";
    private static final String KEY_RECURRING = "recurring_alerts";
    private static final String KEY_DAILY = "daily_reminder";
    private static final String KEY_DAILY_HOUR = "daily_hour";
    private static final String KEY_DAILY_MINUTE = "daily_minute";
    private static final String KEY_BUDGET_DEDUP = "budget_dedup";

    public static final int DEFAULT_HOUR = 20;
    public static final int DEFAULT_MINUTE = 0;

    private NotificationPrefs() {
    }

    public static boolean isBudgetAlertsEnabled(Context context, long userId) {
        return prefs(context).getBoolean(key(KEY_BUDGET, userId), true);
    }

    public static void setBudgetAlertsEnabled(Context context, long userId, boolean enabled) {
        prefs(context).edit().putBoolean(key(KEY_BUDGET, userId), enabled).apply();
    }

    public static boolean isRecurringAlertsEnabled(Context context, long userId) {
        return prefs(context).getBoolean(key(KEY_RECURRING, userId), true);
    }

    public static void setRecurringAlertsEnabled(Context context, long userId, boolean enabled) {
        prefs(context).edit().putBoolean(key(KEY_RECURRING, userId), enabled).apply();
    }

    public static boolean isDailyReminderEnabled(Context context, long userId) {
        return prefs(context).getBoolean(key(KEY_DAILY, userId), false);
    }

    public static void setDailyReminderEnabled(Context context, long userId, boolean enabled) {
        prefs(context).edit().putBoolean(key(KEY_DAILY, userId), enabled).apply();
    }

    public static int getDailyHour(Context context, long userId) {
        return prefs(context).getInt(key(KEY_DAILY_HOUR, userId), DEFAULT_HOUR);
    }

    public static int getDailyMinute(Context context, long userId) {
        return prefs(context).getInt(key(KEY_DAILY_MINUTE, userId), DEFAULT_MINUTE);
    }

    public static void setDailyTime(Context context, long userId, int hour, int minute) {
        prefs(context).edit()
                .putInt(key(KEY_DAILY_HOUR, userId), hour)
                .putInt(key(KEY_DAILY_MINUTE, userId), minute)
                .apply();
    }

    public static boolean shouldNotifyBudget(Context context, long userId, String token) {
        return !prefs(context).getBoolean(budgetTokenKey(userId, token), false);
    }

    public static void markBudgetNotified(Context context, long userId, String token) {
        SharedPreferences preferences = prefs(context);
        String prefix = key(KEY_BUDGET_DEDUP, userId) + "_";
        String monthPrefix = prefix + token.substring(0, token.indexOf(':')) + "_";
        SharedPreferences.Editor edit = preferences.edit();
        for (String existing : preferences.getAll().keySet()) {
            if (existing.startsWith(prefix) && !existing.startsWith(monthPrefix)) {
                edit.remove(existing);
            }
        }
        edit.putBoolean(budgetTokenKey(userId, token), true).apply();
    }

    private static String budgetTokenKey(long userId, String token) {
        return key(KEY_BUDGET_DEDUP, userId) + "_" + token;
    }

    private static String key(String name, long userId) {
        return name + "_" + userId;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
