package com.expensetracker.ui;

import android.content.res.ColorStateList;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;
import androidx.core.graphics.ColorUtils;

import com.expensetracker.R;

import java.util.Locale;

/**
 * Picks an icon for a category and shows it on a pale tile of the category's own color. Icons are
 * matched by name, so custom or renamed categories get a neutral label icon.
 */
public final class CategoryIcons {

    /** Opacity of the tile behind the icon, out of 255. */
    private static final int TILE_ALPHA = 0x2E;

    private CategoryIcons() {
    }

    public static void show(ImageView view, String name, String colorHex) {
        int color = Colors.parse(colorHex);
        view.setImageResource(forName(name));
        view.setImageTintList(ColorStateList.valueOf(color));
        view.setBackgroundTintList(
                ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, TILE_ALPHA)));
    }

    @DrawableRes
    private static int forName(String name) {
        switch (name == null ? "" : name.toLowerCase(Locale.ROOT)) {
            case "food":
                return R.drawable.ic_cat_food;
            case "transport":
                return R.drawable.ic_cat_transport;
            case "rent":
                return R.drawable.ic_cat_rent;
            case "utilities":
                return R.drawable.ic_cat_utilities;
            case "health":
                return R.drawable.ic_cat_health;
            case "education":
                return R.drawable.ic_cat_education;
            case "salary":
                return R.drawable.ic_nav_budget;
            case "allowance":
                return R.drawable.ic_cat_allowance;
            case "gift":
                return R.drawable.ic_cat_gift;
            case "freelance":
                return R.drawable.ic_cat_freelance;
            case "other":
                return R.drawable.ic_cat_other;
            default:
                return R.drawable.ic_cat_custom;
        }
    }
}
