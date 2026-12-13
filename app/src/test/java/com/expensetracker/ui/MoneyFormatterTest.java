package com.expensetracker.ui;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class MoneyFormatterTest {

    @Test
    public void formatsTwoDecimalsWithGrouping() {
        assertEquals("ETB 1,250.50", MoneyFormatter.format(1250.5));
    }

    @Test
    public void formatsZero() {
        assertEquals("ETB 0.00", MoneyFormatter.format(0));
    }

    @Test
    public void roundsHalfUpToTwoDecimals() {
        assertEquals("ETB 0.11", MoneyFormatter.format(0.105));
    }

    @Test
    public void formatsLargeAmounts() {
        assertEquals("ETB 1,234,567.89", MoneyFormatter.format(1234567.89));
    }

    @Test
    public void putsMinusBeforeCurrencyForNegatives() {
        assertEquals("-ETB 75.00", MoneyFormatter.format(-75));
    }

    @Test
    public void tinyNegativeThatRoundsToZeroHasNoSign() {
        assertEquals("ETB 0.00", MoneyFormatter.format(-0.001));
    }
}
