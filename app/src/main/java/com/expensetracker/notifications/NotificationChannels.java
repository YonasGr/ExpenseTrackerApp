package com.expensetracker.notifications;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;

import androidx.annotation.NonNull;

import com.expensetracker.R;

/** Registers the app's three notification channels on Android 8.0+ (API 26+). */
public final class NotificationChannels {

    public static final String CHANNEL_BUDGET = "budget_alerts";
    public static final String CHANNEL_DAILY = "daily_reminders";
    public static final String CHANNEL_RECURRING = "recurring_due";

    private NotificationChannels() {
    }

    public static void register(@NonNull Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) {
            return;
        }

        NotificationChannel budget = new NotificationChannel(
                CHANNEL_BUDGET,
                context.getString(R.string.channel_budget_name),
                NotificationManager.IMPORTANCE_DEFAULT);
        budget.setDescription(context.getString(R.string.channel_budget_desc));

        NotificationChannel daily = new NotificationChannel(
                CHANNEL_DAILY,
                context.getString(R.string.channel_daily_name),
                NotificationManager.IMPORTANCE_DEFAULT);
        daily.setDescription(context.getString(R.string.channel_daily_desc));

        NotificationChannel recurring = new NotificationChannel(
                CHANNEL_RECURRING,
                context.getString(R.string.channel_recurring_name),
                NotificationManager.IMPORTANCE_DEFAULT);
        recurring.setDescription(context.getString(R.string.channel_recurring_desc));

        manager.createNotificationChannel(budget);
        manager.createNotificationChannel(daily);
        manager.createNotificationChannel(recurring);
    }
}
