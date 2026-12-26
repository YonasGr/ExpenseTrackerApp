package com.expensetracker.backup;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Backups live in Download/ExTrack, which stays on the phone after an uninstall. */
final class BackupFiles {

    static final class Entry {
        final String name;
        final Uri uri;

        Entry(String name, Uri uri) {
            this.name = name;
            this.uri = uri;
        }
    }

    private BackupFiles() {
    }

    private static File legacyFolder() {
        return new File(Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS), "ExTrack");
    }

    static void save(Context context, byte[] bytes) throws IOException {
        String name = "extrack-"
                + new SimpleDateFormat("yyyy-MM-dd-HHmmss", Locale.US).format(new Date()) + ".json";
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            File folder = legacyFolder();
            if (!folder.isDirectory() && !folder.mkdirs()) {
                throw new IOException("No backup folder");
            }
            try (OutputStream out = new FileOutputStream(new File(folder, name))) {
                out.write(bytes);
            }
            return;
        }
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        values.put(MediaStore.MediaColumns.MIME_TYPE, "application/json");
        values.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/ExTrack/");
        ContentResolver resolver = context.getContentResolver();
        Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        if (uri == null) {
            throw new IOException("Could not create the backup");
        }
        try (OutputStream out = resolver.openOutputStream(uri)) {
            out.write(bytes);
        } catch (IOException | RuntimeException e) {
            resolver.delete(uri, null, null);
            throw e;
        }
    }

    /** Newest first. The date in the name sorts correctly as text. */
    static List<Entry> list(Context context) {
        List<Entry> found = new ArrayList<>();
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            File[] files = legacyFolder().listFiles();
            if (files != null) {
                for (File f : files) {
                    if (f.getName().startsWith("extrack-")) {
                        found.add(new Entry(f.getName(), Uri.fromFile(f)));
                    }
                }
            }
        } else {
            Uri all = MediaStore.Downloads.EXTERNAL_CONTENT_URI;
            String[] columns = {MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME};
            try (Cursor c = context.getContentResolver().query(all, columns,
                    MediaStore.MediaColumns.DISPLAY_NAME + " LIKE 'extrack-%'", null, null)) {
                while (c != null && c.moveToNext()) {
                    found.add(new Entry(c.getString(1),
                            Uri.withAppendedPath(all, String.valueOf(c.getLong(0)))));
                }
            }
        }
        Collections.sort(found, (a, b) -> b.name.compareTo(a.name));
        return found;
    }
}
