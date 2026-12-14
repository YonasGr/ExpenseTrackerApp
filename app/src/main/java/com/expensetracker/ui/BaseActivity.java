package com.expensetracker.ui;

import android.content.Intent;

import androidx.annotation.IdRes;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.R;
import com.expensetracker.budget.BudgetActivity;
import com.expensetracker.reports.DashboardActivity;
import com.expensetracker.reports.ReportsActivity;
import com.expensetracker.transaction.TransactionListActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Shared behaviour of signed-in screens: the session guard, the toolbar, and the bottom
 * navigation between the four top-level screens. The Dashboard is the root of the back stack;
 * switching between the other tabs replaces the current screen so Back always returns to it.
 */
public abstract class BaseActivity extends AppCompatActivity {

    private BottomNavigationView bottomNav;
    @IdRes
    private int selectedNavId;

    /** Sends the user to Login and returns false when nobody is signed in. */
    protected boolean requireSession() {
        if (!ExpensetrackerApp.from(this).getSessionManager().isSignedIn()) {
            Navigator.openLogin(this);
            return false;
        }
        return true;
    }

    protected void setUpToolbar(@StringRes int title, boolean showUp) {
        setSupportActionBar((MaterialToolbar) findViewById(R.id.toolbar));
        setTitle(title);
        if (showUp && getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    protected void setUpBottomNav(@IdRes int selectedItemId) {
        selectedNavId = selectedItemId;
        bottomNav = findViewById(R.id.bottom_nav);
        bottomNav.setSelectedItemId(selectedItemId);
        bottomNav.setOnItemSelectedListener(item -> {
            navigateTo(item.getItemId());
            return true;
        });
    }

    /** Coming back to any screen is the moment recurring entries are brought up to date. */
    @Override
    protected void onStart() {
        super.onStart();
        ExpensetrackerApp app = ExpensetrackerApp.from(this);
        if (app.getSessionManager().isSignedIn()) {
            app.postDueEntries();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Coming back with Back leaves the tapped tab highlighted; restore this screen's own.
        if (bottomNav != null) {
            bottomNav.getMenu().findItem(selectedNavId).setChecked(true);
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void navigateTo(@IdRes int itemId) {
        Class<?> target;
        if (itemId == R.id.nav_transactions) {
            target = TransactionListActivity.class;
        } else if (itemId == R.id.nav_budget) {
            target = BudgetActivity.class;
        } else if (itemId == R.id.nav_reports) {
            target = ReportsActivity.class;
        } else {
            target = DashboardActivity.class;
        }
        if (target != DashboardActivity.class) {
            startActivity(new Intent(this, target));
        }
        if (!(this instanceof DashboardActivity)) {
            finish();
        }
    }
}
