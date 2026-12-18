package com.expensetracker.auth;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.onboarding.SetupPrefs;
import com.expensetracker.ui.Navigator;

/**
 * S1: restores the session and routes to the Dashboard or Login (FR-1.7). It has no layout; what the
 * person sees is the system splash screen (logo on a branded background) until the next screen is ready.
 */
public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Must run before super.onCreate: swaps the launch theme for Theme.ExpenseTracker.
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        if (ExpensetrackerApp.from(this).getSessionManager().isSignedIn()) {
            Navigator.openDashboard(this);
        } else if (!new SetupPrefs(this).isWelcomeSeen()) {
            Navigator.openWelcome(this);
        } else {
            Navigator.openLogin(this);
        }
    }
}
