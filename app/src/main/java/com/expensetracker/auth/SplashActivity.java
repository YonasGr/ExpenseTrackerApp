package com.expensetracker.auth;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import com.expensetracker.ui.Motion;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.onboarding.SetupPrefs;
import com.expensetracker.ui.Navigator;

/**
 * S1: restores the session and routes to the Dashboard or Login (FR-1.7). An animated name and slogan play first.
 */
public class SplashActivity extends AppCompatActivity {

    private SplashView splash;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Must run before super.onCreate: swaps the launch theme for Theme.ExpenseTracker.
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        if (!Motion.enabled()) {
            route();
            return;
        }
        splash = new SplashView(this);
        splash.setOnClickListener(v -> splash.finishNow()); // tap to skip
        setContentView(splash);
        androidx.core.view.WindowCompat.getInsetsController(getWindow(), splash)
                .setAppearanceLightStatusBars(false);
        splash.play(this::route);
    }

    private void route() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        SessionManager session = ExpensetrackerApp.from(this).getSessionManager();
        if (session.isLocal() && SupabaseAuth.configured()) {
            Navigator.openLogin(this); // PIN-only accounts link to Google once
        } else if (session.isSignedIn()) {
            Navigator.openDashboard(this);
        } else if (!new SetupPrefs(this).isWelcomeSeen()) {
            Navigator.openWelcome(this);
        } else {
            Navigator.openLogin(this);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (splash != null) {
            splash.finishNow(); // route() ignores a destroyed activity
        }
    }
}
