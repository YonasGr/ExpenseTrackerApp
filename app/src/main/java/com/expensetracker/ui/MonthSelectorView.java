package com.expensetracker.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.expensetracker.R;

/** Previous / month label / next control used by every month-based screen (FR-5.2). */
public class MonthSelectorView extends LinearLayout {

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
        findViewById(R.id.btn_prev_month).setOnClickListener(v -> change(month.previous()));
        findViewById(R.id.btn_next_month).setOnClickListener(v -> change(month.next()));
        label.setText(month.label());
    }

    public void setMonth(MonthPeriod month) {
        this.month = month;
        label.setText(month.label());
    }

    public void setOnMonthChangeListener(@Nullable OnMonthChangeListener listener) {
        this.listener = listener;
    }

    private void change(MonthPeriod newMonth) {
        setMonth(newMonth);
        if (listener != null) {
            listener.onMonthChange(newMonth);
        }
    }
}
