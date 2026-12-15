package com.expensetracker.planning;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.R;
import com.expensetracker.budget.CategoryRules;
import com.expensetracker.data.entity.Goal;
import com.expensetracker.ui.AmountMessages;
import com.expensetracker.ui.AmountParser;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.InputDialog;
import com.expensetracker.ui.MoneyFormatter;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** S13: savings goals; set a target, then add or take out money (FR-6.4, FR-6.5). */
public class GoalsActivity extends BaseActivity {

    private PlanningViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_goals);
        setUpToolbar(R.string.goals_title, true);
        viewModel = new ViewModelProvider(this).get(PlanningViewModel.class);

        View empty = findViewById(R.id.empty_state);
        View add = findViewById(R.id.fab_add);
        GoalAdapter adapter = new GoalAdapter(this::showActions);
        ((RecyclerView) findViewById(R.id.rv_goals)).setAdapter(adapter);
        viewModel.getGoals().observe(this, list -> {
            adapter.submitList(list);
            empty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
            add.setVisibility(list.isEmpty() ? View.GONE : View.VISIBLE);
        });
        findViewById(R.id.fab_add).setOnClickListener(v -> showEditor(null));
        findViewById(R.id.btn_empty_add).setOnClickListener(v -> showEditor(null));
    }

    private void showActions(Goal goal) {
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
                        showEditor(goal);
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

    /** @param goal the goal to edit, or null to start a new one */
    private void showEditor(@Nullable Goal goal) {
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
            String nameError = validateName(nameText);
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

    /** Goal names follow the same length rule as category names. */
    @Nullable
    private String validateName(String input) {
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
