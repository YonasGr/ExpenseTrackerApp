package com.expensetracker.reports;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.R;
import com.expensetracker.budget.BudgetAdapter;
import com.expensetracker.data.model.BudgetWithSpent;
import com.expensetracker.data.model.CategoryTotal;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.MonthSelectorView;

import java.util.ArrayList;
import java.util.List;

/** S10: totals, both charts, the top spending category and budget usage for a month (FR-5.x). */
public class ReportsActivity extends BaseActivity {

    private TextView incomeView;
    private TextView expenseView;
    private TextView balanceView;
    private TextView highestView;
    private TextView emptyView;
    private TextView budgetHeading;
    private View contentGroup;
    private CategoryBarChartView categoryChart;
    private TrendChartView trendChart;
    private BudgetAdapter budgetAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_reports);
        setUpToolbar(R.string.reports_title, false);
        setUpBottomNav(R.id.nav_reports);
        SummaryViewModel viewModel = new ViewModelProvider(this).get(SummaryViewModel.class);

        MonthSelectorView selector = findViewById(R.id.month_selector);
        selector.setMonth(viewModel.getMonth().getValue());
        selector.setOnMonthChangeListener(viewModel::setMonth);

        incomeView = findViewById(R.id.tv_income);
        expenseView = findViewById(R.id.tv_expense);
        balanceView = findViewById(R.id.tv_balance);
        highestView = findViewById(R.id.tv_highest);
        emptyView = findViewById(R.id.tv_empty);
        budgetHeading = findViewById(R.id.tv_budget_heading);
        contentGroup = findViewById(R.id.group_content);
        categoryChart = findViewById(R.id.chart_category);
        trendChart = findViewById(R.id.chart_trend);

        budgetAdapter = new BudgetAdapter(null);
        ((RecyclerView) findViewById(R.id.rv_budget)).setAdapter(budgetAdapter);

        viewModel.getTotals().observe(this, this::showTotals);
        viewModel.getCategoryTotals().observe(this, this::showCategories);
        viewModel.getTrend().observe(this, trendChart::setData);
        viewModel.getBudgets().observe(this, this::showBudgets);
    }

    private void showTotals(PeriodTotals totals) {
        incomeView.setText(MoneyFormatter.format(totals.income));
        expenseView.setText(MoneyFormatter.format(totals.expense));
        balanceView.setText(MoneyFormatter.format(totals.balance()));
        balanceView.setTextColor(ContextCompat.getColor(this,
                totals.balance() >= 0 ? R.color.income : R.color.expense));
        contentGroup.setVisibility(totals.hasTransactions ? View.VISIBLE : View.GONE);
        emptyView.setVisibility(totals.hasTransactions ? View.GONE : View.VISIBLE);
    }

    private void showCategories(List<CategoryTotal> totals) {
        categoryChart.setData(totals);
        // The query orders by spending, so the first row is the highest.
        if (!totals.isEmpty() && totals.get(0).total > 0) {
            CategoryTotal top = totals.get(0);
            highestView.setText(getString(R.string.reports_highest, top.name,
                    MoneyFormatter.format(top.total)));
            highestView.setVisibility(View.VISIBLE);
        } else {
            highestView.setVisibility(View.GONE);
        }
    }

    /** Only categories with a limit are shown here; the Budget tab lists them all. */
    private void showBudgets(List<BudgetWithSpent> budgets) {
        List<BudgetWithSpent> withLimit = new ArrayList<>();
        for (BudgetWithSpent budget : budgets) {
            if (budget.limitAmount > 0) {
                withLimit.add(budget);
            }
        }
        budgetAdapter.submitList(withLimit);
        budgetHeading.setVisibility(withLimit.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
