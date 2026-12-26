package com.expensetracker.backup;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.sqlite.db.SupportSQLiteDatabase;

import com.expensetracker.data.AppDatabase;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** One person's records as JSON, and back. The sign-in details are never included. */
final class BackupStore {

    /** Categories come first because the other tables point at them. */
    private static final String[] TABLES =
            {"categories", "transactions", "budgets", "recurring_rules", "goals"};

    private BackupStore() {
    }

    static String export(AppDatabase room, long userId) throws JSONException {
        SupportSQLiteDatabase db = room.getOpenHelper().getWritableDatabase();
        JSONObject out = new JSONObject().put("app", "extrack").put("format", 1);
        for (String table : TABLES) {
            JSONArray rows = new JSONArray();
            try (Cursor c = db.query("SELECT * FROM " + table + " WHERE userId = ?",
                    new Object[]{userId})) {
                while (c.moveToNext()) {
                    JSONObject row = new JSONObject();
                    for (int i = 0; i < c.getColumnCount(); i++) {
                        int type = c.getType(i);
                        if (type == Cursor.FIELD_TYPE_INTEGER) {
                            row.put(c.getColumnName(i), c.getLong(i));
                        } else if (type == Cursor.FIELD_TYPE_FLOAT) {
                            row.put(c.getColumnName(i), c.getDouble(i));
                        } else if (type == Cursor.FIELD_TYPE_STRING) {
                            row.put(c.getColumnName(i), c.getString(i));
                        }
                    }
                    rows.put(row);
                }
            }
            out.put(table, rows);
        }
        return out.toString();
    }

    /** Replaces this person's records with the file's. All or nothing: any problem rolls back. */
    static void restore(AppDatabase room, long userId, String json) throws JSONException {
        JSONObject in = new JSONObject(json);
        if (!"extrack".equals(in.optString("app")) || in.optInt("format") != 1) {
            throw new JSONException("Not an ExTrack backup");
        }
        JSONArray[] data = new JSONArray[TABLES.length];
        for (int i = 0; i < TABLES.length; i++) {
            data[i] = in.getJSONArray(TABLES[i]); // fail before anything is deleted
        }
        SupportSQLiteDatabase db = room.getOpenHelper().getWritableDatabase();
        Exception[] failure = new Exception[1];
        try {
            room.runInTransaction(() -> {
                try {
                    for (int i = TABLES.length - 1; i >= 0; i--) {
                        db.execSQL("DELETE FROM " + TABLES[i] + " WHERE userId = ?",
                                new Object[]{userId});
                    }
                    Map<Long, Long> categoryIds = new HashMap<>();
                    for (int i = 0; i < TABLES.length; i++) {
                        for (int r = 0; r < data[i].length(); r++) {
                            JSONObject row = data[i].getJSONObject(r);
                            ContentValues values = values(row);
                            values.remove("id");
                            values.put("userId", userId);
                            if (row.has("categoryId")) {
                                Long mapped = categoryIds.get(row.getLong("categoryId"));
                                if (mapped == null) {
                                    throw new JSONException("Missing category");
                                }
                                values.put("categoryId", mapped);
                            }
                            long id = db.insert(TABLES[i], SQLiteDatabase.CONFLICT_ABORT, values);
                            if (i == 0) {
                                categoryIds.put(row.getLong("id"), id);
                            }
                        }
                    }
                } catch (JSONException e) {
                    failure[0] = e;
                    throw new IllegalStateException(e);
                }
            });
        } catch (RuntimeException e) {
            throw new JSONException(failure[0] != null ? failure[0].getMessage() : e.toString());
        }
    }

    private static ContentValues values(JSONObject row) throws JSONException {
        ContentValues values = new ContentValues();
        for (Iterator<String> keys = row.keys(); keys.hasNext(); ) {
            String key = keys.next();
            // Column names come from a file, so only plain names are allowed into SQL.
            if (!key.matches("[A-Za-z]+")) {
                throw new JSONException("Bad column");
            }
            Object value = row.get(key);
            if (value instanceof Integer || value instanceof Long) {
                values.put(key, ((Number) value).longValue());
            } else if (value instanceof Number) {
                values.put(key, ((Number) value).doubleValue());
            } else {
                values.put(key, value.toString());
            }
        }
        return values;
    }
}
