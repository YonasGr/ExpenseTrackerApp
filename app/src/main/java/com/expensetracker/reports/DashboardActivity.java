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
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.expensetracker.R;
import com.expensetracker.budget.BudgetActivity;
import com.expensetracker.budget.BudgetMath;
import com.expensetracker.budget.BudgetTiles;
import com.expensetracker.budget.Pace;
import com.expensetracker.data.model.BudgetWithSpent;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.RecurringWithCategory;
import com.expensetracker.data.model.TransactionWithCategory;
import com.expensetracker.planning.PlanningViewModel;
import com.expensetracker.planning.RecurringActivity;
import com.expensetracker.planning.Upcoming;
import com.expensetracker.transaction.TransactionFormActivity;
import com.expensetracker.transaction.TransactionListActivity;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.Dates;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.MonthPeriod;
import com.expensetracker.ui.MonthSelectorView;
import com.expensetracker.ui.PaceBarView;
import com.expensetracker.ui.Rows;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.Calendar;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** S4: what is left to spend, what needs a look, what is coming and what just happened. */
public class DashboardActivity extends BaseActivity {

    private static final int ROWS = 3;

    private SummaryViewModel summary;
    private List<BudgetWithSpent> budgets = new ArrayList<>();
    private List<RecurringWithCategory> recurring = new ArrayList<>();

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
        setUpToolbar(R.string.nav_dashboard, false);
        setUpBottomNav(R.id.nav_dashboard);
        askForMessagesOnce();

        summary = new ViewModelProvider(this).get(SummaryViewModel.class);
        MonthSelectorView selector = findViewById(R.id.month_selector);
        selector.setMonth(summary.getMonth().getValue());
        selector.setOnMonthChangeListener(summary::setMonth);

        summary.getBudgets().observe(this, list -> {
            budgets = list;
            showLimits();
        });
        summary.getTotals().observe(this, totals -> {
            set(R.id.tv_expense, MoneyFormatter.format(totals.expense));
            set(R.id.tv_income, MoneyFormatter.format(totals.income));
            showLimits();
        });
        TextView comparison = findViewById(R.id.tv_comparison);
        summary.getComparison().observe(this, value ->
                ComparisonText.show(comparison, value, summary.getMonth().getValue()));
        new ViewModelProvider(this).get(PlanningViewModel.class).getRecurring()
                .observe(this, list -> {
                    recurring = list;
                    showUpcoming();
                    showLimits();
                });

        findViewById(R.id.btn_set_limits).setOnClickListener(v -> open(BudgetActivity.class));
        findViewById(R.id.btn_plans).setOnClickListener(v -> open(RecurringActivity.class));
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

    /** The headline figure: money left inside limits, or spending when there are none. */
    private void showLimits() {
        MonthPeriod month = summary.getMonth().getValue();
        boolean running = month.equals(MonthPeriod.current());
        int today = running ? Calendar.getInstance().get(Calendar.DAY_OF_MONTH) : 0;
        int days = month.daysInMonth();
        BudgetMath.Overall overall = BudgetMath.overall(budgets);
        PaceBarView bar = findViewById(R.id.bar_overall);
        LinearLayout attention = findViewById(R.id.list_attention);
        attention.removeAllViews();

        boolean has = overall.hasBudget();
        bar.setVisibility(has ? View.VISIBLE : View.GONE);
        findViewById(R.id.tv_pace).setVisibility(has && running ? View.VISIBLE : View.GONE);
        findViewById(R.id.tv_chip_daily).setVisibility(View.GONE);
        styleHero(has && overall.limit < overall.spent);
        findViewById(R.id.btn_set_limits).setVisibility(has ? View.GONE : View.VISIBLE);
        if (!has) {
            double spent = 0;
            for (BudgetWithSpent budget : budgets) {
                spent += budget.spent;
            }
            set(R.id.tv_hero_label, getString(R.string.ledger_spent_in, month.monthName()));
            set(R.id.tv_hero, MoneyFormatter.format(spent));
            set(R.id.tv_hero_detail, getString(R.string.ledger_no_limits));
            return;
        }

        double left = overall.limit - overall.spent;
        set(R.id.tv_hero_label, getString(left >= 0
                ? R.string.ledger_left : R.string.ledger_over, month.label()));
        set(R.id.tv_hero, MoneyFormatter.format(Math.abs(left)));

        Set<Long> limited = new HashSet<>();
        for (BudgetWithSpent budget : budgets) {
            if (budget.limitAmount > 0) {
                limited.add(budget.categoryId);
            }
        }
        String detail = getString(R.string.ledger_of_limits,
                MoneyFormatter.format(overall.spent), MoneyFormatter.format(overall.limit));
        if (running && left > 0) {
            double reserved = Upcoming.expenses(recurring, limited, month.endMillis());
            double daily = Pace.perDay(overall.limit, overall.spent, reserved, today, days);
            set(R.id.tv_chip_daily, getString(R.string.ledger_chip_daily,
                    MoneyFormatter.format(daily), days - today + 1));
            findViewById(R.id.tv_chip_daily).setVisibility(View.VISIBLE);
            if (reserved > 0) {
                detail = getString(R.string.ledger_reserved, detail,
                        MoneyFormatter.format(reserved));
            }
        }
        set(R.id.tv_hero_detail, detail);
        bar.set(overall.spent / overall.limit, running ? (double) today / days : -1, left < 0);
        if (running) {
            double gap = overall.spent - Pace.evenPace(overall.limit, today, days);
            set(R.id.tv_pace, getString(gap > 0
                    ? R.string.ledger_chip_over : R.string.ledger_chip_under,
                    MoneyFormatter.format(Math.abs(gap))));
        }
        showAttention(attention, today, days);
    }

    /** Only categories that are over, or running ahead of the calendar. */
    private void showAttention(LinearLayout list, int today, int days) {
        List<BudgetWithSpent> flagged = new ArrayList<>();
        for (BudgetWithSpent budget : budgets) {
            if (budget.limitAmount <= 0) {
                continue;
            }
            Pace.Status status = Pace.status(budget.spent, budget.limitAmount, today, days);
            if (status == Pace.Status.OVER || status == Pace.Status.AHEAD) {
                flagged.add(budget);
            }
        }
        flagged.sort(Comparator.comparingDouble(
                (BudgetWithSpent b) -> b.spent / b.limitAmount).reversed());
        if (flagged.isEmpty()) {
            return;
        }
        Rows.section(list, getString(R.string.ledger_attention));
        for (BudgetWithSpent budget : flagged.subList(0, Math.min(ROWS + 1, flagged.size()))) {
            BudgetTiles.add(list, budget, today, days, () -> open(BudgetActivity.class));
        }
    }

    /** A filled card; it turns to the error container when the limits are passed. */
    private void styleHero(boolean over) {
        findViewById(R.id.card_hero).setBackgroundResource(
                over ? R.drawable.lg_hero_over : R.drawable.lg_hero);
        int color = ContextCompat.getColor(this,
                over ? R.color.on_error_container : R.color.on_hero);
        for (int id : new int[] {R.id.tv_hero_label, R.id.tv_hero, R.id.tv_hero_detail,
                R.id.tv_chip_daily, R.id.tv_pace}) {
            ((TextView) findViewById(id)).setTextColor(color);
        }
        ((PaceBarView) findViewById(R.id.bar_overall)).onHero(over);
    }

    private void showUpcoming() {
        LinearLayout list = findViewById(R.id.list_upcoming);
        list.removeAllViews();
        List<RecurringWithCategory> active = new ArrayList<>();
        for (RecurringWithCategory item : recurring) {
            if (item.rule.active) {
                active.add(item);
            }
        }
        findViewById(R.id.tv_coming).setVisibility(active.isEmpty() ? View.GONE : View.VISIBLE);
        active.sort(Comparator.comparingLong(item -> item.rule.nextDate));
        for (RecurringWithCategory item : active.subList(0, Math.min(6, active.size()))) {
            boolean income = EntryType.INCOME.equals(item.rule.type);
            View card = getLayoutInflater().inflate(R.layout.item_upcoming, list, false);
            Date date = new Date(item.rule.nextDate);
            text(card, R.id.tv_day, new SimpleDateFormat("d", Locale.US).format(date));
            text(card, R.id.tv_month, new SimpleDateFormat("MMM", Locale.US).format(date));
            text(card, R.id.tv_title, item.categoryName);
            text(card, R.id.tv_value,
                    (income ? "+" : "-") + MoneyFormatter.format(item.rule.amount));
            card.setContentDescription(item.categoryName + ", "
                    + getString(R.string.dashboard_next_due, Dates.format(item.rule.nextDate))
                    + ", " + MoneyFormatter.format(item.rule.amount));
            card.setOnClickListener(v -> open(RecurringActivity.class));
            list.addView(card);
        }
    }

    private static void text(View root, int id, CharSequence value) {
        ((TextView) root.findViewById(id)).setText(value);
    }

    private void open(Class<?> screen) {
        startActivity(new Intent(this, screen));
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
                if (count > 0 && !isDestroyed()) {
                    com.expensetracker.ui.Notice.top(com.google.android.material.snackbar.Snackbar.make(findViewById(android.R.id.content),
                            getString(R.string.review_banner, count), 8000)
                            .setAction(R.string.review_action, v -> startActivity(new android.content.Intent(
                                    this, com.expensetracker.sms.ReviewActivity.class))));
                }
            });
        });
    }
}
