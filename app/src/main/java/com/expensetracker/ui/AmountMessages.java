package com.expensetracker.ui;

import androidx.annotation.StringRes;

import com.expensetracker.R;

/** Maps amount-parsing errors to user-facing strings. */
public final class AmountMessages {

    private AmountMessages() {
    }

    @StringRes
    public static int forError(AmountParser.Error error) {
        switch (error) {
            case EMPTY:
                return R.string.error_required;
            case NOT_A_NUMBER:
                return R.string.error_amount_not_a_number;
            case NOT_POSITIVE:
                return R.string.error_amount_not_positive;
            case TOO_MANY_DECIMALS:
                return R.string.error_amount_decimals;
            case TOO_LARGE:
                return R.string.error_amount_too_large;
            default:
                throw new IllegalArgumentException("No message for " + error);
        }
    }
}
