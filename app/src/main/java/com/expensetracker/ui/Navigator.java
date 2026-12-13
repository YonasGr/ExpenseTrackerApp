package com.expensetracker.ui;

import android.app.Activity;
import android.content.Intent;

import com.expensetracker.auth.LoginActivity;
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
