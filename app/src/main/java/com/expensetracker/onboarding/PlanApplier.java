package com.expensetracker.onboarding;

import com.expensetracker.data.Repository;
import com.expensetracker.data.PlanningRepository;
import com.expensetracker.data.entity.Category;
import com.expensetracker.data.CategoryResult;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.ui.MonthPeriod;
import com.expensetracker.data.AppDatabase;

import java.util.Map;

/** Turns a finished {@link SetupPlan} into categories, this month's limits and a savings goal. */
public final class PlanApplier {

    /** What was actually created, for the confirmation shown at the end of setup. */
    public static final class Result {
        public final double totalBudget;
        public final int categories;
        public final double monthlySavings;

        Result(double totalBudget, int categories, double monthlySavings) {
            this.totalBudget = totalBudget;
            this.categories = categories;
            this.monthlySavings = monthlySavings;
        }
    }

    private PlanApplier() {
    }

    /** Blocking; call from a background thread. */
    public static Result apply(AppDatabase db, Repository repository, PlanningRepository planning,
            long userId, SetupPlan plan, MonthPeriod month) {
        Map<String, Double> limits = plan.limits();
        int configured = 0;
        for (String area : plan.getAreas()) {
            Category category = db.categoryDao().findByName(userId, EntryType.EXPENSE, area);
            if (category == null) {
                CategoryResult added = repository.addCategory(
                        userId, area, EntryType.EXPENSE, iconFor(area));
                if (added == CategoryResult.OK) {
                    category = db.categoryDao().findByName(userId, EntryType.EXPENSE, area);
                }
            }
            if (category == null) {
                continue;
            }
            configured++;
            Double limit = limits.get(area);
            if (limit != null) {
                repository.setBudgetLimit(userId, category.id, month, limit);
            }
        }
        double savings = plan.getMonthlySavings();
        if (savings > 0) {
            String name = plan.getSavingsName().isEmpty() ? "Savings" : plan.getSavingsName();
            planning.addGoal(userId, name, savings);
        }
        return new Result(plan.totalBudget(), configured, savings);
    }

    private static String iconFor(String area) {
        return "coffee & fun".equalsIgnoreCase(area) ? "coffee" : "custom";
    }
}
