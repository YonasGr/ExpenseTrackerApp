package com.expensetracker.budget;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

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
import com.expensetracker.ui.RingView;
import com.expensetracker.ui.Rows;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** S7: monthly limits grouped by how much attention they need (FR-4.4 to FR-4.7). */
public class BudgetActivity extends BaseActivity {

    /** Group order on screen; position says the status, so colour is only needed for "over". */
    private static final Pace.Status[] ORDER = {
            Pace.Status.OVER, Pace.Status.AHEAD, Pace.Status.USED_UP, Pace.Status.WITHIN};
    private static final int[] HEADINGS = {R.string.ledger_group_over,
            R.string.ledger_group_ahead, R.string.ledger_group_used,
            R.string.ledger_group_within};

    private SummaryViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_budget);
        setUpToolbar(R.string.nav_budget, false);
        setUpBottomNav(R.id.nav_budget);
        viewModel = new ViewModelProvider(this).get(SummaryViewModel.class);

        MonthSelectorView selector = findViewById(R.id.month_selector);
        selector.setMonth(viewModel.getMonth().getValue());
        selector.setOnMonthChangeListener(viewModel::setMonth);

        viewModel.getBudgets().observe(this, this::show);
        viewModel.getLimitsCopied().observe(this, event -> {
            Integer count = event == null ? null : event.getContentIfNotHandled();
            if (count != null) {
                Toast.makeText(this, getResources().getQuantityString(
                        R.plurals.budget_copied, count, count), Toast.LENGTH_SHORT).show();
            }
        });
        findViewById(R.id.btn_copy_limits)
                .setOnClickListener(v -> viewModel.copyPreviousLimits());
        findViewById(R.id.btn_manage_categories).setOnClickListener(
                v -> startActivity(new Intent(this, CategoryActivity.class)));
        findViewById(R.id.btn_add_category).setOnClickListener(
                v -> startActivity(new Intent(this, CategoryActivity.class)
                        .putExtra(CategoryActivity.EXTRA_ADD, true)));
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_budget, menu);
        bindProfileAction(menu);
        return true;
    }

    private void show(List<BudgetWithSpent> budgets) {
        MonthPeriod month = viewModel.getMonth().getValue();
        int days = month.daysInMonth();
        int today = month.equals(MonthPeriod.current())
                ? Calendar.getInstance().get(Calendar.DAY_OF_MONTH) : 0;
        double marker = today > 0 ? (double) today / days : -1;

        BudgetMath.Overall overall = BudgetMath.overall(budgets);
        RingView ring = findViewById(R.id.ring_overall);
        ring.set(overall.hasBudget() ? overall.spent / overall.limit : 0,
                overall.hasBudget() ? marker : -1, overall.spent > overall.limit);
        set(R.id.tv_percent, overall.hasBudget()
                ? BudgetMath.percentUsed(overall.spent, overall.limit) + "%" : "0%");
        if (overall.hasBudget()) {
            double left = overall.limit - overall.spent;
            set(R.id.tv_summary_caption, getString(left >= 0
                    ? R.string.ledger_left : R.string.ledger_over, month.label()));
            set(R.id.tv_overall_summary, MoneyFormatter.format(Math.abs(left)));
            set(R.id.tv_summary_status, getString(R.string.ledger_of_limits,
                    MoneyFormatter.format(overall.spent),
                    MoneyFormatter.format(overall.limit)));
        } else {
            set(R.id.tv_summary_caption, getString(R.string.budget_summary_caption,
                    month.label()));
            set(R.id.tv_overall_summary, getString(R.string.budget_overall_none_short));
            set(R.id.tv_summary_status, getString(R.string.budget_overall_none));
        }

        LinearLayout list = findViewById(R.id.list_budget);
        list.removeAllViews();
        for (int i = 0; i < ORDER.length; i++) {
            List<BudgetWithSpent> group = new ArrayList<>();
            for (BudgetWithSpent budget : budgets) {
                if (budget.limitAmount > 0 && Pace.status(budget.spent, budget.limitAmount,
                        today, days) == ORDER[i]) {
                    group.add(budget);
                }
            }
            if (group.isEmpty()) {
                continue;
            }
            Rows.section(list, getString(HEADINGS[i]));
            for (BudgetWithSpent budget : group) {
                BudgetTiles.add(list, budget, today, days, () -> editLimit(budget));
            }
        }
        boolean headed = false;
        for (BudgetWithSpent budget : budgets) {
            if (budget.limitAmount > 0) {
                continue;
            }
            if (!headed) {
                Rows.section(list, getString(R.string.ledger_group_none));
                headed = true;
            }
            BudgetTiles.add(list, budget, today, days, () -> editLimit(budget));
        }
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
