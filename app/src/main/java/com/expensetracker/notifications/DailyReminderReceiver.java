package com.expensetracker.notifications;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.expensetracker.ExpensetrackerApp;

/** Receives daily reminder alarms and dispatches the local logging reminder if enabled. */
public class DailyReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        ExpensetrackerApp app = ExpensetrackerApp.from(context);
        if (!app.getSessionManager().isSignedIn()) {
            return;
        }
        long userId = app.getSessionManager().getUserId();
        if (NotificationPrefs.isDailyReminderEnabled(context, userId)) {
            AppNotifier.notifyDailyReminder(context);
        }
    }
}
