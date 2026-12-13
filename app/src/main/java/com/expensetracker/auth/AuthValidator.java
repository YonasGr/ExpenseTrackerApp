package com.expensetracker.auth;

import java.util.Locale;
import java.util.regex.Pattern;

/** Pure input rules for registration, sign-in and profile forms (FR-1.2, FR-1.3). */
public final class AuthValidator {

    /** Why a field was rejected; screens map each value to a string resource. */
    public enum Error { NONE, EMPTY, INVALID_EMAIL, PASSWORD_TOO_SHORT, PASSWORD_MISMATCH }

    public static final int MIN_PASSWORD_LENGTH = 8;

    private static final Pattern EMAIL = Pattern.compile(
            "^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$");

    private AuthValidator() {
    }

    public static Error validateName(String name) {
        return isBlank(name) ? Error.EMPTY : Error.NONE;
    }

    public static Error validateEmail(String email) {
        if (isBlank(email)) {
            return Error.EMPTY;
        }
        return EMAIL.matcher(email.trim()).matches() ? Error.NONE : Error.INVALID_EMAIL;
    }

    /** Passwords are never trimmed: leading and trailing spaces are part of the secret. */
    public static Error validateNewPassword(String password) {
        if (password == null || password.isEmpty()) {
            return Error.EMPTY;
        }
        return password.length() < MIN_PASSWORD_LENGTH ? Error.PASSWORD_TOO_SHORT : Error.NONE;
    }

    public static Error validateConfirmation(String password, String confirmation) {
        if (confirmation == null || confirmation.isEmpty()) {
            return Error.EMPTY;
        }
        return confirmation.equals(password) ? Error.NONE : Error.PASSWORD_MISMATCH;
    }

    /** Canonical form used for storage and lookup, so "A@x.com" and "a@x.com " are one account. */
    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
