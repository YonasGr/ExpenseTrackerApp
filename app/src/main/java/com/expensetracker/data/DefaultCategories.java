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
            {"Groceries", "#F9A825", "shopping"},
            {"Coffee and tea", "#6D4C41", "coffee"},
            {"Shopping", "#D81B60", "shopping"},
            {"Mobile and data", "#0277BD", "phone"},
            {"Internet", "#0097A7", "internet"},
            {"Fuel and car", "#455A64", "car"},
            {"Family support", "#8E24AA", "gift"},
            {"Entertainment", "#5E35B1", "fun"},
            {"Fitness", "#00897B", "fitness"},
            {"Travel", "#3949AB", "travel"},
            {"Home repairs", "#795548", "repairs"},
            {"Savings and equb", "#2E7D32", "invest"},
            {"Debt payment", "#B71C1C", "other"},
            {"Charity and tithe", "#AD1457", "gift"},
            {"Other", "#757575"},
    };

    private static final String[][] INCOME = {
            {"Salary", "#2E7D32"},
            {"Allowance", "#558B2F"},
            {"Gift", "#AD1457"},
            {"Freelance", "#00695C"},
            {"Side hustle", "#00838F", "freelance"},
            {"Business", "#EF6C00", "invest"},
            {"Sales", "#F9A825", "shopping"},
            {"Commission", "#1565C0", "salary"},
            {"Bonus", "#6A1B9A", "salary"},
            {"Remittance", "#8E24AA", "gift"},
            {"Investments", "#33691E", "invest"},
            {"Rental income", "#5D4037", "rent"},
            {"Other", "#757575"},
    };

    private DefaultCategories() {
    }

    public static List<Category> forUser(long userId) {
        List<Category> categories = new ArrayList<>();
        add(categories, userId, EntryType.EXPENSE, EXPENSE);
        add(categories, userId, EntryType.INCOME, INCOME);
                java.util.Set<String> have = new java.util.HashSet<>();
        for (Category c : categories) {
            have.add(c.type + c.name);
        }
        for (String type : new String[]{"EXPENSE", "INCOME"}) {
            String[][] families = "INCOME".equals(type)
                    ? CategoryFamilies.INCOME : CategoryFamilies.EXPENSE;
            for (int i = 0; i < families.length; i++) {
                for (String name : families[i][2].split(",")) {
                    if (have.add(type + name)) {
                        categories.add(Category.create(userId, name, type,
                                CategoryFamilies.COLORS[i], families[i][1], true));
                    }
                }
            }
        }
        return categories;
    }

    private static void add(List<Category> out, long userId, String type, String[][] rows) {
        for (String[] row : rows) {
            out.add(Category.create(
                    userId, row[0], type, row[1], row.length > 2 ? row[2] : row[0].toLowerCase(Locale.ROOT), true));
        }
    }
}
