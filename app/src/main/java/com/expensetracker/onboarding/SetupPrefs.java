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

    /** Holds setup answers given before there is an account. */
    public void savePending(android.content.Intent plan) {
        java.util.ArrayList<String> areas =
                plan.getStringArrayListExtra(BuildingPlanActivity.EXTRA_AREAS);
        prefs.edit()
                .putString("p_goal", plan.getStringExtra(BuildingPlanActivity.EXTRA_GOAL))
                .putString("p_pay", plan.getStringExtra(BuildingPlanActivity.EXTRA_PAY))
                .putFloat("p_income",
                        (float) plan.getDoubleExtra(BuildingPlanActivity.EXTRA_INCOME, 0))
                .putFloat("p_savings",
                        (float) plan.getDoubleExtra(BuildingPlanActivity.EXTRA_SAVINGS, 0))
                .putString("p_name", plan.getStringExtra(BuildingPlanActivity.EXTRA_SAVINGS_NAME))
                .putString("p_areas", areas == null ? "" : android.text.TextUtils.join("\n", areas))
                .apply();
    }

    public boolean hasPending() {
        return prefs.contains("p_goal");
    }

    public void clearPending() {
        prefs.edit().remove("p_goal").remove("p_pay").remove("p_income")
                .remove("p_savings").remove("p_name").remove("p_areas").apply();
    }

    /** The plan screen for the held answers, or null. Each set of answers is used once. */
    public android.content.Intent takePending(Context context) {
        if (!hasPending()) {
            return null;
        }
        java.util.ArrayList<String> areas = new java.util.ArrayList<>();
        for (String area : prefs.getString("p_areas", "").split("\n")) {
            if (!area.isEmpty()) {
                areas.add(area);
            }
        }
        android.content.Intent plan = new android.content.Intent(context, BuildingPlanActivity.class)
                .putExtra(BuildingPlanActivity.EXTRA_GOAL, prefs.getString("p_goal", null))
                .putExtra(BuildingPlanActivity.EXTRA_PAY, prefs.getString("p_pay", null))
                .putExtra(BuildingPlanActivity.EXTRA_INCOME, (double) prefs.getFloat("p_income", 0))
                .putExtra(BuildingPlanActivity.EXTRA_SAVINGS, (double) prefs.getFloat("p_savings", 0))
                .putExtra(BuildingPlanActivity.EXTRA_SAVINGS_NAME, prefs.getString("p_name", null))
                .putStringArrayListExtra(BuildingPlanActivity.EXTRA_AREAS, areas);
        clearPending();
        return plan;
    }

    public boolean werePermissionsAsked() {
        return prefs.getBoolean("perms_asked", false);
    }

    public void markPermissionsAsked() {
        prefs.edit().putBoolean("perms_asked", true).apply();
    }

    private static String key(long userId, String name) {
        return "user_" + userId + "_" + name;
    }
}
