package com.expensetracker.auth;

/** Outcome of an account operation; failures carry a {@link Status} and no user id. */
public final class AuthResult {

    public enum Status {
        OK,
        EMAIL_TAKEN,
        /** Unknown email or wrong password: deliberately indistinguishable (FR-1.6). */
        INVALID_CREDENTIALS,
        /** The current password supplied while changing the password was wrong. */
        WRONG_PASSWORD,
        USER_NOT_FOUND,
        ERROR
    }

    private final Status status;
    private final long userId;

    private AuthResult(Status status, long userId) {
        this.status = status;
        this.userId = userId;
    }

    public static AuthResult ok(long userId) {
        return new AuthResult(Status.OK, userId);
    }

    public static AuthResult failure(Status status) {
        if (status == Status.OK) {
            throw new IllegalArgumentException("Use ok(userId) for success");
        }
        return new AuthResult(status, -1);
    }

    public boolean isOk() {
        return status == Status.OK;
    }

    public Status getStatus() {
        return status;
    }

    public long getUserId() {
        return userId;
    }
}
