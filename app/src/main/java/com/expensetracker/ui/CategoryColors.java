package com.expensetracker.ui;

import androidx.annotation.ColorRes;
import androidx.annotation.Nullable;

import com.expensetracker.R;

import java.util.Locale;

/** A category always gets the same colour: fixed for the built-in ones, by name otherwise. */
public final class CategoryColors {
    private static final int[] EXTRA = {R.color.cat_1, R.color.cat_2, R.color.cat_3, R.color.cat_4};

    private CategoryColors() {
    }

    @ColorRes
    public static int of(@Nullable String name) {
        String key = name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
        switch (key) {
            case "food":
                return R.color.cat_food;
            case "groceries":
                return R.color.cat_groceries;
            case "transport":
                return R.color.cat_transport;
            case "utilities":
                return R.color.cat_utilities;
            case "phone":
                return R.color.cat_phone;
            case "other":
            case "":
                return R.color.cat_other;
            default:
                return EXTRA[Math.floorMod(key.hashCode(), EXTRA.length)];
        }
    }
}
