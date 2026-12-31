package com.expensetracker.budget;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.expensetracker.R;
import com.expensetracker.data.model.BudgetWithSpent;
import com.expensetracker.reports.SummaryViewModel;
import com.expensetracker.ui.AmountMessages;
import com.expensetracker.ui.AmountParser;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.Event;
import com.expensetracker.ui.InputDialog;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.MonthPeriod;
import com.expensetracker.ui.MonthSelectorView;
import com.expensetracker.ui.Notice;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.TransactionWithCategory;
import com.expensetracker.reports.DayTotal;
import com.expensetracker.ui.CategoryColors;
import com.expensetracker.ui.CategoryIcons;
import com.expensetracker.ui.PaceChartView;
import com.expensetracker.ui.SegmentBarView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

/** What is left this month, where it is heading, and each category against an even pace. */
public class BudgetActivity extends BaseActivity {

    private static final int INITIAL_LIMITED_ROWS = 5;
    private static final int INITIAL_UNLIMITED_ROWS = 4;

    private SummaryViewModel viewModel;
    private List<BudgetWithSpent> budgets = new ArrayList<>();
    private List<DayTotal> trend = new ArrayList<>();
    private List<TransactionWithCategory> entries = new ArrayList<>();
    private boolean showAllLimited;
    private boolean showAllUnlimited;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_budget);
        setTitle(R.string.nav_budget);
        setUpBottomNav(R.id.nav_budget);
        setUpHeader(findViewById(R.id.header), true);
        viewModel = new ViewModelProvider(this).get(SummaryViewModel.class);
        MonthSelectorView selector = findViewById(R.id.month_selector);
        selector.setMonth(viewModel.getMonth().getValue());
        selector.setOnMonthChangeListener(viewModel::setMonth);
        viewModel.getMonth().observe(this, selector::setMonth);
        viewModel.getBudgets().observe(this, list -> {
            budgets = list;
            show();
        });
        viewModel.getTrend().observe(this, list -> {
            trend = list;
            show();
        });
        viewModel.getMonthEntries().observe(this, list -> {
            entries = list;
            show();
        });
        viewModel.getLimitsCopied().observe(this, event -> {
            Integer count = event.getContentIfNotHandled();
            if (count == null) {
                return;
            }
            if (count == 0) {
                Notice.post(this, R.string.ledger_copy_limits_none);
            } else {
                Notice.post(this, getResources().getQuantityString(
                        R.plurals.budget_copied, count, count));
            }
        });
        findViewById(R.id.btn_manage_categories).setOnClickListener(
                v -> startActivity(new Intent(this, CategoryActivity.class)));
        findViewById(R.id.btn_add_category).setOnClickListener(
                v -> startActivity(new Intent(this, CategoryActivity.class)
                        .putExtra(CategoryActivity.EXTRA_ADD, true)));
        findViewById(R.id.btn_set_limit).setOnClickListener(v -> chooseInitialLimit());
        findViewById(R.id.btn_copy_limits).setOnClickListener(v -> viewModel.copyPreviousLimits());
        findViewById(R.id.btn_show_more_limited).setOnClickListener(v -> {
            showAllLimited = !showAllLimited;
            show();
        });
        findViewById(R.id.btn_show_more_unlimited).setOnClickListener(v -> {
            showAllUnlimited = !showAllUnlimited;
            show();
        });
    }

    private void show() {
        MonthPeriod month = viewModel.getMonth().getValue();
        MonthPeriod current = MonthPeriod.current();
        int days = month.daysInMonth();
        int today = month.equals(current) ? Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
                : month.startMillis() < current.startMillis() ? days : 0;
        BudgetMath.Overall overall = BudgetMath.overall(budgets);
        showHeader(month, overall, today, days);
        showRows(month.equals(current) ? today : 0, today, days, overall.hasBudget());
    }

    private void showHeader(MonthPeriod month, BudgetMath.Overall overall, int today, int days) {
        TextView status = findViewById(R.id.tv_summary_status);
        PaceChartView chart = findViewById(R.id.chart_pace);
        double[] running = new double[Math.min(today, trend.size())];
        double total = 0;
        // Only categories with a limit count against the budget.
        double oneOff = 0;
        for (TransactionWithCategory item : entries) {
            if (isLimited(item) && Forecast.isOneOff(item.categoryName,
                    item.transaction.amount, overall.limit)) {
                oneOff += item.transaction.amount;
            }
        }
        for (int i = 0; i < running.length; i++) {
            for (TransactionWithCategory item : entries) {
                if (isLimited(item) && dayOfMonth(item.transaction.date) == i + 1) {
                    total += item.transaction.amount;
                }
            }
            running[i] = total;
        }
        double forecast = 0;
        findViewById(R.id.row_axis).setVisibility(overall.hasBudget() ? View.VISIBLE : View.GONE);
        chart.setVisibility(overall.hasBudget() ? View.VISIBLE : View.GONE);
        if (!overall.hasBudget()) {
            set(R.id.tv_overall_summary, getString(R.string.budget_overall_none_short));
            set(R.id.tv_summary_caption, month.label());
            status.setText(R.string.budget_overall_none);
            return;
        }
        double left = overall.limit - overall.spent;
        set(R.id.tv_overall_summary, MoneyFormatter.plain(Math.abs(left)));
        TextView hero = findViewById(R.id.tv_overall_summary);
        hero.setTextSize(MoneyFormatter.heroSize(hero.getText().toString()));
        set(R.id.tv_summary_caption, getString(left >= 0
                ? R.string.budget_limit_scope_left : R.string.budget_limit_scope_over,
                MoneyFormatter.plain(overall.limit)));
        if (today >= days) {
            status.setText(left >= 0 ? R.string.ex_month_under : R.string.ex_month_over);
        } else if (today < Forecast.FIRST_DAY) {
            status.setText(R.string.ex_forecast_early);
        } else {
            forecast = Forecast.monthEnd(overall.spent, oneOff, today, days);
            double gap = overall.limit - forecast;
            status.setText(getString(gap >= 0 ? R.string.ex_forecast_under
                    : R.string.ex_forecast_over, MoneyFormatter.plain(Math.round(Math.abs(gap)))));
        }
        chart.set(running, overall.limit, days, forecast);
        chart.setContentDescription(getString(R.string.ex_pace_chart,
                MoneyFormatter.plain(overall.spent), MoneyFormatter.plain(overall.limit),
                status.getText()));
        set(R.id.tv_axis_start, getString(R.string.ex_first_day, month.monthName()));
        set(R.id.tv_axis_end, days + " " + month.monthName());
    }

    private boolean isLimited(TransactionWithCategory item) {
        if (!EntryType.EXPENSE.equals(item.transaction.type)) {
            return false;
        }
        for (BudgetWithSpent budget : budgets) {
            if (budget.categoryId == item.transaction.categoryId) {
                return budget.limitAmount > 0;
            }
        }
        return false;
    }

    private static int dayOfMonth(long time) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(time);
        return c.get(Calendar.DAY_OF_MONTH);
    }

    private void showRows(int today, int paceDay, int days, boolean hasBudget) {
        List<BudgetWithSpent> limited = new ArrayList<>();
        List<BudgetWithSpent> unlimited = new ArrayList<>();
        for (BudgetWithSpent budget : budgets) {
            if (budget.limitAmount > 0) {
                limited.add(budget);
            } else if (budget.spent > 0) {
                unlimited.add(budget);
            }
        }
        Collections.sort(limited, (a, b) -> {
            int attention = Integer.compare(attention(a, paceDay, days),
                    attention(b, paceDay, days));
            if (attention != 0) {
                return attention;
            }
            int usage = Double.compare(fullness(b), fullness(a));
            return usage != 0 ? usage : a.categoryName.compareToIgnoreCase(b.categoryName);
        });
        Collections.sort(unlimited, (a, b) -> {
            int spent = Double.compare(b.spent, a.spent);
            return spent != 0 ? spent : a.categoryName.compareToIgnoreCase(b.categoryName);
        });

        TextView limitedHeading = findViewById(R.id.tv_limited_heading);
        LinearLayout limitedList = findViewById(R.id.list_budget);
        TextView moreLimited = findViewById(R.id.btn_show_more_limited);
        limitedHeading.setVisibility(limited.isEmpty() ? View.GONE : View.VISIBLE);
        limitedList.removeAllViews();
        addBudgetRows(limitedList, limited, INITIAL_LIMITED_ROWS, showAllLimited, true,
                today, days);
        updateShowMore(moreLimited, limited.size(), INITIAL_LIMITED_ROWS, showAllLimited);

        TextView unlimitedHeading = findViewById(R.id.tv_unlimited_heading);
        LinearLayout unlimitedList = findViewById(R.id.list_unlimited);
        TextView moreUnlimited = findViewById(R.id.btn_show_more_unlimited);
        boolean hasUnlimited = !unlimited.isEmpty();
        unlimitedHeading.setVisibility(hasUnlimited ? View.VISIBLE : View.GONE);
        unlimitedList.removeAllViews();
        addBudgetRows(unlimitedList, unlimited, INITIAL_UNLIMITED_ROWS, showAllUnlimited, false,
                0, days);
        updateShowMore(moreUnlimited, unlimited.size(), INITIAL_UNLIMITED_ROWS,
                showAllUnlimited);

        findViewById(R.id.tv_unlimited_empty).setVisibility(
                !hasBudget && !hasUnlimited ? View.VISIBLE : View.GONE);
        findViewById(R.id.btn_set_limit).setVisibility(hasBudget ? View.GONE : View.VISIBLE);
        findViewById(R.id.tv_tick_hint).setVisibility(
                today > 0 && hasBudget ? View.VISIBLE : View.GONE);
    }

    private void addBudgetRows(LinearLayout list, List<BudgetWithSpent> budgets, int initialRows,
            boolean expanded, boolean limited, int today, int days) {
        int visibleCount = expanded ? budgets.size() : Math.min(initialRows, budgets.size());
        for (int i = 0; i < visibleCount; i++) {
            BudgetWithSpent budget = budgets.get(i);
            View row = getLayoutInflater().inflate(R.layout.item_budget_row, list, false);
            CategoryIcons.show((ImageView) row.findViewById(R.id.iv_icon), budget.iconKey);
            ((TextView) row.findViewById(R.id.tv_title)).setText(budget.categoryName);
            TextView value = row.findViewById(R.id.tv_value);
            SegmentBarView bar = row.findViewById(R.id.bar);
            if (limited) {
                boolean over = budget.spent > budget.limitAmount;
                value.setText(getString(over ? R.string.ex_over_of : R.string.ex_left_of,
                        MoneyFormatter.plain(budget.spent),
                        MoneyFormatter.plain(Math.abs(budget.limitAmount - budget.spent)),
                        MoneyFormatter.plain(budget.limitAmount)));
                bar.set(30, budget.spent / budget.limitAmount, 0,
                        today > 0 ? (double) today / days : -1,
                        getColor(over ? R.color.bar_over : CategoryColors.of(budget.categoryName)));
                if (over) {
                    value.setTextColor(getColor(R.color.negative));
                }
            } else {
                value.setText(getString(R.string.ex_spent_set_limit,
                        MoneyFormatter.plain(budget.spent)));
                bar.setVisibility(View.GONE);
            }
            row.setContentDescription(budget.categoryName + ", " + value.getText());
            row.setOnClickListener(v -> editLimit(budget));
            list.addView(row);
        }
    }

    private void updateShowMore(TextView button, int size, int initialRows, boolean expanded) {
        if (size <= initialRows) {
            button.setVisibility(View.GONE);
            return;
        }
        button.setVisibility(View.VISIBLE);
        if (expanded) {
            button.setText(R.string.budget_show_less);
        } else {
            button.setText(getString(R.string.budget_show_more, size - initialRows));
        }
    }

    private static int attention(BudgetWithSpent budget, int paceDay, int days) {
        if (budget.spent > budget.limitAmount) {
            return 0;
        }
        if (paceDay > 0 && budget.spent / budget.limitAmount > (double) paceDay / days) {
            return 1;
        }
        return budget.spent >= budget.limitAmount ? 2 : 3;
    }

    private static double fullness(BudgetWithSpent budget) {
        return budget.limitAmount > 0 ? budget.spent / budget.limitAmount : -1;
    }

    private void chooseInitialLimit() {
        List<BudgetWithSpent> categories = new ArrayList<>(budgets);
        Collections.sort(categories,
                (a, b) -> a.categoryName.compareToIgnoreCase(b.categoryName));
        CharSequence[] names = new CharSequence[categories.size()];
        for (int i = 0; i < categories.size(); i++) {
            names[i] = categories.get(i).categoryName;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.budget_choose_category)
                .setItems(names, (dialog, selected) -> editLimit(categories.get(selected)))
                .show();
    }

    private void set(int id, CharSequence text) {
        ((TextView) findViewById(id)).setText(text);
    }

    private void editLimit(BudgetWithSpent item) {
        String initial = item.limitAmount > 0 ? AmountParser.toInputText(item.limitAmount) : null;
        InputDialog.showAmount(this, R.string.budget_set_limit_title, R.string.budget_limit_hint,
                initial, this::validateLimit, input -> {
                    AmountParser.Result result = AmountParser.parse(input);
                    viewModel.setBudgetLimit(item.categoryId, result.isValid() ? result.value : 0);
                });
    }

    /** Blank or zero clears the limit; anything else must be a valid amount. */
    @Nullable
    private String validateLimit(String input) {
        String text = input.trim();
        if (text.isEmpty() || text.matches("0+(\\.0*)?")) {
            return null;
        }
        return AmountMessages.validate(this, text);
    }
}
