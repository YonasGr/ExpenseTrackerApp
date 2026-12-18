package com.expensetracker.onboarding;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Remembers two things on the device: whether the welcome screens have been shown, and for each
 * account whether the setup flow was finished or skipped (so it is offered once, not on every sign-in).
 */
public final class SetupPrefs {

    private static final String FILE = "setup";
    private static final String KEY_WELCOME_SEEN = "welcome_seen";

    private final SharedPreferences prefs;

    public SetupPrefs(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public boolean isWelcomeSeen() {
        return prefs.getBoolean(KEY_WELCOME_SEEN, false);
    }

    public void markWelcomeSeen() {
        prefs.edit().putBoolean(KEY_WELCOME_SEEN, true).apply();
    }

    public boolean isSetupDone(long userId) {
        return prefs.getBoolean(key(userId, "done"), false);
    }

    public void markSetupDone(long userId) {
        prefs.edit().putBoolean(key(userId, "done"), true).apply();
    }

    public void saveAnswers(long userId, SetupPlan plan) {
        prefs.edit()
                .putString(key(userId, "goal"), plan.getMainGoal())
                .putString(key(userId, "pay"), plan.getPaySchedule())
                .putFloat(key(userId, "income"), (float) plan.getMonthlyIncome())
                .apply();
    }

    /** The goal chosen on step 1, or {@link SetupPlan#GOAL_BUDGET} when none was saved. */
    public String mainGoal(long userId) {
        return prefs.getString(key(userId, "goal"), SetupPlan.GOAL_BUDGET);
    }

    private static String key(long userId, String name) {
        return "user_" + userId + "_" + name;
    }
}
