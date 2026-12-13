package com.expensetracker.auth;

import androidx.annotation.StringRes;

import com.expensetracker.R;

/** Maps validation and account outcomes to user-facing strings. */
final class AuthMessages {

    private AuthMessages() {
    }

    @StringRes
    static int forValidation(AuthValidator.Error error) {
        switch (error) {
            case EMPTY:
                return R.string.error_required;
            case INVALID_EMAIL:
                return R.string.error_invalid_email;
            case PASSWORD_TOO_SHORT:
                return R.string.error_password_short;
            case PASSWORD_MISMATCH:
                return R.string.error_password_mismatch;
            default:
                throw new IllegalArgumentException("No message for " + error);
        }
    }
}
