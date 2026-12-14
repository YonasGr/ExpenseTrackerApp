package com.expensetracker.ui;

import android.content.Context;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.expensetracker.R;

/** User-facing messages for amounts that cannot be used. */
public final class AmountMessages {

    private AmountMessages() {
    }

    /** The message for an unusable amount, or null when {@code input} is fine. */
    @Nullable
    public static String validate(Context context, String input) {
        AmountParser.Result result = AmountParser.parse(input);
        return result.isValid() ? null : context.getString(forError(result.error));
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
