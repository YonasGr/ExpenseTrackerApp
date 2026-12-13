package com.expensetracker.auth;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.ui.Navigator;

/** S1: restores the session and routes to the Dashboard or Login (FR-1.7). Shows no UI. */
public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (ExpensetrackerApp.from(this).getSessionManager().isSignedIn()) {
            Navigator.openDashboard(this);
        } else {
            Navigator.openLogin(this);
        }
    }
}
