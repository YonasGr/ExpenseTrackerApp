package com.expensetracker.onboarding;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Map;

import org.junit.Test;

public class SetupPlanTest {

    private static SetupPlan plan(double income, double savings, String... areas) {
        SetupPlan plan = new SetupPlan();
        plan.setMonthlyIncome(income);
        plan.setMonthlySavings(savings);
        plan.getAreas().addAll(Arrays.asList(areas));
        return plan;
    }

    @Test
    public void nothingIsAllocatedWithoutIncome() {
        assertTrue(plan(0, 0, "Food", "Rent").limits().isEmpty());
    }

    @Test
    public void nothingIsAllocatedWithoutAreas() {
        assertTrue(plan(10000, 0).limits().isEmpty());
    }

    @Test
    public void savingsComeOffTheTopBeforeCategoriesAreSplit() {
        assertEquals(9000, plan(12000, 3000, "Food").spendingPool(), 0);
        assertEquals(0, plan(2000, 3000, "Food").spendingPool(), 0);
    }

    @Test
    public void limitsFollowTypicalWeightsAndNeverExceedThePool() {
        SetupPlan plan = plan(12000, 2000, "Rent", "Food", "Transport");
        Map<String, Double> limits = plan.limits();
        assertEquals(3, limits.size());
        assertTrue(limits.get("Rent") > limits.get("Food"));
        assertTrue(limits.get("Food") > limits.get("Transport"));
        assertTrue(plan.totalBudget() <= plan.spendingPool());
    }

    @Test
    public void limitsAreWholeTens() {
        for (double limit : plan(12345, 0, "Food", "Health", "Coffee & Fun", "Gym").limits().values()) {
            assertEquals(0, limit % SetupPlan.STEP, 0);
        }
    }

    @Test
    public void unknownCustomAreasGetASmallDefaultShare() {
        assertEquals(5, SetupPlan.weight("Gym"), 0);
        assertEquals(25, SetupPlan.weight("FOOD"), 0);
    }

    @Test
    public void negativeAmountsAreTreatedAsZero() {
        SetupPlan plan = new SetupPlan();
        plan.setMonthlyIncome(-5);
        plan.setMonthlySavings(-1);
        assertEquals(0, plan.getMonthlyIncome(), 0);
        assertEquals(0, plan.getMonthlySavings(), 0);
    }
}
