package com.expensetracker.reports;

import android.content.ActivityNotFoundException;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.expensetracker.R;
import com.expensetracker.data.entity.Category;
import com.expensetracker.ui.QuietDays;
import com.expensetracker.data.model.CategoryTotal;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.transaction.TransactionListActivity;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.CategoryColors;
import com.expensetracker.ui.Event;
import com.expensetracker.ui.Feedback;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.MonthPeriod;
import com.expensetracker.ui.MonthSelectorView;
import com.expensetracker.ui.QuietDaysView;
import com.expensetracker.ui.ShiftView;
import com.expensetracker.ui.WaffleView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Monthly findings, ranked expense categories, a daily trend and CSV export (FR-5.x). */
public class ReportsActivity extends BaseActivity {

    private static final String STATE_EXPORT_MONTH = "export_month";

    private TextView incomeView;
    private TextView expenseView;
    private TextView balanceView;
    private View emptyState;
    private View contentGroup;

    private SummaryViewModel viewModel;
    private List<CategoryTotal> categories = new ArrayList<>();
    private List<CategoryTotal> previousCategories = new ArrayList<>();
    private List<DayTotal> trend = new ArrayList<>();
    private List<DayTotal> previousTrend = new ArrayList<>();
    private boolean trendLoaded;
    private boolean previousTrendLoaded;
    private boolean previousCategoriesLoaded;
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
        configureColumns(R.id.report_totals, R.id.fact_income, R.id.fact_expense, R.id.fact_net);
        configureColumns(R.id.trend_facts, R.id.tv_average_box, R.id.tv_quiet_box);
        configureColumns(R.id.category_mix, R.id.chart_waffle, R.id.list_categories);
        emptyState = findViewById(R.id.empty_state);
        contentGroup = findViewById(R.id.group_content);

        viewModel.getReportTotals().observe(this, this::showTotals);
        viewModel.getReportCategoryTotals().observe(this, list -> {
            categories = list;
            showCategories();
        });
        viewModel.getTrend().observe(this, list -> {
            trend = list;
            trendLoaded = true;
            showTrend();
        });
        viewModel.getPreviousTrend().observe(this, list -> {
            previousTrend = list;
            previousTrendLoaded = true;
            showTrend();
        });
        viewModel.getPreviousCategoryTotals().observe(this, list -> {
            previousCategories = list;
            previousCategoriesLoaded = true;
            showShift();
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

    private void configureColumns(int containerId, int... childIds) {
        boolean stacked = getResources().getConfiguration().fontScale > 1.15f;
        LinearLayout container = findViewById(containerId);
        container.setOrientation(stacked ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        for (int i = 0; i < childIds.length; i++) {
            View child = findViewById(childIds[i]);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    stacked ? android.view.ViewGroup.LayoutParams.MATCH_PARENT : 0,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT, stacked ? 0 : 1);
            if (stacked && i < childIds.length - 1) {
                params.bottomMargin = Math.round(8
                        * getResources().getDisplayMetrics().density);
            }
            child.setLayoutParams(params);
        }
    }

    /** Compact daily signals and a like-for-like comparison lead the report. */
    private void showTrend() {
        if (!trendLoaded) {
            return;
        }
        MonthPeriod month = viewModel.getMonth().getValue();
        MonthPeriod current = MonthPeriod.current();
        boolean currentMonth = month.equals(current);
        boolean futureMonth = month.startMillis() > current.startMillis();
        int compared = SummaryViewModel.comparedDay(month);
        int elapsed = currentMonth ? Math.min(compared, trend.size()) : trend.size();
        double[] days = new double[elapsed];
        double total = 0;
        for (int i = 0; i < elapsed; i++) {
            days[i] = trend.get(i).expense;
            total += days[i];
        }
        String period = periodLabel(month, elapsed, currentMonth);
        text(R.id.tv_trend_period, getString(R.string.reports_trend_period, period));
        text(R.id.tv_average_label, getString(currentMonth
                ? R.string.reports_average_so_far : R.string.reports_average));
        text(R.id.tv_average, MoneyFormatter.plain(elapsed == 0 ? 0 : Math.round(total / elapsed)));
        com.expensetracker.ui.DailyBarsView chart = findViewById(R.id.chart_average);
        chart.set(days, currentMonth && elapsed > 0 ? elapsed - 1 : -1);
        StringBuilder values = new StringBuilder();
        for (int i = 0; i < days.length; i++) {
            if (i > 0) {
                values.append(" · ");
            }
            values.append(getString(R.string.reports_day_value, i + 1,
                    MoneyFormatter.plain(days[i])));
        }
        String dailyValues = values.toString();
        text(R.id.tv_trend_values, getString(R.string.reports_trend_values, dailyValues));
        chart.setContentDescription(getString(R.string.reports_trend_accessibility,
                period, dailyValues));
        showQuietDays();

        if (!previousTrendLoaded) {
            setFinding(getString(R.string.reports_delta_unavailable),
                    getString(R.string.reports_finding_loading),
                    getString(R.string.reports_finding_loading));
            return;
        }
        double before = 0;
        for (int i = 0; i < previousTrend.size() && i < compared; i++) {
            before += previousTrend.get(i).expense;
        }
        int previousDay = Math.min(compared, month.previous().daysInMonth());
        String previousPeriod = periodLabel(month.previous(), previousDay, currentMonth);
        if (futureMonth) {
            setFinding(getString(R.string.reports_delta_unavailable),
                    getString(R.string.reports_basis_future),
                    getString(R.string.reports_finding_future, period,
                            MoneyFormatter.plain(total)));
        } else if (before <= 0) {
            if (total > 0) {
                setFinding(getString(R.string.reports_delta_higher,
                                MoneyFormatter.plain(total)),
                        getString(R.string.reports_basis_no_baseline,
                                month.previous().label()),
                        getString(R.string.reports_finding_no_baseline, period,
                                MoneyFormatter.plain(total), previousPeriod));
            } else {
                setFinding(getString(R.string.reports_delta_none), month.label(),
                        getString(R.string.reports_finding_no_expenses, period));
            }
        } else if (total > before) {
            setFinding(getString(R.string.reports_delta_higher,
                            MoneyFormatter.plain(total - before)),
                    getString(R.string.reports_basis, previousPeriod),
                    getString(R.string.reports_finding_higher, period,
                            MoneyFormatter.plain(total - before), previousPeriod));
        } else if (total < before) {
            setFinding(getString(R.string.reports_delta_lower,
                            MoneyFormatter.plain(before - total)),
                    getString(R.string.reports_basis, previousPeriod),
                    getString(R.string.reports_finding_lower, period,
                            MoneyFormatter.plain(before - total), previousPeriod));
        } else {
            setFinding(getString(R.string.reports_delta_same, MoneyFormatter.plain(total)),
                    getString(R.string.reports_basis_same, previousPeriod),
                    getString(R.string.reports_finding_same, period,
                            MoneyFormatter.plain(total), previousPeriod));
        }
    }

    private void setFinding(CharSequence display, CharSequence basis,
            @Nullable CharSequence description) {
        TextView finding = findViewById(R.id.tv_headline);
        finding.setText(display);
        finding.setContentDescription(description);
        text(R.id.tv_comparison_basis, basis);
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
        MonthPeriod month = viewModel.getMonth().getValue();
        boolean currentMonth = month.equals(MonthPeriod.current());
        int visibleDays = month.startMillis() > MonthPeriod.current().startMillis() ? 0
                : currentMonth ? Math.min(SummaryViewModel.comparedDay(month), days.size())
                : days.size();
        boolean[] quietDays = new boolean[visibleDays];
        int count = 0;
        for (int i = 0; i < visibleDays; i++) {
            if (i < trend.size() && trend.get(i).expense == 0
                    && confirmed.contains(QuietDays.key(days.get(i)))) {
                count++;
                quietDays[i] = true;
            }
        }
        text(R.id.tv_quiet_label, getString(R.string.reports_quiet_days));
        text(R.id.tv_quiet, String.valueOf(count));
        findViewById(R.id.tv_quiet_box).setContentDescription(
                getString(R.string.reports_quiet_days_description, count) + " "
                        + getString(R.string.reports_quiet_calendar, count, month.label()));
        ((QuietDaysView) findViewById(R.id.chart_quiet_days)).setDays(quietDays);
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
            if (category.total > 0) {
                total += category.total;
            }
        }
        findViewById(R.id.tv_category_empty).setVisibility(total > 0 ? View.GONE : View.VISIBLE);
        int[] squares = new int[100];
        List<Integer> colors = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        List<Double> remainders = new ArrayList<>();
        List<Integer> remainderOrder = new ArrayList<>();
        int allocated = 0;
        for (CategoryTotal category : categories) {
            if (category.total <= 0) {
                continue;
            }
            int share = (int) Math.round(category.total * 100 / total);
            int color = ContextCompat.getColor(this, CategoryColors.of(category.name));
            View row = getLayoutInflater().inflate(R.layout.item_report_category, list, false);
            GradientDrawable swatch = new GradientDrawable();
            swatch.setShape(GradientDrawable.OVAL);
            swatch.setColor(color);
            row.findViewById(R.id.view_legend_color).setBackground(swatch);
            ((TextView) row.findViewById(R.id.tv_legend_name)).setText(category.name);
            ((TextView) row.findViewById(R.id.tv_legend_amount)).setText(getString(
                    R.string.reports_category_legend, share,
                    MoneyFormatter.plain(category.total)));
            row.setContentDescription(getString(R.string.reports_category_accessibility,
                    category.name, share, MoneyFormatter.plain(category.total)));
            row.setOnClickListener(v -> openCategory(category));
            row.setClickable(true);
            row.setFocusable(true);
            TypedValue selectable = new TypedValue();
            if (getTheme().resolveAttribute(android.R.attr.selectableItemBackground, selectable,
                    true)) {
                row.setBackgroundResource(selectable.resourceId);
            }
            list.addView(row);

            double exact = category.total * 100 / total;
            int whole = (int) Math.floor(exact);
            allocated += whole;
            colors.add(color);
            counts.add(whole);
            remainders.add(exact - whole);
            remainderOrder.add(remainderOrder.size());
        }
        Collections.sort(remainderOrder, (left, right) ->
                Double.compare(remainders.get(right), remainders.get(left)));
        for (int i = 0; i < 100 - allocated && i < remainderOrder.size(); i++) {
            int index = remainderOrder.get(i);
            counts.set(index, counts.get(index) + 1);
        }
        int square = 0;
        for (int i = 0; i < colors.size(); i++) {
            for (int j = 0; j < counts.get(i) && square < squares.length; j++) {
                squares[square++] = colors.get(i);
            }
        }
        WaffleView waffle = findViewById(R.id.chart_waffle);
        waffle.set(squares);
        MonthPeriod month = viewModel.getMonth().getValue();
        if (total > 0) {
            waffle.setContentDescription(getString(R.string.reports_waffle_accessibility,
                    month.label(), MoneyFormatter.plain(total / 100),
                    categoryDescription(categories, total)));
            text(R.id.tv_waffle_scale, getString(R.string.reports_waffle_scale,
                    MoneyFormatter.plain(total / 100)));
        } else {
            waffle.setContentDescription(getString(R.string.reports_finding_no_expenses,
                    month.label()));
            text(R.id.tv_waffle_scale, getString(R.string.ex_no_expenses));
        }
        showShift();
    }

    private void showShift() {
        if (!previousCategoriesLoaded) {
            return;
        }
        MonthPeriod month = viewModel.getMonth().getValue();
        Map<Long, String> names = new LinkedHashMap<>();
        Map<Long, Double> earlier = new LinkedHashMap<>();
        Map<Long, Double> current = new LinkedHashMap<>();
        Map<Long, Double> combined = new LinkedHashMap<>();
        double earlierTotal = 0;
        double currentTotal = 0;
        for (CategoryTotal item : previousCategories) {
            if (item.total <= 0) {
                continue;
            }
            names.put(item.categoryId, item.name);
            earlier.put(item.categoryId, item.total);
            combined.put(item.categoryId, item.total);
            earlierTotal += item.total;
        }
        for (CategoryTotal item : categories) {
            if (item.total <= 0) {
                continue;
            }
            names.put(item.categoryId, item.name);
            current.put(item.categoryId, item.total);
            combined.put(item.categoryId, combined.getOrDefault(item.categoryId, 0.0)
                    + item.total);
            currentTotal += item.total;
        }
        List<Long> ids = new ArrayList<>(names.keySet());
        Collections.sort(ids, (left, right) ->
                Double.compare(combined.get(right), combined.get(left)));
        int compared = SummaryViewModel.comparedDay(month);
        boolean partial = month.equals(MonthPeriod.current());
        int earlierDay = Math.min(compared, month.previous().daysInMonth());
        String earlierPeriod = periodLabel(month.previous(), earlierDay, partial);
        String currentPeriod = periodLabel(month, compared, partial);
        double[] beforeShares = new double[ids.size()];
        double[] currentShares = new double[ids.size()];
        int[] categoryColors = new int[ids.size()];
        for (int i = 0; i < ids.size(); i++) {
            long id = ids.get(i);
            String name = names.get(id);
            beforeShares[i] = earlierTotal <= 0 ? 0 : earlier.getOrDefault(id, 0.0) / earlierTotal;
            currentShares[i] = currentTotal <= 0 ? 0 : current.getOrDefault(id, 0.0) / currentTotal;
            categoryColors[i] = ContextCompat.getColor(this, CategoryColors.of(name));
        }
        int[] beforePercentages = ShiftView.percentages(beforeShares);
        int[] currentPercentages = ShiftView.percentages(currentShares);
        StringBuilder values = new StringBuilder();
        for (int i = 0; i < ids.size(); i++) {
            String name = names.get(ids.get(i));
            if (i > 0) {
                values.append(' ');
            }
            values.append(getString(R.string.reports_shift_item, name, beforePercentages[i],
                    earlierPeriod, currentPercentages[i], currentPeriod));
        }
        ShiftView chart = findViewById(R.id.chart_shift);
        chart.set(beforeShares, currentShares, categoryColors);
        text(R.id.tv_shift_before_month, earlierPeriod);
        text(R.id.tv_shift_current_month, currentPeriod);
        chart.setContentDescription(getString(R.string.reports_shift_accessibility,
                earlierPeriod, currentPeriod, values.toString()));
    }

    private String categoryDescription(List<CategoryTotal> items, double total) {
        StringBuilder result = new StringBuilder();
        for (CategoryTotal category : items) {
            if (category.total <= 0) {
                continue;
            }
            if (result.length() > 0) {
                result.append(' ');
            }
            result.append(getString(R.string.reports_category_mix_item, category.name,
                    Math.round(category.total * 100 / total),
                    MoneyFormatter.plain(category.total)));
        }
        return result.toString();
    }

    private String periodLabel(MonthPeriod month, int day, boolean partial) {
        return partial
                ? getString(R.string.reports_month_through_day, month.label(), day)
                : month.label();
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
