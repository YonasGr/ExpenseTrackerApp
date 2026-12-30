package com.expensetracker.reports;

import android.content.ActivityNotFoundException;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.expensetracker.R;
import com.expensetracker.data.entity.Category;
import com.expensetracker.budget.BudgetMath;
import com.expensetracker.data.model.BudgetWithSpent;
import com.expensetracker.ui.CategoryColors;
import com.expensetracker.ui.QuietDays;
import com.expensetracker.data.model.CategoryTotal;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.transaction.TransactionListActivity;
import com.expensetracker.ui.Rows;
import android.widget.LinearLayout;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.Event;
import com.expensetracker.ui.Feedback;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.MonthPeriod;
import com.expensetracker.ui.MonthSelectorView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

/** S10: totals, charts, top category and budget usage for a month, and CSV export (FR-5.x). */
public class ReportsActivity extends BaseActivity {

    private static final String STATE_EXPORT_MONTH = "export_month";

    private TextView incomeView;
    private TextView expenseView;
    private TextView balanceView;
    private View emptyState;
    private View contentGroup;

    private SummaryViewModel viewModel;
    private BudgetMath.Overall budgetLimit = BudgetMath.overall(new ArrayList<>());
    private final Map<Long, String> icons = new HashMap<>();
    private List<CategoryTotal> categories = new ArrayList<>();
    private List<CategoryTotal> previousCategories = new ArrayList<>();
    private List<DayTotal> trend = new ArrayList<>();
    private List<DayTotal> previousTrend = new ArrayList<>();
    /** What the file being chosen will hold; null for every transaction. */
    @Nullable
    private MonthPeriod exportMonth;
    private Uri lastExportFile;
    private final ActivityResultLauncher<String> exportFile = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("text/csv"), this::onExportFileChosen);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_reports);
        if (savedInstanceState != null && savedInstanceState.containsKey(STATE_EXPORT_MONTH)) {
            exportMonth = MonthPeriod.containing(savedInstanceState.getLong(STATE_EXPORT_MONTH));
        }
        setTitle(R.string.reports_title);
        setUpBottomNav(R.id.nav_reports);
        setUpHeader(findViewById(R.id.header), false);
        findViewById(R.id.btn_share).setOnClickListener(v -> startActivity(
                new android.content.Intent(this, ShareActivity.class)));
        findViewById(R.id.tv_quiet_box).setOnClickListener(v -> confirmQuietDays());
        findViewById(R.id.btn_export).setOnClickListener(v -> chooseExport());
        viewModel = new ViewModelProvider(this).get(SummaryViewModel.class);

        MonthSelectorView selector = findViewById(R.id.month_selector);
        selector.setMonth(viewModel.getMonth().getValue());
        selector.setOnMonthChangeListener(viewModel::setMonth);
        viewModel.getMonth().observe(this, selector::setMonth);

        incomeView = findViewById(R.id.tv_income);
        expenseView = findViewById(R.id.tv_expense);
        balanceView = findViewById(R.id.tv_balance);
        emptyState = findViewById(R.id.empty_state);
        contentGroup = findViewById(R.id.group_content);

        viewModel.getTotals().observe(this, this::showTotals);
        viewModel.getCategoryTotals().observe(this, list -> {
            categories = list;
            showCategories();
        });
        viewModel.getPreviousCategoryTotals().observe(this, list -> {
            previousCategories = list;
            showCategories();
        });
        viewModel.getTrend().observe(this, list -> {
            trend = list;
            showTrend();
        });
        viewModel.getPreviousTrend().observe(this, list -> {
            previousTrend = list;
            showTrend();
        });
        viewModel.getBudgets().observe(this, list -> {
            budgetLimit = BudgetMath.overall(list);
            for (BudgetWithSpent budget : list) {
                icons.put(budget.categoryId, budget.iconKey);
            }
            showCategories();
        });
        viewModel.getExported().observe(this, this::onExported);
        findViewById(R.id.btn_empty_add).setOnClickListener(v ->
                startActivity(new android.content.Intent(this,
                        com.expensetracker.transaction.TransactionFormActivity.class)));
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (exportMonth != null) {
            outState.putLong(STATE_EXPORT_MONTH, exportMonth.startMillis());
        }
    }

    private void chooseExport() {
        MonthPeriod shown = viewModel.getMonth().getValue();
        CharSequence[] choices = {shown.label(), getString(R.string.export_everything)};
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.export_title)
                .setItems(choices, (dialog, which) -> chooseExportFile(which == 0 ? shown : null))
                .show();
    }

    private void chooseExportFile(@Nullable MonthPeriod month) {
        exportMonth = month;
        try {
            exportFile.launch(getString(R.string.export_file_name,
                    month == null ? "all" : month.yearMonth()));
        } catch (ActivityNotFoundException noFilePicker) {
            Feedback.error(this, R.string.error_no_file_picker, null);
        }
    }

    private void onExportFileChosen(@Nullable Uri file) {
        if (file != null) {
            lastExportFile = file;
            viewModel.export(file, exportMonth);
        }
    }

    private void onExported(Event<Integer> event) {
        Integer count = event == null ? null : event.getContentIfNotHandled();
        if (count == null) {
            return;
        }
        if (count == SummaryViewModel.EXPORT_FAILED) {
            Feedback.error(this, R.string.export_failed, () -> {
                if (lastExportFile != null) {
                    viewModel.export(lastExportFile, exportMonth);
                }
            });
        } else {
            com.expensetracker.ui.Notice.post(this, getResources().getQuantityString(R.plurals.exported, count, count));
        }
    }

    // ---- Showing state ----

    private void showTotals(PeriodTotals totals) {
        incomeView.setText(MoneyFormatter.plain(totals.income));
        expenseView.setText(MoneyFormatter.plain(totals.expense));
        balanceView.setText(MoneyFormatter.plain(totals.balance()));
        incomeView.setTextColor(ContextCompat.getColor(this, R.color.income));
        balanceView.setTextColor(ContextCompat.getColor(this,
                totals.balance() >= 0 ? R.color.on_surface : R.color.negative));
        contentGroup.setVisibility(totals.hasTransactions ? View.VISIBLE : View.GONE);
        emptyState.setVisibility(totals.hasTransactions ? View.GONE : View.VISIBLE);
    }

    /** The finding in words first, then the two lines that show it. */
    private void showTrend() {
        MonthPeriod month = viewModel.getMonth().getValue();
        MonthPeriod current = MonthPeriod.current();
        boolean now = month.equals(current);
        int compared = SummaryViewModel.comparedDay(month);
        int elapsed = now ? Math.min(compared, trend.size())
                : month.startMillis() < current.startMillis() ? trend.size() : 0;
        double[] days = new double[elapsed];
        double total = 0;
        for (int i = 0; i < elapsed; i++) {
            days[i] = trend.get(i).expense;
            total += days[i];
        }
        text(R.id.tv_average_label, getString(R.string.ex_average));
        text(R.id.tv_average, MoneyFormatter.plain(elapsed == 0 ? 0 : Math.round(total / elapsed)));
        ((com.expensetracker.ui.DailyBarsView) findViewById(R.id.chart_average)).set(days, -1);

        showQuietDays();

        double before = 0;
        for (int i = 0; i < previousTrend.size() && i < compared; i++) {
            before += previousTrend.get(i).expense;
        }
        String previous = month.previous().monthName();
        String against = compared < 31 ? compared + " " + previous : previous;
        text(R.id.tv_change_label, getString(R.string.ex_vs, against));
        long percent = before > 0 ? Math.round((total - before) * 100 / before) : 0;
        text(R.id.tv_change, before > 0
                ? (percent > 0 ? "+" : percent < 0 ? "−" : "") + Math.abs(percent) + "%" : "–");
        double largest = Math.max(1, Math.max(total, before));
        ((com.expensetracker.ui.SegmentBarView) findViewById(R.id.bar_before))
                .set(1, before / largest, 0, -1, ContextCompat.getColor(this, R.color.outline));
        ((com.expensetracker.ui.SegmentBarView) findViewById(R.id.bar_now))
                .set(1, total / largest, 0, -1, ContextCompat.getColor(this, R.color.primary));
        text(R.id.tv_headline, before > 0
                ? getString(total >= before
                        ? R.string.ledger_delta_more : R.string.ledger_delta_less,
                        MoneyFormatter.plain(Math.abs(total - before)),
                        compared < 31 ? getString(R.string.ledger_same_days, previous) : previous)
                : getString(R.string.ledger_headline_plain, MoneyFormatter.plain(total),
                        month.label()));
    }

    private long userId() {
        return com.expensetracker.ExpensetrackerApp.from(this).getSessionManager().getUserId();
    }

    /** Past days of the shown month, and whether each was confirmed as spending nothing. */
    private List<Long> monthDays() {
        List<Long> days = new ArrayList<>();
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(viewModel.getMonth().getValue().startMillis());
        for (int i = 0; i < viewModel.getMonth().getValue().daysInMonth(); i++) {
            days.add(c.getTimeInMillis());
            c.add(java.util.Calendar.DAY_OF_MONTH, 1);
        }
        return days;
    }

    private void showQuietDays() {
        List<Long> days = monthDays();
        java.util.Set<String> confirmed = QuietDays.load(this, userId());
        boolean[] lit = new boolean[days.size()];
        int count = 0;
        for (int i = 0; i < lit.length; i++) {
            lit[i] = i < trend.size() && trend.get(i).expense == 0
                    && confirmed.contains(QuietDays.key(days.get(i)));
            count += lit[i] ? 1 : 0;
        }
        text(R.id.tv_quiet_label, getString(R.string.ex_quiet_days));
        text(R.id.tv_quiet, String.valueOf(count));
        ((com.expensetracker.ui.GridDotsView) findViewById(R.id.dots_quiet)).set(lit, 7);
        findViewById(R.id.tv_quiet_box).setContentDescription(
                getString(R.string.ex_quiet_days) + " " + count);
    }

    private void confirmQuietDays() {
        List<Long> days = monthDays();
        java.util.Set<String> confirmed = QuietDays.load(this, userId());
        List<Long> open = new ArrayList<>();
        for (int i = 0; i < days.size() && i < trend.size(); i++) {
            if (days.get(i) <= com.expensetracker.ui.Dates.today() && trend.get(i).expense == 0
                    && !confirmed.contains(QuietDays.key(days.get(i)))) {
                open.add(days.get(i));
            }
        }
        if (open.isEmpty()) {
            com.expensetracker.ui.Notice.post(this, R.string.ex_quiet_none);
            return;
        }
        CharSequence[] names = new CharSequence[open.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = com.expensetracker.ui.Dates.format(open.get(i));
        }
        boolean[] picked = new boolean[names.length];
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.ex_quiet_pick)
                .setMultiChoiceItems(names, picked, (d, which, on) -> picked[which] = on)
                .setPositiveButton(R.string.ex_confirm, (d, w) -> {
                    List<Long> yes = new ArrayList<>();
                    for (int i = 0; i < picked.length; i++) {
                        if (picked[i]) {
                            yes.add(open.get(i));
                        }
                    }
                    QuietDays.confirm(this, userId(), yes);
                    showQuietDays();
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void showCategories() {
        LinearLayout list = findViewById(R.id.list_categories);
        list.removeAllViews();
        double total = 0;
        for (CategoryTotal category : categories) {
            total += category.total;
        }
        showWaffle(total);
        showShift(total);
        findViewById(R.id.tv_category_empty).setVisibility(total > 0 ? View.GONE : View.VISIBLE);
        Map<Long, Double> before = new HashMap<>();
        for (CategoryTotal category : previousCategories) {
            before.put(category.categoryId, category.total);
        }
        for (CategoryTotal category : categories) {
            if (category.total <= 0) {
                continue;
            }
            int share = (int) Math.round(category.total * 100 / total);
            double change = category.total - before.getOrDefault(category.categoryId, 0.0);
            String sub = !before.containsKey(category.categoryId) || Math.round(change * 100) == 0
                    ? getString(R.string.ledger_share, share)
                    : getString(change > 0
                            ? R.string.ledger_share_more : R.string.ledger_share_less,
                            share, MoneyFormatter.plain(Math.abs(change)));
            View row = Rows.add(list, category.name, sub,
                    MoneyFormatter.plain(category.total),
                    () -> openCategory(category));
            Rows.icon(row, icons.get(category.categoryId), false);
            row.setBackgroundResource(R.drawable.bg_row);
        }
    }

    /** A hundred squares of the budget (or of the spending, without one). */
    private void showWaffle(double total) {
        boolean budget = budgetLimit.hasBudget();
        double whole = budget ? Math.max(budgetLimit.limit, 1) : Math.max(total, 1);
        int[] squares = new int[100];
        int used = 0;
        double running = 0;
        LinearLayout legend = findViewById(R.id.list_legend);
        legend.removeAllViews();
        StringBuilder spoken = new StringBuilder();
        for (CategoryTotal category : categories) {
            if (category.total <= 0) {
                continue;
            }
            int color = ContextCompat.getColor(this, CategoryColors.of(category.name));
            // Cumulative rounding keeps the number of filled squares true to the total.
            running += category.total;
            int end = (int) Math.min(100, Math.round(running * 100 / whole));
            while (used < end) {
                squares[used++] = color;
            }
            TextView entry = new TextView(this);
            android.text.SpannableString name =
                    new android.text.SpannableString("■  " + category.name);
            name.setSpan(new android.text.style.ForegroundColorSpan(color), 0, 1, 0);
            entry.setText(name);
            entry.setTextAppearance(R.style.TextAppearance_ExpenseTracker_Button);
            entry.setGravity(android.view.Gravity.CENTER_VERTICAL);
            entry.setMinHeight(Math.round(40 * getResources().getDisplayMetrics().density));
            entry.setOnClickListener(v -> openCategory(category));
            legend.addView(entry);
            spoken.append(category.name).append(' ')
                    .append(Math.round(category.total * 100 / whole)).append("%, ");
        }
        com.expensetracker.ui.WaffleView waffle = findViewById(R.id.waffle);
        waffle.set(squares);
        text(R.id.tv_waffle_title, getString(budget
                ? R.string.ex_waffle_budget : R.string.ex_waffle_spending));
        String each = MoneyFormatter.plain(Math.round(whole / 100));
        text(R.id.tv_waffle_scale, !budget ? getString(R.string.ex_waffle_share, each)
                : total > budgetLimit.limit
                ? getString(R.string.ex_waffle_over, each,
                        MoneyFormatter.plain(total - budgetLimit.limit))
                : getString(R.string.ex_waffle_scale, each, 100 - used));
        waffle.setContentDescription(spoken.toString());
        // Large text needs the legend under the squares rather than beside them.
        boolean stack = getResources().getConfiguration().fontScale > 1.15f;
        LinearLayout row = findViewById(R.id.row_waffle);
        row.setOrientation(stack ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        if (stack) {
            waffle.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
            legend.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        }
    }

    private void showShift(double total) {
        double earlier = 0;
        for (CategoryTotal category : previousCategories) {
            earlier += category.total;
        }
        findViewById(R.id.group_shift).setVisibility(
                total > 0 && earlier > 0 ? View.VISIBLE : View.GONE);
        if (total <= 0 || earlier <= 0) {
            return;
        }
        Map<String, double[]> shares = new java.util.LinkedHashMap<>();
        for (CategoryTotal category : categories) {
            shares.computeIfAbsent(category.name, k -> new double[2])[1] += category.total / total;
        }
        for (CategoryTotal category : previousCategories) {
            shares.computeIfAbsent(category.name, k -> new double[2])[0] +=
                    category.total / earlier;
        }
        double[] before = new double[shares.size()];
        double[] now = new double[shares.size()];
        int[] colors = new int[shares.size()];
        StringBuilder spoken = new StringBuilder();
        int i = 0;
        for (Map.Entry<String, double[]> share : shares.entrySet()) {
            before[i] = share.getValue()[0];
            now[i] = share.getValue()[1];
            colors[i] = ContextCompat.getColor(this, CategoryColors.of(share.getKey()));
            spoken.append(share.getKey()).append(' ').append(Math.round(before[i] * 100))
                    .append("% → ").append(Math.round(now[i] * 100)).append("%, ");
            i++;
        }
        com.expensetracker.ui.ShiftView chart = findViewById(R.id.chart_shift);
        chart.set(before, now, colors);
        chart.setContentDescription(spoken.toString());
        MonthPeriod month = viewModel.getMonth().getValue();
        text(R.id.tv_shift_before, month.previous().monthName());
        text(R.id.tv_legend, month.monthName());
    }

    private void text(int id, CharSequence value) {
        ((TextView) findViewById(id)).setText(value);
    }

    private void openCategory(CategoryTotal total) {
        Category category = new Category();
        category.id = total.categoryId;
        category.name = total.name;
        category.type = EntryType.EXPENSE;
        TransactionListActivity.openCategory(this, category);
    }
}
