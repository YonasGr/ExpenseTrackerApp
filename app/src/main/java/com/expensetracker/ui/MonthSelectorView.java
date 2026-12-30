package com.expensetracker.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.expensetracker.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

/** The "December ▾" pill; tapping it lists months. android:tag="light" for a white header. */
public class MonthSelectorView extends LinearLayout {
    private static final int PAST_MONTHS = 36;

    public interface OnMonthChangeListener {
        void onMonthChange(MonthPeriod month);
    }

    private final TextView label;
    private MonthPeriod month = MonthPeriod.current();
    @Nullable
    private OnMonthChangeListener listener;

    public MonthSelectorView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        LayoutInflater.from(context).inflate(R.layout.view_month_selector, this, true);
        label = findViewById(R.id.tv_month);
        boolean light = "light".equals(getTag());
        setBackgroundResource(light ? R.drawable.bg_pill : R.drawable.bg_chip_green);
        label.setTextColor(Ink.color(context, light ? R.color.on_surface : R.color.on_green));
        label.setOnClickListener(v -> choose());
        show();
    }

    public void setMonth(MonthPeriod month) {
        this.month = month;
        show();
    }

    public void setOnMonthChangeListener(@Nullable OnMonthChangeListener listener) {
        this.listener = listener;
    }

    /** Opens the month list; also used by the calendar button on Activity. */
    public void choose() {
        List<MonthPeriod> months = new ArrayList<>();
        MonthPeriod m = MonthPeriod.current().next();
        for (int i = 0; i <= PAST_MONTHS; i++) {
            months.add(m);
            m = m.previous();
        }
        CharSequence[] names = new CharSequence[months.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = months.get(i).label();
        }
        new MaterialAlertDialogBuilder(getContext())
                .setSingleChoiceItems(names, months.indexOf(this.month), (dialog, which) -> {
                    setMonth(months.get(which));
                    if (listener != null) {
                        listener.onMonthChange(month);
                    }
                    dialog.dismiss();
                })
                .show();
    }

    private void show() {
        boolean thisYear = month.label().endsWith(
                String.valueOf(java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)));
        label.setText((thisYear ? month.monthName() : month.label()) + " ▾");
    }
}
