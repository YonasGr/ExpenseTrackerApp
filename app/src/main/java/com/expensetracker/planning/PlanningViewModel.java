package com.expensetracker.planning;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import com.expensetracker.data.entity.Goal;
import com.expensetracker.data.model.RecurringWithCategory;
import com.expensetracker.ui.BaseViewModel;
import com.expensetracker.ui.Dates;

import java.util.List;

/** S12 and S13: repeating entries and savings goals (FR-6.x). */
public class PlanningViewModel extends BaseViewModel {

    private final LiveData<List<RecurringWithCategory>> recurring;
    private final LiveData<List<Goal>> goals;

    public PlanningViewModel(@NonNull Application application) {
        super(application);
        recurring = planning.observeRecurring(userId());
        goals = planning.observeGoals(userId());
    }

    public LiveData<List<RecurringWithCategory>> getRecurring() {
        return recurring;
    }

    public LiveData<List<Goal>> getGoals() {
        return goals;
    }

    public void setActive(long ruleId, boolean active) {
        long user = userId();
        background(() -> planning.setRecurringActive(user, ruleId, active, Dates.today()));
    }

    public void changeAmount(long ruleId, double amount) {
        long user = userId();
        background(() -> planning.changeRecurringAmount(user, ruleId, amount));
    }

    public void deleteRecurring(long ruleId) {
        long user = userId();
        background(() -> planning.deleteRecurring(user, ruleId));
    }

    public void addGoal(String name, double target) {
        long user = userId();
        background(() -> planning.addGoal(user, name, target));
    }

    public void editGoal(long goalId, String name, double target) {
        long user = userId();
        background(() -> planning.editGoal(user, goalId, name, target));
    }

    /** Adds to the saved amount, or takes out when {@code change} is negative. */
    public void changeSaved(long goalId, double change) {
        long user = userId();
        background(() -> planning.changeSaved(user, goalId, change));
    }

    public void deleteGoal(long goalId) {
        long user = userId();
        background(() -> planning.deleteGoal(user, goalId));
    }
}
