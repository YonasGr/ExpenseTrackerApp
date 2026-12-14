package com.expensetracker.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.database.Cursor;

import androidx.room.testing.MigrationTestHelper;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Updating the app must never lose records (T-66). The helper also validates the new schema. */
@RunWith(AndroidJUnit4.class)
public class MigrationTest {

    private static final String DB_NAME = "migration-test";

    @Rule
    public MigrationTestHelper helper = new MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(), AppDatabase.class);

    @Test
    public void version1To2KeepsEveryRowAndGivesBuiltInCategoriesTheirIcon() throws Exception {
        SupportSQLiteDatabase old = helper.createDatabase(DB_NAME, 1);
        old.execSQL("INSERT INTO users VALUES (1, 'Abel', 'a@b.et', 'salt', 'hash', 5)");
        old.execSQL("INSERT INTO categories (id, userId, name, type, colorHex, isDefault) VALUES "
                + "(1, 1, 'Food', 'EXPENSE', '#111111', 1), "
                + "(2, 1, 'Gym', 'EXPENSE', '#222222', 0)");
        old.execSQL("INSERT INTO transactions (id, userId, categoryId, type, amount, date, note, "
                + "createdAt) VALUES (7, 1, 1, 'EXPENSE', 12.5, 1000, 'Lunch', 5)");
        old.execSQL("INSERT INTO budgets (id, userId, categoryId, yearMonth, limitAmount) "
                + "VALUES (3, 1, 1, '2026-12', 300)");
        old.close();

        SupportSQLiteDatabase db = helper.runMigrationsAndValidate(
                DB_NAME, 2, true, Migrations.FROM_1_TO_2);

        assertEquals("food", text(db, "SELECT iconKey FROM categories WHERE id = 1"));
        assertEquals("", text(db, "SELECT iconKey FROM categories WHERE id = 2"));
        assertEquals("Lunch", text(db, "SELECT note FROM transactions WHERE id = 7"));
        assertEquals("300", text(db, "SELECT limitAmount FROM budgets WHERE id = 3"));
        assertEquals("0", text(db, "SELECT COUNT(*) FROM recurring_rules"));
        assertEquals("0", text(db, "SELECT COUNT(*) FROM goals"));
    }

    private static String text(SupportSQLiteDatabase db, String sql) {
        try (Cursor cursor = db.query(sql)) {
            assertTrue(cursor.moveToFirst());
            return cursor.getString(0);
        }
    }
}
