package com.expensetracker.ui;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Calendar;
import java.util.HashSet;
import java.util.Set;

/**
 * Days the person confirmed they spent nothing. A day with no entry may only be a day not logged,
 * so nothing counts until they say so, and an expense added later overrides the confirmation.
 */
public final class QuietDays {
    private static final String FILE = "quiet_days";

    private QuietDays() {
    }

    public static String key(long day) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(day);
        return String.valueOf(c.get(Calendar.YEAR) * 10000 + (c.get(Calendar.MONTH) + 1) * 100
                + c.get(Calendar.DAY_OF_MONTH));
    }

    public static Set<String> load(Context context, long userId) {
        return new HashSet<>(prefs(context).getStringSet("u" + userId, new HashSet<>()));
    }

    public static void confirm(Context context, long userId, Iterable<Long> days) {
        Set<String> set = load(context, userId);
        for (long day : days) {
            set.add(key(day));
        }
        prefs(context).edit().putStringSet("u" + userId, set).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }
}
