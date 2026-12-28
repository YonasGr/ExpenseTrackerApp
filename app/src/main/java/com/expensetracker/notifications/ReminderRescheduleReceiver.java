package com.expensetracker.notifications;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.expensetracker.ExpensetrackerApp;

/** Restores the user's daily reminder after boot or a system clock change. */
public final class ReminderRescheduleReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        ExpensetrackerApp app = ExpensetrackerApp.from(context);
        if (!app.getSessionManager().isSignedIn()) {
            return;
        }
        long userId = app.getSessionManager().getUserId();
        if (NotificationPrefs.isDailyReminderEnabled(context, userId)
                && NotificationPermissionHelper.hasPermission(context)) {
            DailyReminderScheduler.schedule(context,
                    NotificationPrefs.getDailyHour(context, userId),
                    NotificationPrefs.getDailyMinute(context, userId));
        }
    }
}
