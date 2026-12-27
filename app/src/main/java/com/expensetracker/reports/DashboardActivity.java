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

import androidx.lifecycle.ViewModelProvider;

import com.expensetracker.R;
import com.expensetracker.budget.BudgetActivity;
import com.expensetracker.budget.BudgetMath;
import com.expensetracker.data.model.BudgetWithSpent;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.TransactionWithCategory;
import com.expensetracker.planning.RecurringActivity;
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
        setUpToolbar(R.string.nav_dashboard, false);
        setUpBottomNav(R.id.nav_dashboard);
        askForMessagesOnce();

        summary = new ViewModelProvider(this).get(SummaryViewModel.class);
        MonthSelectorView selector = findViewById(R.id.month_selector);
        selector.setMonth(summary.getMonth().getValue());
        selector.setOnMonthChangeListener(summary::setMonth);
        summary.getMonth().observe(this, selector::setMonth);

        summary.getBudgets().observe(this, list -> {
            budgets = list;
            showBudgetGlance();
        });
        summary.getTotals().observe(this, totals -> {
            com.expensetracker.ui.Motion.animateMoney(findViewById(R.id.tv_hero), totals.expense);
            com.expensetracker.ui.Motion.animateMoney(findViewById(R.id.tv_income), totals.income);
            com.expensetracker.ui.Motion.animateMoney(findViewById(R.id.tv_net), totals.balance());
            set(R.id.tv_hero_label, getString(R.string.dashboard_expenses_recorded));
            set(R.id.tv_hero_detail, getString(R.string.dashboard_recorded_scope,
                    summary.getMonth().getValue().label()));
            updateEmptyState(totals.expense == 0 && totals.income == 0);
            showBudgetGlance();
        });
        TextView comparison = findViewById(R.id.tv_comparison);
        summary.getComparison().observe(this, value ->
                ComparisonText.show(comparison, value, summary.getMonth().getValue()));
        summary.getRecent().observe(this, this::showRecent);

        findViewById(R.id.btn_set_limits).setOnClickListener(v -> open(BudgetActivity.class));
        findViewById(R.id.btn_plans).setOnClickListener(v -> open(RecurringActivity.class));
        findViewById(R.id.btn_goals).setOnClickListener(
                v -> open(com.expensetracker.planning.GoalsActivity.class));
        findViewById(R.id.btn_all_activity).setOnClickListener(
                v -> open(TransactionListActivity.class));

        View quickExpense = findViewById(R.id.btn_quick_expense);
        View quickIncome = findViewById(R.id.btn_quick_income);
        View emptyAdd = findViewById(R.id.btn_empty_home_add);
        com.expensetracker.ui.Motion.attachTactilePress(quickExpense);
        com.expensetracker.ui.Motion.attachTactilePress(quickIncome);
        com.expensetracker.ui.Motion.attachTactilePress(emptyAdd);
        quickExpense.setOnClickListener(v -> openForm(EntryType.EXPENSE));
        quickIncome.setOnClickListener(v -> openForm(EntryType.INCOME));
        emptyAdd.setOnClickListener(v -> openForm(EntryType.EXPENSE));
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

    /** Explain the scope of the combined category limits without calling them available money. */
    private void showBudgetGlance() {
        BudgetMath.Overall overall = BudgetMath.overall(budgets);
        TextView glance = findViewById(R.id.tv_budget_glance);
        if (overall.hasBudget()) {
            glance.setText(getString(R.string.dashboard_budget_scope,
                    MoneyFormatter.format(overall.spent), MoneyFormatter.format(overall.limit)));
        } else {
            glance.setText(R.string.dashboard_budget_none);
        }
    }

    /** Three newest records are enough for a quick dashboard check; the ledger holds the rest. */
    private void showRecent(List<TransactionWithCategory> items) {
        LinearLayout list = findViewById(R.id.list_recent);
        list.removeAllViews();
        int count = Math.min(3, items.size());
        findViewById(R.id.tv_recent_title).setVisibility(count > 0 ? View.VISIBLE : View.GONE);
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
            String amount = (income ? "+" : "−") + MoneyFormatter.format(item.transaction.amount);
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
                EntryType.INCOME.equals(type) ? R.id.btn_quick_income : R.id.btn_quick_expense));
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
