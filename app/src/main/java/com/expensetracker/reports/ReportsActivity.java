package com.expensetracker.reports;

import android.content.ActivityNotFoundException;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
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
import com.expensetracker.data.model.BudgetWithSpent;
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
        setUpToolbar(R.string.reports_title, false);
        setUpBottomNav(R.id.nav_reports);
        findViewById(R.id.btn_where).setOnClickListener(v -> {
            View list = findViewById(R.id.list_categories);
            boolean open = list.getVisibility() != View.VISIBLE;
            list.setVisibility(open ? View.VISIBLE : View.GONE);
            ((com.google.android.material.button.MaterialButton) v).setIconResource(
                    open ? R.drawable.ic_expand_less : R.drawable.ic_expand_more);
        });
        findViewById(R.id.btn_export).setOnClickListener(v -> chooseExport());
        viewModel = new ViewModelProvider(this).get(SummaryViewModel.class);

        MonthSelectorView selector = findViewById(R.id.month_selector);
        selector.setMonth(viewModel.getMonth().getValue());
        selector.setOnMonthChangeListener(viewModel::setMonth);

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

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_reports, menu);
        bindProfileAction(menu);
        return true;
    }

    // ---- Export ----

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
            Toast.makeText(this, getResources().getQuantityString(R.plurals.exported, count, count),
                    Toast.LENGTH_SHORT).show();
        }
    }

    // ---- Showing state ----

    private void showTotals(PeriodTotals totals) {
        incomeView.setText(MoneyFormatter.format(totals.income));
        expenseView.setText(MoneyFormatter.format(totals.expense));
        balanceView.setText(MoneyFormatter.format(totals.balance()));
        incomeView.setTextColor(ContextCompat.getColor(this, R.color.income));
        balanceView.setTextColor(ContextCompat.getColor(this,
                totals.balance() >= 0 ? R.color.on_surface : R.color.negative));
        ((InsightChartView) findViewById(R.id.chart_flow)).bars(
                new float[] {(float) totals.income, (float) totals.expense},
                new String[] {getString(R.string.insight_in), getString(R.string.insight_out)},
                ContextCompat.getColor(this, R.color.income),
                ContextCompat.getColor(this, R.color.negative));
        contentGroup.setVisibility(totals.hasTransactions ? View.VISIBLE : View.GONE);
        emptyState.setVisibility(totals.hasTransactions ? View.GONE : View.VISIBLE);
    }

    /** The finding in words first, then the two lines that show it. */
    private void showTrend() {
        MonthPeriod month = viewModel.getMonth().getValue();
        int compared = SummaryViewModel.comparedDay(month);
        double now = CumulativeChartView.sum(trend, compared);
        double before = CumulativeChartView.sum(previousTrend, compared);
        String previous = month.previous().monthName();
        String against = compared < 31
                ? getString(R.string.ledger_same_days, previous) : previous;
        TextView delta = findViewById(R.id.tv_headline);
        delta.setVisibility(before > 0 ? View.VISIBLE : View.GONE);
        String headline = getString(now >= before
                ? R.string.ledger_delta_more : R.string.ledger_delta_less,
                MoneyFormatter.format(Math.abs(now - before)), against);
        delta.setText(headline);
        String legend = getString(R.string.ledger_legend, month.monthName(), previous);
        ((TextView) findViewById(R.id.tv_legend)).setText(legend);
        CumulativeChartView chart = findViewById(R.id.chart_cumulative);
        chart.set(trend, previousTrend, Math.min(compared, trend.size()));
        chart.setContentDescription(headline);
        showDays(Math.min(compared, trend.size()));
    }

    /** Daily average, biggest day, days without spending and a bar for each week. */
    private void showDays(int days) {
        double peak = 0;
        int quiet = 0;
        float[] weeks = new float[(days + 6) / 7];
        String[] labels = new String[weeks.length];
        for (int d = 0; d < days; d++) {
            double spent = trend.get(d).expense;
            peak = Math.max(peak, spent);
            quiet += spent <= 0 ? 1 : 0;
            weeks[d / 7] += (float) spent;
            labels[d / 7] = (d / 7 * 7 + 1) + "–" + (d + 1);
        }
        double total = CumulativeChartView.sum(trend, days);
        ((TextView) findViewById(R.id.tv_avg))
                .setText(MoneyFormatter.format(days > 0 ? total / days : 0));
        ((TextView) findViewById(R.id.tv_peak)).setText(MoneyFormatter.format(peak));
        ((TextView) findViewById(R.id.tv_quiet)).setText(String.valueOf(quiet));
        ((InsightChartView) findViewById(R.id.chart_weeks)).bars(weeks, labels,
                ContextCompat.getColor(this, R.color.primary));
    }

    /** The four largest categories and the rest, as a ring with a matching key. */
    private void showShares(double total) {
        int[] colors = {0xFF4C8DFF, 0xFFFF8A4C, 0xFF2BB8A3, 0xFFB36BFF, 0xFF9AA0A6};
        float[] values = new float[5];
        android.text.SpannableStringBuilder key = new android.text.SpannableStringBuilder();
        double rest = total;
        int used = 0;
        for (CategoryTotal category : categories) {
            if (used == 4 || category.total <= 0) {
                break;
            }
            values[used] = (float) category.total;
            rest -= category.total;
            addKey(key, colors[used++], category.name, category.total / total);
        }
        if (rest > 0.005) {
            values[4] = (float) rest;
            addKey(key, colors[4], getString(R.string.insight_other), rest / total);
        }
        ((InsightChartView) findViewById(R.id.chart_donut)).donut(values, colors);
        ((TextView) findViewById(R.id.tv_top)).setText(key);
    }

    private static void addKey(android.text.SpannableStringBuilder key, int color,
            String name, double share) {
        int start = key.length();
        key.append("● ");
        key.setSpan(new android.text.style.ForegroundColorSpan(color), start, key.length(), 0);
        key.append(name).append("  ").append(String.valueOf(Math.round(share * 100)))
                .append("%\n");
    }

    /** Ranked by amount; bar length is relative to the largest, the change is in words. */
    private void showCategories() {
        LinearLayout list = findViewById(R.id.list_categories);
        list.removeAllViews();
        double total = 0;
        for (CategoryTotal category : categories) {
            total += category.total;
        }
        showShares(total > 0 ? total : 1);
        if (total <= 0) {
            return;
        }
        Map<Long, Double> before = new HashMap<>();
        for (CategoryTotal category : previousCategories) {
            before.put(category.categoryId, category.total);
        }
        double largest = categories.get(0).total;
        for (CategoryTotal category : categories) {
            if (category.total <= 0) {
                continue;
            }
            int share = (int) Math.round(category.total * 100 / total);
            double previous = before.getOrDefault(category.categoryId, 0.0);
            double change = category.total - previous;
            String sub = previous <= 0 || Math.round(change * 100) == 0
                    ? getString(R.string.ledger_share, share)
                    : getString(change > 0
                            ? R.string.ledger_share_more : R.string.ledger_share_less,
                            share, MoneyFormatter.format(Math.abs(change)));
            View row = Rows.add(list, category.name, sub,
                    MoneyFormatter.format(category.total),
                    () -> openCategory(category));
            Rows.bar(row, category.total / largest, -1, false);
            Rows.icon(row, icons.get(category.categoryId), false);
        }
        Rows.seal(list);
    }

    private void openCategory(CategoryTotal total) {
        Category category = new Category();
        category.id = total.categoryId;
        category.name = total.name;
        category.type = EntryType.EXPENSE;
        TransactionListActivity.openCategory(this, category);
    }
}
