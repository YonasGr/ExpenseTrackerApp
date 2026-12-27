package com.expensetracker.ui;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.expensetracker.auth.SessionManager;

/** App-wide selected month, persisted separately for each signed-in account. */
public final class MonthSelection {

    private static final String PREFS_NAME = "month_selection";
    private static final String KEY_PREFIX = "user_";

    private final SharedPreferences preferences;
    private final SessionManager session;
    private final MutableLiveData<MonthPeriod> month;

    public MonthSelection(Context context, SessionManager session) {
        preferences = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.session = session;
        month = new MutableLiveData<>(readForCurrentUser());
    }

    public LiveData<MonthPeriod> getMonth() {
        return month;
    }

    public MonthPeriod getSelectedMonth() {
        return month.getValue();
    }

    public void select(MonthPeriod selected) {
        if (selected == null || selected.equals(month.getValue())) {
            return;
        }
        preferences.edit().putString(keyForCurrentUser(), selected.yearMonth()).apply();
        month.setValue(selected);
    }

    private MonthPeriod readForCurrentUser() {
        String stored = preferences.getString(keyForCurrentUser(), null);
        if (stored == null || stored.length() != 7 || stored.charAt(4) != '-') {
            return MonthPeriod.current();
        }
        try {
            return MonthPeriod.of(Integer.parseInt(stored.substring(0, 4)),
                    Integer.parseInt(stored.substring(5, 7)));
        } catch (IllegalArgumentException ignored) {
            return MonthPeriod.current();
        }
    }

    private String keyForCurrentUser() {
        return KEY_PREFIX + session.getUserId();
    }
}
