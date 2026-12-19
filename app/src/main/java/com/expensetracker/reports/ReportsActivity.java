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
import com.expensetracker.budget.BudgetMath;
import com.expensetracker.data.model.BudgetWithSpent;
import com.expensetracker.data.model.CategoryTotal;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.Event;
import com.expensetracker.ui.Feedback;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.MonthPeriod;
import com.expensetracker.ui.MonthSelectorView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** S10: totals, charts, top category and budget usage for a month, and CSV export (FR-5.x). */
public class ReportsActivity extends BaseActivity {

    private static final String STATE_EXPORT_MONTH = "export_month";

    private TextView incomeView;
    private TextView expenseView;
    private TextView balanceView;
    private TextView highestView;
    private View emptyState;
    private View contentGroup;
    private CategoryBarChartView categoryChart;
    private TrendChartView trendChart;
    private List<BudgetWithSpent> budgetDetails = new ArrayList<>();

    private SummaryViewModel viewModel;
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
        findViewById(R.id.btn_export).setOnClickListener(v -> chooseExport());
        viewModel = new ViewModelProvider(this).get(SummaryViewModel.class);

        MonthSelectorView selector = findViewById(R.id.month_selector);
        selector.setMonth(viewModel.getMonth().getValue());
        selector.setOnMonthChangeListener(viewModel::setMonth);

        incomeView = findViewById(R.id.tv_income);
        expenseView = findViewById(R.id.tv_expense);
        balanceView = findViewById(R.id.tv_balance);
        highestView = findViewById(R.id.tv_highest);
        emptyState = findViewById(R.id.empty_state);
        contentGroup = findViewById(R.id.group_content);
        categoryChart = findViewById(R.id.chart_category);
        trendChart = findViewById(R.id.chart_trend);

        findViewById(R.id.btn_budget_details).setOnClickListener(v -> showBudgetDetails());

        viewModel.getTotals().observe(this, this::showTotals);
        viewModel.getCategoryTotals().observe(this, this::showCategories);
        viewModel.getTrend().observe(this, trendChart::setData);
        viewModel.getBudgets().observe(this, this::showBudgets);
        TextView comparisonView = findViewById(R.id.tv_comparison);
        viewModel.getComparison().observe(this, comparison ->
                ComparisonText.show(comparisonView, comparison, viewModel.getMonth().getValue()));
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
        expenseView.setTextColor(ContextCompat.getColor(this, R.color.on_surface));
        balanceView.setTextColor(ContextCompat.getColor(this,
                totals.balance() >= 0 ? R.color.on_surface : R.color.negative));
        contentGroup.setVisibility(totals.hasTransactions ? View.VISIBLE : View.GONE);
        emptyState.setVisibility(totals.hasTransactions ? View.GONE : View.VISIBLE);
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
        Collections.sort(withLimit, Comparator.comparingInt(
                (BudgetWithSpent budget) -> BudgetMath.percentUsed(
                        budget.spent, budget.limitAmount)).reversed());
        budgetDetails = withLimit;
        findViewById(R.id.btn_budget_details).setVisibility(
                withLimit.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void showBudgetDetails() {
        CharSequence[] rows = new CharSequence[budgetDetails.size()];
        for (int i = 0; i < budgetDetails.size(); i++) {
            BudgetWithSpent budget = budgetDetails.get(i);
            rows[i] = getString(R.string.report_budget_detail, budget.categoryName,
                    MoneyFormatter.format(budget.spent), MoneyFormatter.format(budget.limitAmount),
                    BudgetMath.percentUsed(budget.spent, budget.limitAmount));
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.reports_budget_usage)
                .setItems(rows, null)
                .setPositiveButton(R.string.action_ok, null)
                .show();
    }
}
