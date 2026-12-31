package com.expensetracker.planning;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.widget.NestedScrollView;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.R;
import com.expensetracker.budget.CategoryRules;
import com.expensetracker.data.entity.Goal;
import com.expensetracker.data.model.RecurringWithCategory;
import com.expensetracker.transaction.TransactionFormActivity;
import com.expensetracker.ui.AmountMessages;
import com.expensetracker.ui.AmountParser;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.InputDialog;
import com.expensetracker.ui.MoneyFormatter;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Separate views of upcoming scheduled entries and savings goals. */
public class PlansActivity extends BaseActivity {

    static final String EXTRA_FOCUS = "plans_focus";
    static final String FOCUS_RECURRING = "recurring";
    static final String FOCUS_GOALS = "goals";

    private PlanningViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_plans);
        setUpToolbar(R.string.plans_title, true);
        viewModel = new ViewModelProvider(this).get(PlanningViewModel.class);

        View recurringEmpty = findViewById(R.id.empty_state);
        View goalsEmpty = findViewById(R.id.empty_goals);
        RecyclerView recurringList = findViewById(R.id.rv_recurring);
        RecyclerView goalsList = findViewById(R.id.rv_goals);
        recurringList.setNestedScrollingEnabled(false);
        goalsList.setNestedScrollingEnabled(false);

        RecurringAdapter recurringAdapter = new RecurringAdapter(this::showRecurringActions);
        recurringList.setAdapter(recurringAdapter);
        GoalAdapter goalAdapter = new GoalAdapter(this::showGoalActions);
        goalsList.setAdapter(goalAdapter);

        viewModel.getRecurring().observe(this, list -> {
            List<RecurringWithCategory> ordered = new ArrayList<>(list);
            ordered.sort(Comparator.comparing((RecurringWithCategory item) -> !item.rule.active)
                    .thenComparingLong(item -> item.rule.nextDate));
            recurringAdapter.submitList(ordered);
            recurringEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        });
        viewModel.getGoals().observe(this, list -> {
            goalAdapter.submitList(list);
            goalsEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        });

        findViewById(R.id.btn_add_recurring).setOnClickListener(v -> addRecurring());
        findViewById(R.id.btn_add_goal).setOnClickListener(v -> showGoalEditor(null));

        String focus = getIntent().getStringExtra(EXTRA_FOCUS);
        if (focus != null) {
            View section = findViewById(FOCUS_GOALS.equals(focus)
                    ? R.id.section_goals : R.id.section_recurring);
            NestedScrollView scroll = findViewById(R.id.scroll_plans);
            scroll.post(() -> scroll.smoothScrollTo(0, section.getTop()));
        }
    }

    private void addRecurring() {
        startActivity(new Intent(this, TransactionFormActivity.class)
                .putExtra(TransactionFormActivity.EXTRA_REPEAT, true));
    }

    private void showRecurringActions(RecurringWithCategory item) {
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
                        changeRecurringAmount(item);
                    } else {
                        confirmStop(id);
                    }
                })
                .show();
    }

    private void changeRecurringAmount(RecurringWithCategory item) {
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

    private void showGoalActions(Goal goal) {
        CharSequence[] labels = {
                getString(R.string.goal_add_money), getString(R.string.goal_take_out),
                getString(R.string.goal_edit), getString(R.string.action_delete)};
        double remaining = GoalMath.remaining(goal.savedAmount, goal.targetAmount);
        new MaterialAlertDialogBuilder(this)
                .setTitle(remaining > 0
                        ? getString(R.string.goal_actions_title, goal.name,
                                MoneyFormatter.format(remaining))
                        : goal.name)
                .setItems(labels, (dialog, which) -> {
                    if (which == 0) {
                        addMoney(goal);
                    } else if (which == 1) {
                        takeOut(goal);
                    } else if (which == 2) {
                        showGoalEditor(goal);
                    } else {
                        confirmDelete(goal);
                    }
                })
                .show();
    }

    private void addMoney(Goal goal) {
        InputDialog.showAmount(this, R.string.goal_add_money, R.string.goal_amount_hint, null,
                input -> AmountMessages.validate(this, input),
                input -> viewModel.changeSaved(goal.id, AmountParser.parse(input).value));
    }

    private void takeOut(Goal goal) {
        InputDialog.showAmount(this, R.string.goal_take_out, R.string.goal_amount_hint, null,
                input -> {
                    String error = AmountMessages.validate(this, input);
                    if (error == null && AmountParser.parse(input).value > goal.savedAmount) {
                        return getString(R.string.error_goal_take_out,
                                MoneyFormatter.format(goal.savedAmount));
                    }
                    return error;
                },
                input -> viewModel.changeSaved(goal.id, -AmountParser.parse(input).value));
    }

    private void showGoalEditor(@Nullable Goal goal) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_goal, null);
        TextInputLayout nameLayout = view.findViewById(R.id.til_name);
        TextInputLayout targetLayout = view.findViewById(R.id.til_target);
        TextInputEditText name = view.findViewById(R.id.et_name);
        TextInputEditText target = view.findViewById(R.id.et_target);
        if (goal != null) {
            name.setText(goal.name);
            target.setText(AmountParser.toInputText(goal.targetAmount));
        }
        @StringRes int title = goal == null ? R.string.goal_new_title : R.string.goal_edit;
        InputDialog.showForm(this, getString(title), view, () -> {
            String nameText = InputDialog.text(name);
            String targetText = InputDialog.text(target);
            String nameError = validateGoalName(nameText);
            String targetError = AmountMessages.validate(this, targetText);
            nameLayout.setError(nameError);
            targetLayout.setError(targetError);
            if (nameError != null || targetError != null) {
                return false;
            }
            double amount = AmountParser.parse(targetText).value;
            if (goal == null) {
                viewModel.addGoal(nameText, amount);
            } else {
                viewModel.editGoal(goal.id, nameText, amount);
            }
            return true;
        });
    }

    @Nullable
    private String validateGoalName(String input) {
        switch (CategoryRules.validateName(input)) {
            case EMPTY:
                return getString(R.string.error_required);
            case TOO_LONG:
                return getString(R.string.error_category_name_long);
            default:
                return null;
        }
    }

    private void confirmDelete(Goal goal) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.goal_delete_title)
                .setMessage(R.string.goal_delete_message)
                .setPositiveButton(R.string.action_delete,
                        (dialog, which) -> viewModel.deleteGoal(goal.id))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }
}
