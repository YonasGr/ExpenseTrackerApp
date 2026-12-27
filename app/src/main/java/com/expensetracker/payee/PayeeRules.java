package com.expensetracker.payee;

import android.content.Context;
import android.content.SharedPreferences;

import com.expensetracker.data.AppDatabase;
import com.expensetracker.data.Repository;
import com.expensetracker.data.entity.Category;
import com.expensetracker.data.entity.Transaction;

import java.util.Locale;
import java.util.Map;

/** Names the person saved, each with the category its payments belong in. */
public final class PayeeRules {

    private PayeeRules() {
    }

    static SharedPreferences prefs(Context context, long userId) {
        return context.getSharedPreferences("payees_" + userId, Context.MODE_PRIVATE);
    }

    /** The category saved for the longest name found in the text, or null. */
    public static String categoryFor(Context context, long userId, String type, String text) {
        if (text == null) {
            return null;
        }
        String haystack = text.toLowerCase(Locale.ROOT);
        String best = null;
        int length = 0;
        for (Map.Entry<String, ?> rule : prefs(context, userId).getAll().entrySet()) {
            String[] value = String.valueOf(rule.getValue()).split("\n", 2);
            String name = rule.getKey().toLowerCase(Locale.ROOT);
            if (value.length == 2 && value[0].equals(type) && name.length() > length
                    && haystack.contains(name)) {
                best = value[1];
                length = name.length();
            }
        }
        return best;
    }

    /** Files waiting imports that mention a saved name. Call off the main thread. */
    public static void apply(Context context, Repository repository, long userId) {
        AppDatabase db = AppDatabase.getInstance(context);
        for (Transaction t : repository.unsortedImports(userId)) {
            String name = categoryFor(context, userId, t.type, t.note);
            Category category = name == null ? null
                    : db.categoryDao().findByName(userId, t.type, name);
            if (category != null) {
                t.categoryId = category.id;
                repository.saveTransaction(t);
            }
        }
    }
}
