package com.expensetracker.budget;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.expensetracker.R;
import com.expensetracker.data.model.BudgetWithSpent;
import com.expensetracker.reports.SummaryViewModel;
import com.expensetracker.ui.AmountMessages;
import com.expensetracker.ui.AmountParser;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.InputDialog;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.MonthPeriod;
import com.expensetracker.ui.MonthSelectorView;
import com.expensetracker.ui.Rows;


/** S7: monthly limits grouped by how much attention they need (FR-4.4 to FR-4.7). */
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.expensetracker.data.model.TransactionWithCategory;
import com.expensetracker.data.model.EntryType;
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

    private SummaryViewModel viewModel;
    private List<BudgetWithSpent> budgets = new ArrayList<>();
    private List<DayTotal> trend = new ArrayList<>();
    private List<TransactionWithCategory> entries = new ArrayList<>();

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
        findViewById(R.id.btn_manage_categories).setOnClickListener(
                v -> startActivity(new Intent(this, CategoryActivity.class)));
        findViewById(R.id.btn_add_category).setOnClickListener(
                v -> startActivity(new Intent(this, CategoryActivity.class)
                        .putExtra(CategoryActivity.EXTRA_ADD, true)));
    }

    private void show() {
        MonthPeriod month = viewModel.getMonth().getValue();
        MonthPeriod current = MonthPeriod.current();
        int days = month.daysInMonth();
        int today = month.equals(current) ? Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
                : month.startMillis() < current.startMillis() ? days : 0;
        BudgetMath.Overall overall = BudgetMath.overall(budgets);
        showHeader(month, overall, today, days);
        showRows(month.equals(current) ? today : 0, days);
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
                ? R.string.ex_etb_left : R.string.ex_etb_over,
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

    private void showRows(int today, int days) {
        LinearLayout list = findViewById(R.id.list_budget);
        list.removeAllViews();
        List<BudgetWithSpent> sorted = new ArrayList<>(budgets);
        // Limited categories first, the fullest at the top.
        Collections.sort(sorted, (a, b) -> Double.compare(fullness(b), fullness(a)));
        boolean headed = false;
        for (BudgetWithSpent budget : sorted) {
            boolean limited = budget.limitAmount > 0;
            if (!limited && !headed) {
                headed = true;
                com.expensetracker.ui.Rows.section(list, getString(R.string.ledger_group_none));
            }
            View row = getLayoutInflater().inflate(R.layout.item_budget_row, list, false);
            CategoryIcons.show((ImageView) row.findViewById(R.id.iv_icon), budget.iconKey);
            ((TextView) row.findViewById(R.id.tv_title)).setText(budget.categoryName);
            TextView value = row.findViewById(R.id.tv_value);
            SegmentBarView bar = row.findViewById(R.id.bar);
            boolean over = limited && budget.spent > budget.limitAmount;
            if (limited) {
                value.setText(getString(over ? R.string.ex_over_of : R.string.ex_left_of,
                        MoneyFormatter.plain(Math.abs(budget.limitAmount - budget.spent)),
                        MoneyFormatter.plain(budget.limitAmount)));
                bar.set(30, budget.spent / budget.limitAmount, 0,
                        today > 0 ? (double) today / days : -1,
                        getColor(over ? R.color.bar_over : CategoryColors.of(budget.categoryName)));
            } else {
                value.setText(getString(R.string.ex_spent_set_limit,
                        MoneyFormatter.plain(budget.spent)));
                bar.setVisibility(View.GONE);
            }
            if (over) {
                value.setTextColor(getColor(R.color.negative));
            }
            row.setContentDescription(budget.categoryName + ", " + value.getText());
            row.setOnClickListener(v -> editLimit(budget));
            list.addView(row);
        }
        findViewById(R.id.tv_tick_hint).setVisibility(
                today > 0 && BudgetMath.overall(budgets).hasBudget() ? View.VISIBLE : View.GONE);
    }

    private static double fullness(BudgetWithSpent budget) {
        return budget.limitAmount > 0 ? budget.spent / budget.limitAmount : -1;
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
