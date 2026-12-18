package com.expensetracker.auth;

import android.content.Context;
import android.content.SharedPreferences;

/** Salted local PIN credentials scoped to the signed-in local account. */
public final class AppPinCredentialStore {

    private static final String PREFS = "app_pin";
    private static final String KEY_SALT = "salt";
    private static final String KEY_HASH = "hash";

    private AppPinCredentialStore() {
    }

    public static boolean hasPin(Context context, long userId) {
        return preferences(context).contains(key(KEY_HASH, userId));
    }

    public static void save(Context context, long userId, String salt, String hash) {
        preferences(context).edit().putString(key(KEY_SALT, userId), salt)
                .putString(key(KEY_HASH, userId), hash).apply();
    }

    public static boolean verify(Context context, long userId, String pin) {
        SharedPreferences prefs = preferences(context);
        String salt = prefs.getString(key(KEY_SALT, userId), "");
        String hash = prefs.getString(key(KEY_HASH, userId), "");
        return !salt.isEmpty() && !hash.isEmpty() && PasswordHasher.verify(pin, salt, hash);
    }

    public static void clear(Context context, long userId) {
        preferences(context).edit().remove(key(KEY_SALT, userId))
                .remove(key(KEY_HASH, userId)).apply();
    }

    private static String key(String name, long userId) {
        return name + "_" + userId;
    }

    private static SharedPreferences preferences(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
