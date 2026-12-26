package com.expensetracker.auth;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Remembers which user is signed in across launches (FR-1.7). Stores only the user id, never
 * any credential material.
 */
public class SessionManager {

    private static final String PREFS_NAME = "session";
    private static final String KEY_USER_ID = "user_id";
    private static final long NO_USER = -1L;

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public boolean isSignedIn() {
        return getUserId() != NO_USER;
    }

    /** The signed-in user's id, or -1 when nobody is signed in. */
    public long getUserId() {
        return prefs.getLong(KEY_USER_ID, NO_USER);
    }

    public void signIn(long userId) {
        prefs.edit().putLong(KEY_USER_ID, userId).apply();
    }

    /** Remembers the account that has only a PIN, which therefore cannot sign back in. */
    public void markLocal(long userId) {
        prefs.edit().putLong("local_id", userId).apply();
    }

    public boolean isLocal() {
        return isSignedIn() && getUserId() == prefs.getLong("local_id", NO_USER);
    }

    /** Lets the next Google sign-in by this account remove a forgotten PIN. */
    public void requestPinReset() {
        prefs.edit().putLong("pin_reset", getUserId()).apply();
    }

    public boolean takePinReset(long userId) {
        if (prefs.getLong("pin_reset", NO_USER) != userId) {
            return false;
        }
        prefs.edit().remove("pin_reset").apply();
        return true;
    }

    public void signOut() {
        prefs.edit().remove(KEY_USER_ID).apply();
    }
}
