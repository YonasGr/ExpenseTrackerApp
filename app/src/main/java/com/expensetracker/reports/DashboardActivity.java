package com.expensetracker.reports;

import com.expensetracker.sms.SmsSyncPrefs;
import com.expensetracker.sms.SmsImporter;
import com.expensetracker.ExpensetrackerApp;
import com.google.android.material.snackbar.Snackbar;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.activity.result.ActivityResultLauncher;
import android.Manifest;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;

import com.expensetracker.R;
import com.expensetracker.budget.BudgetActivity;
import com.expensetracker.budget.BudgetMath;
import com.expensetracker.data.model.BudgetWithSpent;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.TransactionWithCategory;
import com.expensetracker.planning.PlansActivity;
import com.expensetracker.transaction.TransactionFormActivity;
import com.expensetracker.transaction.TransactionListActivity;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.Dates;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.PaymentSourceMark;
import com.expensetracker.ui.MonthSelectorView;
import com.expensetracker.ui.Rows;

import java.util.ArrayList;
import java.util.List;

/** Home: a period summary of recorded activity with direct paths to its records. */
public class DashboardActivity extends BaseActivity {

    private SummaryViewModel summary;
    private PeriodTotals totals;
    private List<BudgetWithSpent> budgets = new ArrayList<>();

    private final ActivityResultLauncher<String[]> smsPermission = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            result -> onSmsAnswer(!result.containsValue(false) && !result.isEmpty()));

    /** Right after registration: ask for message access, then import straight away. */
    private void askForMessagesOnce() {
        if (!SmsSyncPrefs.shouldAskOnHome(this)) {
            return;
        }
        SmsSyncPrefs.setAskOnHome(this, false);
        smsPermission.launch(new String[] {
                Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS});
    }

    private void onSmsAnswer(boolean granted) {
        View root = findViewById(android.R.id.content);
        if (!granted) {
            com.expensetracker.ui.Notice.top(Snackbar.make(root, R.string.sms_sync_denied, Snackbar.LENGTH_LONG));
            return;
        }
        SmsSyncPrefs.setEnabled(this, true);
        ExpensetrackerApp app = ExpensetrackerApp.from(this);
        long userId = app.getSessionManager().getUserId();
        app.getIoExecutor().execute(() -> {
            SmsImporter.Report report =
                    SmsImporter.importPast(getApplicationContext(), app.getRepository(), userId);
            runOnUiThread(() -> {
                if (!isDestroyed()) {
                    com.expensetracker.ui.Notice.top(Snackbar.make(root, SmsImporter.summary(this, report),
                            Snackbar.LENGTH_LONG));
                }
            });
        });
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_dashboard);
        setTitle(R.string.nav_dashboard);
        setUpBottomNav(R.id.nav_dashboard);
        setUpHeader(findViewById(R.id.card_hero), true);
        askForMessagesOnce();

        summary = new ViewModelProvider(this).get(SummaryViewModel.class);
        MonthSelectorView selector = findViewById(R.id.month_selector);
        selector.setMonth(summary.getMonth().getValue());
        selector.setOnMonthChangeListener(summary::setMonth);
        summary.getMonth().observe(this, selector::setMonth);

        summary.getBudgets().observe(this, list -> {
            budgets = list;
            showHero();
        });
        summary.getTotals().observe(this, value -> {
            totals = value;
            showHero();
        });
        summary.getTrend().observe(this, this::showDays);
        TextView comparison = findViewById(R.id.tv_comparison);
        summary.getComparison().observe(this, value ->
                ComparisonText.show(comparison, value, summary.getMonth().getValue()));
        summary.getRecent().observe(this, this::showRecent);

        findViewById(R.id.btn_plans).setOnClickListener(v -> open(PlansActivity.class));
        findViewById(R.id.btn_goals).setOnClickListener(
                v -> open(com.expensetracker.planning.GoalsActivity.class));
        findViewById(R.id.btn_all_activity).setOnClickListener(
                v -> open(TransactionListActivity.class));
        findViewById(R.id.row_budget_glance).setOnClickListener(
                v -> open(BudgetActivity.class));

        findViewById(R.id.btn_empty_home_add).setOnClickListener(
                v -> openForm(EntryType.EXPENSE));
        findViewById(R.id.btn_review).setOnClickListener(
                v -> open(com.expensetracker.sms.ReviewActivity.class));
    }

    /** The amount spent, and what is left of the budget when one is set. */
    private void showHero() {
        if (totals == null) {
            return;
        }
        TextView hero = findViewById(R.id.tv_hero);
        hero.setText(MoneyFormatter.plain(totals.expense));
        hero.setTextSize(MoneyFormatter.heroSize(hero.getText().toString()));
        set(R.id.tv_net, getString(R.string.ex_in_net, MoneyFormatter.plain(totals.income),
                MoneyFormatter.plain(totals.balance())));
        showBudgetGlance();
        updateEmptyState(totals.expense == 0 && totals.income == 0);
    }

    private void showBudgetGlance() {
        BudgetMath.Overall overall = BudgetMath.overall(budgets);
        TextView summaryText = findViewById(R.id.tv_budget_summary);
        if (!overall.hasBudget()) {
            summaryText.setText(R.string.ledger_budget_no_limits);
            return;
        }
        double remaining = overall.limit - overall.spent;
        String status = getString(remaining >= 0 ? R.string.ex_left : R.string.ex_over,
                "ETB " + MoneyFormatter.plain(Math.abs(remaining)));
        summaryText.setText(getString(R.string.ledger_budget_summary,
                MoneyFormatter.plain(overall.spent), MoneyFormatter.plain(overall.limit), status));
    }

    private void showDays(List<DayTotal> trend) {
        com.expensetracker.ui.MonthPeriod month = summary.getMonth().getValue();
        boolean current = month.equals(com.expensetracker.ui.MonthPeriod.current());
        int today = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_MONTH);
        int count = current ? Math.min(today, trend.size()) : trend.size();
        double[] values = new double[count];
        double total = 0;
        for (int i = 0; i < count; i++) {
            values[i] = trend.get(i).expense;
            total += values[i];
        }
        com.expensetracker.ui.DailyBarsView chart = findViewById(R.id.chart_days);
        chart.set(values, current ? count - 1 : -1);
        int chartVisibility = total > 0 ? View.VISIBLE : View.GONE;
        chart.setVisibility(chartVisibility);
        findViewById(R.id.tv_axis_start).setVisibility(chartVisibility);
        findViewById(R.id.tv_axis_end).setVisibility(chartVisibility);
        chart.setContentDescription(getString(R.string.ex_days_chart, month.label(),
                MoneyFormatter.plain(total)));
        set(R.id.tv_axis_start, getString(R.string.ex_first_day, month.monthName()));
        set(R.id.tv_axis_end, current ? getString(R.string.ledger_today) : String.valueOf(count));
    }

    private void showRecent(List<TransactionWithCategory> items) {
        LinearLayout list = findViewById(R.id.list_recent);
        list.removeAllViews();
        int count = Math.min(3, items.size());
        findViewById(R.id.tv_recent_heading).setVisibility(
                count > 0 ? View.VISIBLE : View.GONE);
        findViewById(R.id.btn_all_activity).setVisibility(count > 0 ? View.VISIBLE : View.GONE);
        long previousDay = Long.MIN_VALUE;
        for (int i = 0; i < count; i++) {
            TransactionWithCategory item = items.get(i);
            long day = Dates.startOfDay(item.transaction.date);
            if (day != previousDay) {
                Rows.section(list, dayLabel(day));
                previousDay = day;
            }
            boolean income = EntryType.INCOME.equals(item.transaction.type);
            String note = PaymentSourceMark.entryNote(item.transaction);
            String title = note == null ? item.categoryName : note;
            String source = PaymentSourceMark.sourceName(item.transaction.smsRef);
            String detail = source == null ? (note == null ? null : item.categoryName)
                    : note == null ? source : item.categoryName + " · " + source;
            String amount = (income ? "+" : "−") + MoneyFormatter.plain(item.transaction.amount);
            View row = Rows.add(list, title, detail, amount,
                    () -> startActivity(new Intent(this, TransactionFormActivity.class)
                            .putExtra(TransactionFormActivity.EXTRA_ID, item.transaction.id)));
            Rows.icon(row, item.categoryIcon, income);
            if (income) {
                Rows.color(row, R.id.tv_value, R.color.income);
            }
        }
        Rows.seal(list);
    }

    private String dayLabel(long day) {
        if (day == Dates.today()) {
            return getString(R.string.ledger_today);
        }
        java.util.Calendar calendar = java.util.Calendar.getInstance();
        calendar.setTimeInMillis(Dates.today());
        calendar.add(java.util.Calendar.DAY_OF_MONTH, -1);
        if (day == Dates.startOfDay(calendar.getTimeInMillis())) {
            return getString(R.string.ledger_yesterday);
        }
        return Dates.format(day);
    }

    private void open(Class<?> screen) {
        startActivity(new Intent(this, screen));
    }

    private void openForm(String type) {
        com.expensetracker.ui.Motion.tapHaptic(findViewById(
                R.id.btn_empty_home_add));
        startActivity(new Intent(this, TransactionFormActivity.class)
                .putExtra(TransactionFormActivity.EXTRA_TYPE, type));
    }

    private void updateEmptyState(boolean noTotals) {
        View emptyCard = findViewById(R.id.card_empty_home);
        if (emptyCard == null) {
            return;
        }
        emptyCard.setVisibility(noTotals ? View.VISIBLE : View.GONE);
    }

    private void set(int id, CharSequence text) {
        ((TextView) findViewById(id)).setText(text);
    }

    @Override
    protected void onResume() {
        super.onResume();
        offerReview();
    }

    /** Points at imported entries that still need a category. */
    private void offerReview() {
        com.expensetracker.ExpensetrackerApp app = com.expensetracker.ExpensetrackerApp.from(this);
        if (!app.getSessionManager().isSignedIn()) {
            return;
        }
        long userId = app.getSessionManager().getUserId();
        app.getIoExecutor().execute(() -> {
            // Once per account, so a category the person later deletes stays deleted.
            android.content.SharedPreferences seen = getSharedPreferences("categories", MODE_PRIVATE);
            if (!seen.getBoolean("v3_" + userId, false)) {
                app.getRepository().addNewDefaultCategories(userId);
                seen.edit().putBoolean("v3_" + userId, true).apply();
            }
            com.expensetracker.payee.PayeeRules.apply(app, app.getRepository(), userId);
            int count = com.expensetracker.sms.ReviewActivity.pending(app, userId).size();
            runOnUiThread(() -> {
                if (isDestroyed()) {
                    return;
                }
                TextView strip = findViewById(R.id.btn_review);
                strip.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
                strip.setText(getResources().getQuantityString(R.plurals.ex_review, count, count));
            });
        });
    }
}
