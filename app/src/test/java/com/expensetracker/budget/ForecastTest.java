package com.expensetracker.budget;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ForecastTest {
    @Test
    public void rentIsCountedOnceAndEverydaySpendingContinues() {
        // 8,000 rent plus 100 a day for 10 days of a 30-day month.
        assertEquals(11000, Forecast.monthEnd(9000, 8000, 10, 30), 0.001);
    }

    @Test
    public void aFinishedMonthIsWhatWasSpent() {
        assertEquals(500, Forecast.monthEnd(500, 0, 31, 31), 0.001);
    }

    @Test
    public void rentAndLargeSinglePaymentsAreOneOff() {
        assertTrue(Forecast.isOneOff("Rent", 10, 0));
        assertTrue(Forecast.isOneOff("Fun", 4000, 18000));
    }
}
