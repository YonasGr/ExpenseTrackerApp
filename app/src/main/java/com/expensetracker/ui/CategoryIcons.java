package com.expensetracker.ui;

import android.widget.ImageView;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;

import com.expensetracker.R;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The icons a category can have, by the key stored in {@code categories.iconKey}. Every icon is
 * drawn in the same neutral color, so color stays free for amounts and budget warnings.
 */
public final class CategoryIcons {

    private static final Map<String, Integer> ICONS = new LinkedHashMap<>();

    static {
        ICONS.put("", R.drawable.ic_cat_custom);
        ICONS.put("food", R.drawable.ic_cat_food);
        ICONS.put("shopping", R.drawable.ic_cat_shopping);
        ICONS.put("coffee", R.drawable.ic_cat_coffee);
        ICONS.put("transport", R.drawable.ic_cat_transport);
        ICONS.put("car", R.drawable.ic_cat_car);
        ICONS.put("travel", R.drawable.ic_cat_travel);
        ICONS.put("rent", R.drawable.ic_cat_rent);
        ICONS.put("utilities", R.drawable.ic_cat_utilities);
        ICONS.put("internet", R.drawable.ic_cat_internet);
        ICONS.put("phone", R.drawable.ic_cat_phone);
        ICONS.put("repairs", R.drawable.ic_cat_repairs);
        ICONS.put("health", R.drawable.ic_cat_health);
        ICONS.put("fitness", R.drawable.ic_cat_fitness);
        ICONS.put("education", R.drawable.ic_cat_education);
        ICONS.put("fun", R.drawable.ic_cat_fun);
        ICONS.put("gift", R.drawable.ic_cat_gift);
        ICONS.put("salary", R.drawable.ic_extrack_income);
        ICONS.put("allowance", R.drawable.ic_cat_allowance);
        ICONS.put("freelance", R.drawable.ic_cat_freelance);
        ICONS.put("invest", R.drawable.ic_cat_invest);
        ICONS.put("other", R.drawable.ic_cat_other);
    }

    private CategoryIcons() {
    }

    /** Every key that can be chosen, in display order; the first is the plain label icon. */
    public static List<String> keys() {
        return new ArrayList<>(ICONS.keySet());
    }

    /** The icon for a stored key; an empty or unknown key gives the plain label icon. */
    @DrawableRes
    public static int forKey(@Nullable String key) {
        Integer icon = ICONS.get(key);
        return icon == null ? R.drawable.ic_cat_custom : icon;
    }

    public static void show(ImageView view, @Nullable String key) {
        view.setImageResource(forKey(key));
    }
}
