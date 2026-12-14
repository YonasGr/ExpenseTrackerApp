package com.expensetracker.planning;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Savings goal progress (T-84). */
public class GoalMathTest {

    @Test
    public void percentRoundsDownAndStaysWithinBounds() {
        assertEquals(0, GoalMath.percent(0, 100));
        assertEquals(38, GoalMath.percent(11500, 30000));
        assertEquals(99, GoalMath.percent(99.99, 100)); // not 100 until it is really reached
        assertEquals(100, GoalMath.percent(250, 100));
        assertEquals(0, GoalMath.percent(50, 0));
    }

    @Test
    public void reachedOnlyAtTheFullTarget() {
        assertFalse(GoalMath.isReached(99.99, 100));
        assertTrue(GoalMath.isReached(100, 100));
        assertTrue(GoalMath.isReached(0.1 + 0.2, 0.3)); // floating-point noise
    }

    @Test
    public void remainingIsNeverNegative() {
        assertEquals(0.01, GoalMath.remaining(99.99, 100), 0.0);
        assertEquals(0.0, GoalMath.remaining(120, 100), 0.0);
    }
}
