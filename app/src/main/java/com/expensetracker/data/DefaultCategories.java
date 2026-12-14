package com.expensetracker.data;

import com.expensetracker.data.entity.Category;
import com.expensetracker.data.model.EntryType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The categories every new account starts with (FR-4.1). */
public final class DefaultCategories {

    private static final String[][] EXPENSE = {
            {"Food", "#EF6C00"},
            {"Transport", "#1565C0"},
            {"Rent", "#6A1B9A"},
            {"Utilities", "#00838F"},
            {"Health", "#C62828"},
            {"Education", "#283593"},
            {"Other", "#757575"},
    };

    private static final String[][] INCOME = {
            {"Salary", "#2E7D32"},
            {"Allowance", "#558B2F"},
            {"Gift", "#AD1457"},
            {"Freelance", "#00695C"},
            {"Other", "#757575"},
    };

    private DefaultCategories() {
    }

    public static List<Category> forUser(long userId) {
        List<Category> categories = new ArrayList<>();
        add(categories, userId, EntryType.EXPENSE, EXPENSE);
        add(categories, userId, EntryType.INCOME, INCOME);
        return categories;
    }

    private static void add(List<Category> out, long userId, String type, String[][] rows) {
        for (String[] row : rows) {
            out.add(Category.create(
                    userId, row[0], type, row[1], row[0].toLowerCase(Locale.ROOT), true));
        }
    }
}
