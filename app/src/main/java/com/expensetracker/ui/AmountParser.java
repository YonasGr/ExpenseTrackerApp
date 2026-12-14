package com.expensetracker.ui;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/**
 * Turns typed text into an ETB amount, the counterpart of {@link MoneyFormatter}. Rejects empty,
 * non-numeric, zero, negative, over-precise (more than two decimals) and absurdly large input
 * (FR-2.3, FR-3.3).
 */
public final class AmountParser {

    public enum Error { NONE, EMPTY, NOT_A_NUMBER, NOT_POSITIVE, TOO_MANY_DECIMALS, TOO_LARGE }

    public static final BigDecimal MAX_AMOUNT = new BigDecimal("999999999.99");

    private static final Pattern NUMBER = Pattern.compile("^[+-]?(\\d+\\.?\\d*|\\.\\d+)$");

    /** Parse outcome: {@code value} is meaningful only when {@code error} is {@link Error#NONE}. */
    public static final class Result {
        public final Error error;
        public final double value;

        private Result(Error error, double value) {
            this.error = error;
            this.value = value;
        }

        public boolean isValid() {
            return error == Error.NONE;
        }
    }

    private AmountParser() {
    }

    public static Result parse(String text) {
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.isEmpty()) {
            return fail(Error.EMPTY);
        }
        if (!NUMBER.matcher(trimmed).matches()) {
            return fail(Error.NOT_A_NUMBER);
        }
        BigDecimal amount = new BigDecimal(trimmed);
        if (amount.signum() <= 0) {
            return fail(Error.NOT_POSITIVE);
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            return fail(Error.TOO_MANY_DECIMALS);
        }
        if (amount.compareTo(MAX_AMOUNT) > 0) {
            return fail(Error.TOO_LARGE);
        }
        return new Result(Error.NONE, amount.doubleValue());
    }

    /** Plain editable text for an amount, e.g. {@code 1250.5}; no grouping and no currency. */
    public static String toInputText(double amount) {
        return BigDecimal.valueOf(amount).stripTrailingZeros().toPlainString();
    }

    private static Result fail(Error error) {
        return new Result(error, 0);
    }
}
