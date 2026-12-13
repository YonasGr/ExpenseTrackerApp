package com.expensetracker.reports;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.R;
import com.expensetracker.auth.ProfileActivity;
import com.expensetracker.auth.ProfileViewModel;
import com.expensetracker.data.entity.User;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.Navigator;
import com.google.android.material.appbar.MaterialToolbar;

/** S4 Dashboard. Shows the signed-in user and an empty state until transactions exist (M3). */
public class DashboardActivity extends AppCompatActivity {

    private TextView tvGreeting;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!ExpensetrackerApp.from(this).getSessionManager().isSignedIn()) {
            Navigator.openLogin(this);
            return;
        }
        setContentView(R.layout.activity_dashboard);
        setSupportActionBar((MaterialToolbar) findViewById(R.id.toolbar));
        setTitle(R.string.dashboard_title);

        tvGreeting = findViewById(R.id.tv_greeting);
        ((TextView) findViewById(R.id.tv_income)).setText(MoneyFormatter.format(0));
        ((TextView) findViewById(R.id.tv_expense)).setText(MoneyFormatter.format(0));
        ((TextView) findViewById(R.id.tv_balance)).setText(MoneyFormatter.format(0));

        new ViewModelProvider(this).get(ProfileViewModel.class)
                .getUser().observe(this, this::showGreeting);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_dashboard, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_profile) {
            startActivity(new Intent(this, ProfileActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showGreeting(User user) {
        if (user != null) {
            tvGreeting.setText(getString(R.string.dashboard_greeting, user.fullName));
        }
    }
}
