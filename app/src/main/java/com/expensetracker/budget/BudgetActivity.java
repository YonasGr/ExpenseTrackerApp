package com.expensetracker.budget;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.Menu;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.R;
import com.expensetracker.data.model.BudgetWithSpent;
import com.expensetracker.reports.SummaryViewModel;
import com.expensetracker.ui.AmountMessages;
import com.expensetracker.ui.AmountParser;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.Colors;
import com.expensetracker.ui.Event;
import com.expensetracker.ui.InputDialog;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.MonthSelectorView;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

/** S7: monthly limits per expense category, with usage and an overall budget (FR-4.4 to FR-4.7). */
public class BudgetActivity extends BaseActivity {

    private SummaryViewModel viewModel;
    private TextView overallSummary;
    private ProgressBar overallProgress;
    private TextView summaryCaption;
    private TextView summaryStatus;
    private ImageView summaryIllustration;
    private NestedScrollView budgetScroll;
    private ExtendedFloatingActionButton addCategoryFab;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_budget);
        budgetScroll = findViewById(R.id.scroll_content);
        addCategoryFab = findViewById(R.id.fab_add_category);
        budgetScroll.setOnScrollChangeListener((NestedScrollView view, int scrollX,
                int scrollY, int oldScrollX, int oldScrollY) ->
                setCategoryFabVisible(scrollY == 0));
        setUpToolbar(R.string.nav_budget, false);
        setUpBottomNav(R.id.nav_budget);
        viewModel = new ViewModelProvider(this).get(SummaryViewModel.class);

        MonthSelectorView selector = findViewById(R.id.month_selector);
        selector.setMonth(viewModel.getMonth().getValue());
        selector.setOnMonthChangeListener(viewModel::setMonth);

        overallSummary = findViewById(R.id.tv_overall_summary);
        overallProgress = findViewById(R.id.pb_overall);
        summaryCaption = findViewById(R.id.tv_summary_caption);
        summaryStatus = findViewById(R.id.tv_summary_status);
        summaryIllustration = findViewById(R.id.iv_budget_illustration);

        BudgetAdapter adapter = new BudgetAdapter(this::editLimit);
        ((RecyclerView) findViewById(R.id.rv_budget)).setAdapter(adapter);
        viewModel.getBudgets().observe(this, adapter::submitList);
        viewModel.getOverall().observe(this, this::showOverall);
        viewModel.getLimitsCopied().observe(this, this::onLimitsCopied);
        Button copyLimits = findViewById(R.id.btn_copy_limits);
        copyLimits.setOnClickListener(v -> viewModel.copyPreviousLimits());
        viewModel.getMonth().observe(this, month -> {
            summaryCaption.setText(getString(R.string.budget_summary_caption, month.label()));
            copyLimits.setText(getString(R.string.action_copy_limits,
                    month.previous().monthName()));
        });
        findViewById(R.id.btn_manage_categories).setOnClickListener(
                v -> startActivity(new Intent(this, CategoryActivity.class)));
        addCategoryFab.setOnClickListener(
                v -> startActivity(new Intent(this, CategoryActivity.class)
                        .putExtra(CategoryActivity.EXTRA_ADD, true)));
    }

    private void setCategoryFabVisible(boolean visible) {
        if (visible && addCategoryFab.getVisibility() != View.VISIBLE) {
            addCategoryFab.show();
        } else if (!visible && addCategoryFab.getVisibility() == View.VISIBLE) {
            addCategoryFab.hide();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_budget, menu);
        bindProfileAction(menu);
        return true;
    }

    private void onLimitsCopied(Event<Integer> event) {
        Integer count = event == null ? null : event.getContentIfNotHandled();
        if (count == null) {
            return;
        }
        String previous = viewModel.getMonth().getValue().previous().label();
        Toast.makeText(this, count == 0
                ? getString(R.string.budget_copy_none, previous)
                : getResources().getQuantityString(
                        R.plurals.budget_copied, count, count, previous),
                Toast.LENGTH_SHORT).show();
    }

    private void showOverall(BudgetMath.Overall overall) {
        if (!overall.hasBudget()) {
            overallSummary.setText(R.string.budget_overall_none_short);
            summaryStatus.setText(R.string.budget_overall_none);
            overallProgress.setVisibility(View.GONE);
            summaryIllustration.setImageResource(R.drawable.il_extrack_empty_budget);
            summaryIllustration.setVisibility(View.VISIBLE);
            return;
        }
        overallSummary.setText(MoneyFormatter.format(overall.limit));
        double remaining = overall.limit - overall.spent;
        summaryStatus.setText(remaining >= 0
                ? getString(R.string.budget_summary_left,
                        MoneyFormatter.format(overall.spent), MoneyFormatter.format(remaining))
                : getString(R.string.budget_summary_over,
                        MoneyFormatter.format(overall.spent), MoneyFormatter.format(-remaining)));
        overallProgress.setVisibility(View.VISIBLE);
        overallProgress.setProgress(BudgetMath.progress(overall.spent, overall.limit));
        overallProgress.setProgressTintList(ColorStateList.valueOf(
                Colors.barForLevel(this, BudgetMath.level(overall.spent, overall.limit))));
        boolean onTarget = overall.spent > 0 && overall.spent <= overall.limit;
        summaryIllustration.setVisibility(onTarget ? View.VISIBLE : View.GONE);
        if (onTarget) {
            summaryIllustration.setImageResource(R.drawable.il_extrack_budget_complete);
        }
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
