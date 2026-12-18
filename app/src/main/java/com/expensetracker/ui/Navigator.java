package com.expensetracker.ui;

import android.app.Activity;
import android.content.Intent;

import com.expensetracker.auth.LoginActivity;
import com.expensetracker.onboarding.OnboardingActivity;
import com.expensetracker.onboarding.SetupActivity;
import com.expensetracker.reports.DashboardActivity;

/**
 * Moves between the signed-out and signed-in parts of the app. Both calls clear the back stack so
 * Back can never return to an authenticated screen after sign-out, or to Login after sign-in.
 */
public final class Navigator {

    private Navigator() {
    }

    public static void openDashboard(Activity from) {
        restartAt(from, DashboardActivity.class);
    }

    /** After creating an account: the setup flow, which can be skipped at any step. */
    public static void openSetup(Activity from) {
        restartAt(from, SetupActivity.class);
    }

    /** First launch only: the welcome pages, which lead on to Login. */
    public static void openWelcome(Activity from) {
        restartAt(from, OnboardingActivity.class);
    }

    public static void openLogin(Activity from) {
        restartAt(from, LoginActivity.class);
    }

    private static void restartAt(Activity from, Class<? extends Activity> target) {
        Intent intent = new Intent(from, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        from.startActivity(intent);
        from.finish();
    }
}
