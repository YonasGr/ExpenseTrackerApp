package com.expensetracker.ui;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * Single place where money becomes text (AD-6, FR-5.7).
 *
 * <p>Amounts are ETB with two decimals and comma grouping, e.g. {@code ETB 1,250.50}. Formatting
 * is pinned to {@link Locale#US} so the output never changes with the device language.
 */
public final class MoneyFormatter {

    private static final String CURRENCY = "ETB";

    private MoneyFormatter() {
    }

    /** Formats {@code amount} as ETB; negatives render as {@code -ETB 12.00}. */
    public static String format(double amount) {
        BigDecimal rounded = BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP);
        boolean negative = rounded.signum() < 0;
        String digits = String.format(Locale.US, "%,.2f", rounded.abs());
        return (negative ? "-" : "") + CURRENCY + " " + digits;
    }
}
