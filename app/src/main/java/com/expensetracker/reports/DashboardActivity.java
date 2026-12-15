package com.expensetracker.reports;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.R;
import com.expensetracker.auth.ProfileActivity;
import com.expensetracker.auth.ProfileViewModel;
import com.expensetracker.budget.BudgetMath;
import com.expensetracker.budget.CategoryActivity;
import com.expensetracker.data.entity.User;
import com.expensetracker.planning.GoalsActivity;
import com.expensetracker.planning.RecurringActivity;
import com.expensetracker.transaction.TransactionAdapter;
import com.expensetracker.transaction.TransactionFormActivity;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.Colors;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.MonthSelectorView;

/** S4: the month at a glance - totals, budget context and the latest transactions. */
public class DashboardActivity extends BaseActivity {

    private TextView greetingView;
    private TextView incomeView;
    private TextView expenseView;
    private TextView balanceView;
    private View emptyState;
    private View recentHeading;
    private View recentList;
    private View budgetCard;
    private TextView budgetSummary;
    private ProgressBar budgetProgress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_dashboard);
        setUpToolbar(R.string.nav_dashboard, false);
        setUpBottomNav(R.id.nav_dashboard);

        greetingView = findViewById(R.id.tv_greeting);
        incomeView = findViewById(R.id.tv_income);
        expenseView = findViewById(R.id.tv_expense);
        balanceView = findViewById(R.id.tv_balance);
        emptyState = findViewById(R.id.empty_state);
        recentHeading = findViewById(R.id.tv_recent_heading);
        recentList = findViewById(R.id.rv_recent);
        budgetCard = findViewById(R.id.card_budget);
        budgetSummary = findViewById(R.id.tv_budget_summary);
        budgetProgress = findViewById(R.id.pb_overall_budget);

        SummaryViewModel summary = new ViewModelProvider(this).get(SummaryViewModel.class);
        MonthSelectorView selector = findViewById(R.id.month_selector);
        selector.setMonth(summary.getMonth().getValue());
        selector.setOnMonthChangeListener(summary::setMonth);

        TransactionAdapter adapter = new TransactionAdapter(item ->
                startActivity(new Intent(this, TransactionFormActivity.class)
                        .putExtra(TransactionFormActivity.EXTRA_ID, item.transaction.id)));
        ((RecyclerView) recentList).setAdapter(adapter);

        summary.getTotals().observe(this, this::showTotals);
        summary.getOverall().observe(this, this::showOverall);
        summary.getRecent().observe(this, adapter::submitList);
        TextView comparisonView = findViewById(R.id.tv_comparison);
        summary.getComparison().observe(this, comparison ->
                ComparisonText.show(comparisonView, comparison, summary.getMonth().getValue()));

        new ViewModelProvider(this).get(ProfileViewModel.class)
                .getUser().observe(this, this::showGreeting);
        findViewById(R.id.fab_add).setOnClickListener(
                v -> startActivity(new Intent(this, TransactionFormActivity.class)));
        findViewById(R.id.btn_empty_add).setOnClickListener(
                v -> startActivity(new Intent(this, TransactionFormActivity.class)));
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
        if (item.getItemId() == R.id.action_categories) {
            startActivity(new Intent(this, CategoryActivity.class));
            return true;
        }
        if (item.getItemId() == R.id.action_recurring) {
            startActivity(new Intent(this, RecurringActivity.class));
            return true;
        }
        if (item.getItemId() == R.id.action_goals) {
            startActivity(new Intent(this, GoalsActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showGreeting(User user) {
        if (user != null) {
            greetingView.setText(getString(R.string.dashboard_greeting, user.fullName));
        }
    }

    private void showTotals(PeriodTotals totals) {
        incomeView.setText(MoneyFormatter.format(totals.income));
        expenseView.setText(MoneyFormatter.format(totals.expense));
        balanceView.setText(MoneyFormatter.format(totals.balance()));
        incomeView.setTextColor(ContextCompat.getColor(this, R.color.income));
        expenseView.setTextColor(ContextCompat.getColor(this, R.color.on_surface));
        balanceView.setTextColor(ContextCompat.getColor(this,
                totals.balance() >= 0 ? R.color.on_surface : R.color.negative));

        int withData = totals.hasTransactions ? View.VISIBLE : View.GONE;
        recentHeading.setVisibility(withData);
        recentList.setVisibility(withData);
        emptyState.setVisibility(totals.hasTransactions ? View.GONE : View.VISIBLE);
        findViewById(R.id.fab_add).setVisibility(withData);
    }

    private void showOverall(BudgetMath.Overall overall) {
        budgetCard.setVisibility(overall.hasBudget() ? View.VISIBLE : View.GONE);
        if (!overall.hasBudget()) {
            return;
        }
        budgetSummary.setText(getString(R.string.dashboard_budget_summary,
                MoneyFormatter.format(overall.spent), MoneyFormatter.format(overall.limit)));
        budgetProgress.setProgress(BudgetMath.progress(overall.spent, overall.limit));
        budgetProgress.setProgressTintList(ColorStateList.valueOf(
                Colors.barForLevel(this, BudgetMath.level(overall.spent, overall.limit))));
    }
}
