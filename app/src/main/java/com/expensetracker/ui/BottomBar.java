package com.expensetracker.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.IdRes;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.TextViewCompat;

import com.expensetracker.R;

/** Flat 72dp bar: Home, Activity, add, Budget, Reports. */
public class BottomBar extends LinearLayout {
    public interface OnPick {
        void pick(@IdRes int id);
    }

    private static final int[] IDS = {R.id.nav_dashboard, R.id.nav_transactions, 0,
            R.id.nav_budget, R.id.nav_reports};
    private static final int[] LABELS = {R.string.nav_home, R.string.nav_activity, 0,
            R.string.nav_budget, R.string.nav_reports};

    private static final int[] ICONS = {R.drawable.ic_extrack_nav_dashboard,
            R.drawable.ic_extrack_nav_transactions, 0, R.drawable.ic_extrack_nav_budget,
            R.drawable.ic_extrack_nav_reports};

    public BottomBar(Context context, @IdRes int selected, OnPick pick, View.OnClickListener add) {
        super(context);
        setOrientation(VERTICAL);
        setBackgroundColor(Ink.color(context, R.color.surface));
        View rule = new View(context);
        rule.setBackgroundColor(Ink.color(context, R.color.line));
        addView(rule, LayoutParams.MATCH_PARENT, Math.round(Ink.dp(context, 1)));
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(Math.round(Ink.dp(context, 72)));
        addView(row, LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        for (int i = 0; i < IDS.length; i++) {
            View child;
            if (IDS[i] == 0) {
                FrameLayout slot = new FrameLayout(context);
                ImageButton button = new ImageButton(context);
                button.setId(R.id.btn_add_transaction);
                button.setBackgroundResource(R.drawable.bg_nav_add);
                button.setImageResource(R.drawable.ic_add);
                button.setColorFilter(Ink.color(context, R.color.lime));
                button.setContentDescription(context.getString(R.string.cd_add_transaction));
                button.setOnClickListener(add);
                int size = Math.round(Ink.dp(context, 56));
                slot.addView(button, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
                child = slot;
            } else {
                int id = IDS[i];
                TextView item = new TextView(context);
                item.setId(id);
                item.setText(LABELS[i]);
                item.setGravity(Gravity.CENTER);
                item.setMaxLines(1);
                item.setCompoundDrawablesRelativeWithIntrinsicBounds(0, ICONS[i], 0, 0);
                item.setCompoundDrawablePadding(Math.round(Ink.dp(context, 4)));
                item.setMinHeight(Math.round(Ink.dp(context, 48)));
                TextViewCompat.setTextAppearance(item, R.style.TextAppearance_ExpenseTracker_NavLabel);
                TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(item, 9, 16, 1,
                        android.util.TypedValue.COMPLEX_UNIT_SP);
                item.setTextColor(Ink.color(context,
                        id == selected ? R.color.primary : R.color.on_surface_variant));
                item.setSelected(id == selected);
                item.setBackgroundResource(R.drawable.bg_circle_button);
                item.setOnClickListener(v -> {
                    if (id != selected) {
                        pick.pick(id);
                    }
                });
                child = item;
            }
            row.addView(child, new LayoutParams(0, Math.round(Ink.dp(context, 60)), 1));
        }
        ViewCompat.setOnApplyWindowInsetsListener(this, (v, insets) -> {
            v.setPadding(0, 0, 0,
                    insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom);
            return insets;
        });
    }
}
