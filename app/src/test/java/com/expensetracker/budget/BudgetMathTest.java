package com.expensetracker.budget;

import static com.expensetracker.budget.BudgetMath.Level;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.expensetracker.data.model.BudgetWithSpent;

import java.util.Arrays;
import java.util.Collections;

import org.junit.Test;

public class BudgetMathTest {

    private static BudgetWithSpent budget(double limit, double spent) {
        BudgetWithSpent b = new BudgetWithSpent();
        b.limitAmount = limit;
        b.spent = spent;
        return b;
    }

    @Test
    public void levelThresholds() {
        assertEquals(Level.NONE, BudgetMath.level(50, 0));
        assertEquals(Level.OK, BudgetMath.level(0, 100));
        assertEquals(Level.OK, BudgetMath.level(74.99, 100));
        assertEquals(Level.WARNING, BudgetMath.level(75, 100));
        assertEquals(Level.WARNING, BudgetMath.level(100, 100));
        assertEquals(Level.OVER, BudgetMath.level(100.01, 100));
    }

    @Test
    public void floatingPointNoiseDoesNotFlipTheStatus() {
        // 0.1 + 0.2 is 0.30000000000000004 in doubles, but exactly 30 cents.
        assertEquals(Level.WARNING, BudgetMath.level(0.1 + 0.2, 0.3));
    }

    @Test
    public void percentAndProgress() {
        assertEquals(0, BudgetMath.percentUsed(10, 0));
        assertEquals(50, BudgetMath.percentUsed(50, 100));
        assertEquals(120, BudgetMath.percentUsed(120, 100));
        assertEquals(100, BudgetMath.progress(120, 100));
        assertEquals(0, BudgetMath.progress(0, 100));
    }

    @Test
    public void wouldExceedOnlyWhenALimitIsSetAndIsCrossed() {
        assertFalse(BudgetMath.wouldExceed(0, 1000, 1000));
        assertFalse(BudgetMath.wouldExceed(100, 60, 40));
        assertTrue(BudgetMath.wouldExceed(100, 60, 40.01));
        assertTrue(BudgetMath.wouldExceed(100, 100, 0.01));
    }

    @Test
    public void overallIsTheSumOfLimitsAndCountsOnlyBudgetedSpending() {
        BudgetMath.Overall overall = BudgetMath.overall(Arrays.asList(
                budget(300, 120), budget(200, 250), budget(0, 999)));

        assertEquals(500.0, overall.limit, 0.0);
        assertEquals(370.0, overall.spent, 0.0);
        assertTrue(overall.hasBudget());
    }

    @Test
    public void overallWithNoLimitsHasNoBudget() {
        assertFalse(BudgetMath.overall(Collections.<BudgetWithSpent>emptyList()).hasBudget());
        assertFalse(BudgetMath.overall(Collections.singletonList(budget(0, 50))).hasBudget());
    }
}
