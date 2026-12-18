package com.expensetracker.auth;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;

/** Stores the user's selected profile photo URI locally on this device. */
public final class ProfilePhotoStore {

    private static final String PREFS = "profile_preferences";
    private static final String KEY_PHOTO_URI = "photo_uri";

    private ProfilePhotoStore() {
    }

    public static String load(Context context) {
        return preferences(context).getString(key(context), null);
    }

    static void save(Context context, String uri) {
        preferences(context).edit().putString(key(context), uri).apply();
    }

    public static void clear(Context context) {
        String saved = load(context);
        if (saved != null) {
            try {
                context.getContentResolver().releasePersistableUriPermission(Uri.parse(saved),
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (SecurityException ignored) {
                // A temporary URI may not have had a persistable grant.
            }
        }
        preferences(context).edit().remove(key(context)).apply();
    }

    private static String key(Context context) {
        long userId = com.expensetracker.ExpensetrackerApp.from(context)
                .getSessionManager().getUserId();
        return KEY_PHOTO_URI + "_" + userId;
    }

    private static SharedPreferences preferences(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
