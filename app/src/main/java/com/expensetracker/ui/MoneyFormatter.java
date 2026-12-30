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

    /** Short form for chart labels, without currency: {@code 950}, {@code 1.2k}, {@code 3M}. */
    /** "12,480" or "99.50": for screens that show the currency once beside the figure. */
    public static String plain(double amount) {
        BigDecimal rounded = BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP);
        String digits = String.format(Locale.US, "%,.2f", rounded);
        return digits.endsWith(".00") ? digits.substring(0, digits.length() - 3) : digits;
    }

    /** Text size for a headline figure, so long amounts stay on one line. */
    public static float heroSize(String figure) {
        return figure.length() > 11 ? 34 : figure.length() > 8 ? 44 : 56;
    }

    public static String formatCompact(double amount) {
        double abs = Math.abs(amount);
        String sign = amount < 0 ? "-" : "";
        if (abs >= 1_000_000) {
            return sign + oneDecimal(abs / 1_000_000) + "M";
        }
        if (abs >= 1_000) {
            return sign + oneDecimal(abs / 1_000) + "k";
        }
        return sign + String.format(Locale.US, "%.0f", abs);
    }

    private static String oneDecimal(double value) {
        String text = String.format(Locale.US, "%.1f", value);
        return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
    }
}
