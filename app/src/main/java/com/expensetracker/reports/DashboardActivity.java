package com.expensetracker.reports;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.LayoutInflater;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import com.expensetracker.R;
import com.expensetracker.auth.ProfileActivity;
import com.expensetracker.auth.ProfileViewModel;
import com.expensetracker.budget.BudgetMath;
import com.expensetracker.budget.CategoryActivity;
import com.expensetracker.budget.BudgetActivity;
import com.expensetracker.data.entity.Goal;
import com.expensetracker.data.entity.User;
import com.expensetracker.data.model.BudgetWithSpent;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.RecurringWithCategory;
import com.expensetracker.planning.GoalMath;
import com.expensetracker.planning.PlanningViewModel;
import com.expensetracker.transaction.TransactionListActivity;
import com.expensetracker.ui.Dates;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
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
    private View budgetAlert;
    private TextView budgetUsedView;
    private TextView balanceCaption;
    private NestedScrollView dashboardScroll;
    private ExtendedFloatingActionButton addFab;
    private boolean hasTransactions;
    private LinearLayout plansList;
    private View plansHeading;
    private List<Goal> goals = new ArrayList<>();
    private List<RecurringWithCategory> recurring = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_dashboard);
        dashboardScroll = findViewById(R.id.scroll_content);
        addFab = findViewById(R.id.fab_add);
        setAddFabVisible(false);
        dashboardScroll.setOnScrollChangeListener((NestedScrollView view, int scrollX,
                int scrollY, int oldScrollX, int oldScrollY) ->
                setAddFabVisible(hasTransactions && scrollY == 0));
        setUpToolbar(R.string.nav_dashboard, false);
        budgetAlert = findViewById(R.id.alert_budget);
        budgetUsedView = findViewById(R.id.tv_budget_used);
        balanceCaption = findViewById(R.id.tv_balance_caption);
        plansList = findViewById(R.id.list_plans);
        plansHeading = findViewById(R.id.tv_plans_heading);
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

        summary.getMonth().observe(this, m ->
                balanceCaption.setText(getString(R.string.dashboard_balance_caption, m.label())));
        summary.getBudgets().observe(this, this::showBudgetAlert);
        PlanningViewModel planning = new ViewModelProvider(this).get(PlanningViewModel.class);
        planning.getGoals().observe(this, list -> {
            goals = list;
            showPlans();
        });
        planning.getRecurring().observe(this, list -> {
            recurring = list;
            showPlans();
        });
        findViewById(R.id.btn_see_all).setOnClickListener(
                v -> startActivity(new Intent(this, TransactionListActivity.class)));
        findViewById(R.id.btn_open_goals).setOnClickListener(
                v -> startActivity(new Intent(this, GoalsActivity.class)));
        findViewById(R.id.btn_open_recurring).setOnClickListener(
                v -> startActivity(new Intent(this, RecurringActivity.class)));
        findViewById(R.id.btn_open_categories).setOnClickListener(
                v -> startActivity(new Intent(this, CategoryActivity.class)));
        budgetAlert.setOnClickListener(
                v -> startActivity(new Intent(this, BudgetActivity.class)));
        summary.getTotals().observe(this, this::showTotals);
        summary.getOverall().observe(this, this::showOverall);
        summary.getRecent().observe(this, adapter::submitList);
        TextView comparisonView = findViewById(R.id.tv_comparison);
        summary.getComparison().observe(this, comparison ->
                ComparisonText.show(comparisonView, comparison, summary.getMonth().getValue()));

        new ViewModelProvider(this).get(ProfileViewModel.class)
                .getUser().observe(this, this::showGreeting);
        addFab.setOnClickListener(
                v -> startActivity(new Intent(this, TransactionFormActivity.class)));
        findViewById(R.id.btn_empty_add).setOnClickListener(
                v -> startActivity(new Intent(this, TransactionFormActivity.class)));
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_dashboard, menu);
        bindProfileAction(menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_search) {
            TransactionListActivity.openSearch(this);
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
        hasTransactions = totals.hasTransactions;
        incomeView.setText(MoneyFormatter.format(totals.income));
        expenseView.setText(MoneyFormatter.format(totals.expense));
        balanceView.setText(MoneyFormatter.format(totals.balance()));
        incomeView.setTextColor(ContextCompat.getColor(this, R.color.income));
        expenseView.setTextColor(ContextCompat.getColor(this, R.color.on_surface));
        balanceView.setTextColor(ContextCompat.getColor(this,
                totals.balance() >= 0 ? R.color.on_surface : R.color.negative));

        int withData = totals.hasTransactions ? View.VISIBLE : View.GONE;
        recentHeading.setVisibility(withData);
        findViewById(R.id.row_recent_heading).setVisibility(withData);
        recentList.setVisibility(withData);
        emptyState.setVisibility(totals.hasTransactions ? View.GONE : View.VISIBLE);
        setAddFabVisible(hasTransactions && dashboardScroll.getScrollY() == 0);
    }

    private void setAddFabVisible(boolean visible) {
        if (visible && addFab.getVisibility() != View.VISIBLE) {
            addFab.show();
        } else if (!visible && addFab.getVisibility() == View.VISIBLE) {
            addFab.hide();
        }
    }

    /** The category under the most pressure this month, as a tappable alert (icon + text). */
    private void showBudgetAlert(List<BudgetWithSpent> budgets) {
        BudgetWithSpent worst = null;
        BudgetMath.Level worstLevel = BudgetMath.Level.OK;
        for (BudgetWithSpent budget : budgets) {
            BudgetMath.Level level = BudgetMath.level(budget.spent, budget.limitAmount);
            if (level == BudgetMath.Level.OVER
                    || (level == BudgetMath.Level.WARNING && worstLevel != BudgetMath.Level.OVER)) {
                if (worst == null || level.ordinal() > worstLevel.ordinal()
                        || BudgetMath.percentUsed(budget.spent, budget.limitAmount)
                        > BudgetMath.percentUsed(worst.spent, worst.limitAmount)) {
                    worst = budget;
                    worstLevel = level;
                }
            }
        }
        if (worst == null) {
            budgetAlert.setVisibility(View.GONE);
            return;
        }
        boolean over = worstLevel == BudgetMath.Level.OVER;
        budgetAlert.setBackgroundResource(over ? R.drawable.bg_alert_error : R.drawable.bg_alert_warning);
        int text = ContextCompat.getColor(this,
                over ? R.color.on_error_container : R.color.on_warning_container);
        ((TextView) findViewById(R.id.tv_alert_title)).setTextColor(text);
        ((TextView) findViewById(R.id.tv_alert_body)).setTextColor(text);
        ((android.widget.ImageView) findViewById(R.id.iv_alert_icon)).setImageTintList(
                ColorStateList.valueOf(text));
        ((TextView) findViewById(R.id.tv_alert_title)).setText(over
                ? getString(R.string.alert_over_budget, worst.categoryName,
                        MoneyFormatter.format(worst.spent - worst.limitAmount))
                : getString(R.string.alert_near_limit, worst.categoryName,
                        BudgetMath.percentUsed(worst.spent, worst.limitAmount)));
        ((TextView) findViewById(R.id.tv_alert_body)).setText(getString(R.string.alert_spent_of,
                MoneyFormatter.format(worst.spent), MoneyFormatter.format(worst.limitAmount)));
        budgetAlert.setVisibility(View.VISIBLE);
    }

    /** Up to two goals and the next two repeating entries, in one grouped card. */
    private void showPlans() {
        plansList.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        int shown = 0;
        for (Goal goal : goals) {
            if (shown >= 2) {
                break;
            }
            View row = inflater.inflate(R.layout.item_home_goal, plansList, false);
            ((TextView) row.findViewById(R.id.tv_goal_name)).setText(goal.name);
            int percent = GoalMath.percent(goal.savedAmount, goal.targetAmount);
            ((TextView) row.findViewById(R.id.tv_goal_amounts)).setText(getString(
                    R.string.dashboard_goal_amounts,
                    MoneyFormatter.formatCompact(goal.savedAmount),
                    MoneyFormatter.formatCompact(goal.targetAmount), percent));
            ProgressBar bar = row.findViewById(R.id.pb_goal);
            bar.setProgress(percent);
            bar.setProgressTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.primary)));
            row.setOnClickListener(v -> startActivity(new Intent(this, GoalsActivity.class)));
            plansList.addView(row);
            shown++;
        }
        List<RecurringWithCategory> upcoming = new ArrayList<>();
        for (RecurringWithCategory item : recurring) {
            if (item.rule.active) {
                upcoming.add(item);
            }
        }
        Collections.sort(upcoming, Comparator.comparingLong(item -> item.rule.nextDate));
        for (int i = 0; i < Math.min(2, upcoming.size()); i++) {
            RecurringWithCategory item = upcoming.get(i);
            boolean income = EntryType.INCOME.equals(item.rule.type);
            View row = inflater.inflate(R.layout.item_home_upcoming, plansList, false);
            ((TextView) row.findViewById(R.id.tv_upcoming_title)).setText(item.categoryName);
            ((TextView) row.findViewById(R.id.tv_upcoming_detail)).setText(getString(
                    R.string.dashboard_next_due, Dates.format(item.rule.nextDate)));
            TextView amount = row.findViewById(R.id.tv_upcoming_amount);
            amount.setText((income ? "+" : "-") + MoneyFormatter.format(item.rule.amount));
            amount.setTextColor(ContextCompat.getColor(this,
                    income ? R.color.income : R.color.on_surface));
            row.setOnClickListener(v -> startActivity(new Intent(this, RecurringActivity.class)));
            plansList.addView(row);
        }
        boolean any = plansList.getChildCount() > 0;
        plansList.setVisibility(any ? View.VISIBLE : View.GONE);
        plansHeading.setVisibility(any ? View.VISIBLE : View.GONE);
    }

    private void showOverall(BudgetMath.Overall overall) {
        budgetCard.setVisibility(overall.hasBudget() ? View.VISIBLE : View.GONE);
        budgetUsedView.setVisibility(overall.hasBudget() ? View.VISIBLE : View.GONE);
        if (!overall.hasBudget()) {
            return;
        }
        budgetUsedView.setText(getString(R.string.dashboard_budget_used,
                BudgetMath.percentUsed(overall.spent, overall.limit)));
        budgetSummary.setText(getString(R.string.dashboard_budget_summary,
                MoneyFormatter.format(overall.spent), MoneyFormatter.format(overall.limit)));
        budgetProgress.setProgress(BudgetMath.progress(overall.spent, overall.limit));
        budgetProgress.setProgressTintList(ColorStateList.valueOf(
                Colors.barForLevel(this, BudgetMath.level(overall.spent, overall.limit))));
    }
}
