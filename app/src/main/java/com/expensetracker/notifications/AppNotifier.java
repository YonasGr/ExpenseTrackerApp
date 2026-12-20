package com.expensetracker.notifications;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.expensetracker.R;
import com.expensetracker.budget.BudgetActivity;
import com.expensetracker.planning.RecurringActivity;
import com.expensetracker.transaction.TransactionFormActivity;
import com.expensetracker.ui.MoneyFormatter;

/**
 * Dispatches privacy-safe local notifications with deep-links into the relevant screen.
 */
public final class AppNotifier {

    private static final int ID_BUDGET_BASE = 2000;
    private static final int ID_DAILY = 3001;
    private static final int ID_RECURRING = 4001;
    private static final int ID_TEST = 9001;

    private AppNotifier() {
    }

    @SuppressLint("MissingPermission")
    public static void notifyBudgetWarning(@NonNull Context context,
            long userId,
            long categoryId,
            @NonNull String monthKey,
            @NonNull String categoryName,
            double spent,
            double limit,
            int percent,
            boolean over) {
        if (!NotificationPermissionHelper.hasPermission(context)
                || !NotificationPrefs.isBudgetAlertsEnabled(context, userId)) {
            return;
        }
        String token = monthKey + ":" + categoryId + ":" + (over ? "over" : "warn");
        if (!NotificationPrefs.shouldNotifyBudget(context, userId, token)) {
            return;
        }
        NotificationPrefs.markBudgetNotified(context, userId, token);

        String title = over
                ? context.getString(R.string.notif_budget_over_title, categoryName)
                : context.getString(R.string.notif_budget_warn_title, categoryName, percent);
        String body = over
                ? context.getString(R.string.notif_budget_over_body,
                        MoneyFormatter.format(spent), MoneyFormatter.format(limit))
                : context.getString(R.string.notif_budget_warn_body,
                        MoneyFormatter.format(Math.max(0d, limit - spent)),
                        MoneyFormatter.format(limit));

        PendingIntent tapIntent = PendingIntent.getActivity(
                context,
                ID_BUDGET_BASE + (int) (categoryId % 500),
                new Intent(context, BudgetActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification notification = baseBuilder(context, NotificationChannels.CHANNEL_BUDGET)
                .setContentTitle(title)
                .setContentText(body)
                .setContentIntent(tapIntent)
                .build();
        NotificationManagerCompat.from(context)
                .notify(ID_BUDGET_BASE + (int) (categoryId % 500), notification);
    }

    @SuppressLint("MissingPermission")
    public static void notifyRecurringPosted(@NonNull Context context, long userId, int count) {
        if (count <= 0 || !NotificationPermissionHelper.hasPermission(context)
                || !NotificationPrefs.isRecurringAlertsEnabled(context, userId)) {
            return;
        }
        PendingIntent tapIntent = PendingIntent.getActivity(
                context,
                ID_RECURRING,
                new Intent(context, RecurringActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String body = context.getResources().getQuantityString(
                R.plurals.notif_recurring_body, count, count);
        Notification notification = baseBuilder(context, NotificationChannels.CHANNEL_RECURRING)
                .setContentTitle(context.getString(R.string.notif_recurring_title))
                .setContentText(body)
                .setContentIntent(tapIntent)
                .build();
        NotificationManagerCompat.from(context).notify(ID_RECURRING, notification);
    }

    @SuppressLint("MissingPermission")
    public static void notifyDailyReminder(@NonNull Context context) {
        if (!NotificationPermissionHelper.hasPermission(context)) {
            return;
        }
        PendingIntent tapIntent = PendingIntent.getActivity(
                context,
                ID_DAILY,
                new Intent(context, TransactionFormActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification notification = baseBuilder(context, NotificationChannels.CHANNEL_DAILY)
                .setContentTitle(context.getString(R.string.notif_daily_title))
                .setContentText(context.getString(R.string.notif_daily_body))
                .setContentIntent(tapIntent)
                .build();
        NotificationManagerCompat.from(context).notify(ID_DAILY, notification);
    }

    @SuppressLint("MissingPermission")
    public static void sendTestNotification(@NonNull Context context) {
        if (!NotificationPermissionHelper.hasPermission(context)) {
            return;
        }
        PendingIntent tapIntent = PendingIntent.getActivity(
                context,
                ID_TEST,
                new Intent(context, NotificationSettingsActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification notification = baseBuilder(context, NotificationChannels.CHANNEL_DAILY)
                .setContentTitle(context.getString(R.string.notif_daily_title))
                .setContentText(context.getString(R.string.notif_daily_body))
                .setContentIntent(tapIntent)
                .build();
        NotificationManagerCompat.from(context).notify(ID_TEST, notification);
    }

    private static NotificationCompat.Builder baseBuilder(
            @NonNull Context context, @NonNull String channelId) {
        Notification publicVersion = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_extrack_mark_monochrome)
                .setContentTitle(context.getString(R.string.app_name))
                .setContentText(context.getString(R.string.notif_private_summary))
                .build();

        return new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_extrack_mark_monochrome)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(publicVersion);
    }
}
