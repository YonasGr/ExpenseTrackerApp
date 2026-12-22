package com.expensetracker.planning;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.R;
import com.expensetracker.data.model.RecurringWithCategory;
import com.expensetracker.transaction.TransactionFormActivity;
import com.expensetracker.ui.AmountMessages;
import com.expensetracker.ui.AmountParser;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.InputDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** S12: entries that repeat; pause them, change their amount or stop them (FR-6.1 to FR-6.3). */
public class RecurringActivity extends BaseActivity {

    private PlanningViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_recurring);
        setUpToolbar(R.string.recurring_title, true);
        viewModel = new ViewModelProvider(this).get(PlanningViewModel.class);

        View empty = findViewById(R.id.empty_state);
        View add = findViewById(R.id.fab_add);
        RecurringAdapter adapter = new RecurringAdapter(this::showActions);
        ((RecyclerView) findViewById(R.id.rv_recurring)).setAdapter(adapter);
        viewModel.getRecurring().observe(this, list -> {
            List<RecurringWithCategory> ordered = new ArrayList<>(list);
            ordered.sort(Comparator.comparing((RecurringWithCategory r) -> !r.rule.active)
                    .thenComparingLong(r -> r.rule.nextDate));
            adapter.submitList(ordered);
            empty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
            add.setVisibility(list.isEmpty() ? View.GONE : View.VISIBLE);
        });
        findViewById(R.id.fab_add).setOnClickListener(v ->
                startActivity(new Intent(this, TransactionFormActivity.class)
                        .putExtra(TransactionFormActivity.EXTRA_REPEAT, true)));
        findViewById(R.id.btn_empty_add).setOnClickListener(v ->
                startActivity(new Intent(this, TransactionFormActivity.class)
                        .putExtra(TransactionFormActivity.EXTRA_REPEAT, true)));
    }

    private void showActions(RecurringWithCategory item) {
        long id = item.rule.id;
        CharSequence[] labels = {
                getString(item.rule.active ? R.string.recurring_pause : R.string.recurring_resume),
                getString(R.string.recurring_change_amount),
                getString(R.string.recurring_stop)};
        new MaterialAlertDialogBuilder(this)
                .setTitle(RecurringAdapter.title(item))
                .setItems(labels, (dialog, which) -> {
                    if (which == 0) {
                        viewModel.setActive(id, !item.rule.active);
                    } else if (which == 1) {
                        changeAmount(item);
                    } else {
                        confirmStop(id);
                    }
                })
                .show();
    }

    private void changeAmount(RecurringWithCategory item) {
        InputDialog.showAmount(this, R.string.recurring_amount_title,
                R.string.recurring_amount_hint, AmountParser.toInputText(item.rule.amount),
                input -> AmountMessages.validate(this, input),
                input -> viewModel.changeAmount(item.rule.id, AmountParser.parse(input).value));
    }

    private void confirmStop(long ruleId) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.recurring_stop_title)
                .setMessage(R.string.recurring_stop_message)
                .setPositiveButton(R.string.recurring_stop,
                        (dialog, which) -> viewModel.deleteRecurring(ruleId))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }
}
