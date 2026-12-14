package com.expensetracker.ui;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ChartScaleTest {

    @Test
    public void niceMaxRoundsUpToOneTwoFiveOrTen() {
        assertEquals(1.0, ChartScale.niceMax(0), 0.0);
        assertEquals(1.0, ChartScale.niceMax(-5), 0.0);
        assertEquals(10.0, ChartScale.niceMax(7), 0.0);
        assertEquals(500.0, ChartScale.niceMax(237), 0.0);
        assertEquals(1000.0, ChartScale.niceMax(1000), 0.0);
        assertEquals(2000.0, ChartScale.niceMax(1250.5), 0.0);
        assertEquals(0.5, ChartScale.niceMax(0.3), 1e-12);
    }

    @Test
    public void niceMaxIsNeverBelowTheInput() {
        for (double v = 0.01; v < 5_000_000; v *= 1.37) {
            double nice = ChartScale.niceMax(v);
            if (nice < v) {
                throw new AssertionError(nice + " < " + v);
            }
        }
    }
}
