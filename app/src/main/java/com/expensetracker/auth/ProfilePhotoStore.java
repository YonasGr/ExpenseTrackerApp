package com.expensetracker.auth;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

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

    /** Downloads Google's account photo for a new local profile, without blocking the UI. */
    static void saveGooglePhoto(Context context, Uri photoUri) {
        if (photoUri == null || load(context) != null || !"https".equals(photoUri.getScheme())) {
            return;
        }
        HttpURLConnection connection = null;
        File photo = new File(context.getFilesDir(), "google-profile-"
                + com.expensetracker.ExpensetrackerApp.from(context).getSessionManager().getUserId()
                + ".jpg");
        try {
            connection = (HttpURLConnection) new URL(photoUri.toString()).openConnection();
            connection.setConnectTimeout(4000);
            connection.setReadTimeout(4000);
            connection.setInstanceFollowRedirects(true);
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                return;
            }
            try (InputStream input = connection.getInputStream();
                 FileOutputStream output = new FileOutputStream(photo)) {
                byte[] buffer = new byte[8192];
                int total = 0;
                int read;
                while ((read = input.read(buffer)) != -1) {
                    total += read;
                    if (total > 2 * 1024 * 1024) {
                        photo.delete();
                        return;
                    }
                    output.write(buffer, 0, read);
                }
            }
            save(context, Uri.fromFile(photo).toString());
        } catch (Exception ignored) {
            photo.delete();
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    public static void clear(Context context) {
        String saved = load(context);
        if (saved != null) {
            try {
                Uri uri = Uri.parse(saved);
                if ("file".equals(uri.getScheme())) {
                    new File(uri.getPath()).delete();
                } else {
                    context.getContentResolver().releasePersistableUriPermission(uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION);
                }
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
