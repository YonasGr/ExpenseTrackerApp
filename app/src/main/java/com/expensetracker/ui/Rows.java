package com.expensetracker.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.expensetracker.R;

/** The one list row of the signed-in screens: name and note on the left, figures on the right. */
public final class Rows {

    private Rows() {
    }

    public static View add(ViewGroup parent, CharSequence title, @Nullable CharSequence sub,
            @Nullable CharSequence value, @Nullable Runnable onClick) {
        View row = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_line, parent, false);
        text(row, R.id.tv_title, title);
        text(row, R.id.tv_sub, sub);
        text(row, R.id.tv_value, value);
        if (onClick != null) {
            row.setOnClickListener(v -> onClick.run());
        } else {
            row.setClickable(false);
        }
        row.setTag("row");
        parent.addView(row);
        return row;
    }

    /** Squircle for money out, circle for money in. */
    public static void icon(View row, @Nullable String key, boolean income) {
        android.widget.ImageView view = row.findViewById(R.id.iv_icon);
        view.setVisibility(View.VISIBLE);
        view.setBackgroundResource(income ? R.drawable.lg_circle : R.drawable.lg_squircle);
        CategoryIcons.show(view, key);
    }

    /** Shapes each run of rows as one group: round outside, tight inside. */
    public static void seal(ViewGroup parent) {
        for (int i = 0; i < parent.getChildCount(); i++) {
            View row = parent.getChildAt(i);
            if (!"row".equals(row.getTag())) {
                continue;
            }
            boolean first = i == 0 || !"row".equals(parent.getChildAt(i - 1).getTag());
            boolean last = i == parent.getChildCount() - 1
                    || !"row".equals(parent.getChildAt(i + 1).getTag());
            row.setBackgroundResource(segment(first, last));
        }
    }

    public static int segment(boolean first, boolean last) {
        if (first) {
            return last ? R.drawable.lg_seg_single : R.drawable.lg_seg_top;
        }
        return last ? R.drawable.lg_seg_bottom : R.drawable.lg_seg_mid;
    }

    public static void bar(View row, double fraction, double marker, boolean attention) {
        PaceBarView bar = row.findViewById(R.id.bar);
        bar.setVisibility(View.VISIBLE);
        bar.set(fraction, marker, attention);
    }

    public static void color(View row, int textId, int colorRes) {
        ((TextView) row.findViewById(textId)).setTextColor(
                ContextCompat.getColor(row.getContext(), colorRes));
    }

    public static void section(ViewGroup parent, CharSequence title) {
        TextView heading = (TextView) LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_section, parent, false);
        heading.setText(title);
        androidx.core.view.ViewCompat.setAccessibilityHeading(heading, true);
        parent.addView(heading);
    }

    private static void text(View row, int id, @Nullable CharSequence value) {
        TextView view = row.findViewById(id);
        view.setText(value);
        view.setVisibility(value == null ? View.GONE : View.VISIBLE);
    }
}
