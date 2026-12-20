package com.expensetracker.notifications;

import android.Manifest;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.R;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.Motion;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.util.Calendar;
import java.util.Locale;

/** Notification center for budget alerts, recurring entry updates, and daily logging reminders. */
public class NotificationSettingsActivity extends BaseActivity {

    private long userId;
    private View permissionCard;
    private MaterialButton allowButton;
    private MaterialSwitch budgetSwitch;
    private MaterialSwitch recurringSwitch;
    private MaterialSwitch dailySwitch;
    private View dailyTimeRow;
    private TextView dailyTimeView;
    private MaterialButton testButton;
    private boolean updating;

    private final ActivityResultLauncher<String> permissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            granted -> refreshState());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_notifications);
        setUpToolbar(R.string.notifications_title, true);

        userId = ExpensetrackerApp.from(this).getSessionManager().getUserId();
        permissionCard = findViewById(R.id.card_permission);
        allowButton = findViewById(R.id.btn_allow_notifications);
        budgetSwitch = findViewById(R.id.switch_budget_alerts);
        recurringSwitch = findViewById(R.id.switch_recurring_alerts);
        dailySwitch = findViewById(R.id.switch_daily_reminder);
        dailyTimeRow = findViewById(R.id.row_daily_time);
        dailyTimeView = findViewById(R.id.tv_daily_time);
        testButton = findViewById(R.id.btn_test_notification);

        allowButton.setOnClickListener(v -> requestOrOpenSettings());
        findViewById(R.id.row_budget_alerts).setOnClickListener(v -> budgetSwitch.toggle());
        findViewById(R.id.row_recurring_alerts).setOnClickListener(v -> recurringSwitch.toggle());
        findViewById(R.id.row_daily_reminder).setOnClickListener(v -> dailySwitch.toggle());

        budgetSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (updating) {
                return;
            }
            Motion.tapHaptic(buttonView);
            NotificationPrefs.setBudgetAlertsEnabled(this, userId, isChecked);
        });

        recurringSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (updating) {
                return;
            }
            Motion.tapHaptic(buttonView);
            NotificationPrefs.setRecurringAlertsEnabled(this, userId, isChecked);
        });

        dailySwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (updating) {
                return;
            }
            Motion.tapHaptic(buttonView);
            if (isChecked && !NotificationPermissionHelper.hasPermission(this)) {
                setSwitchSilently(dailySwitch, false);
                requestOrOpenSettings();
                return;
            }
            NotificationPrefs.setDailyReminderEnabled(this, userId, isChecked);
            if (isChecked) {
                DailyReminderScheduler.schedule(this,
                        NotificationPrefs.getDailyHour(this, userId),
                        NotificationPrefs.getDailyMinute(this, userId));
            } else {
                DailyReminderScheduler.cancel(this);
            }
            dailyTimeRow.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });

        dailyTimeRow.setOnClickListener(v -> pickDailyTime());
        Motion.attachTactilePress(testButton);
        testButton.setOnClickListener(v -> {
            Motion.tapHaptic(v);
            if (!NotificationPermissionHelper.hasPermission(this)) {
                requestOrOpenSettings();
                return;
            }
            AppNotifier.sendTestNotification(this);
            Toast.makeText(this, R.string.notifications_test_sent, Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshState();
    }

    private void refreshState() {
        boolean granted = NotificationPermissionHelper.hasPermission(this);
        permissionCard.setVisibility(granted ? View.GONE : View.VISIBLE);
        if (!granted) {
            allowButton.setText(NotificationPermissionHelper.needsRuntimePrompt(this)
                    ? R.string.notifications_allow
                    : R.string.notifications_open_settings);
        }

        updating = true;
        budgetSwitch.setChecked(NotificationPrefs.isBudgetAlertsEnabled(this, userId));
        recurringSwitch.setChecked(NotificationPrefs.isRecurringAlertsEnabled(this, userId));
        boolean daily = NotificationPrefs.isDailyReminderEnabled(this, userId) && granted;
        dailySwitch.setChecked(daily);
        updating = false;

        dailyTimeRow.setVisibility(daily ? View.VISIBLE : View.GONE);
        dailyTimeView.setText(formatTime(
                NotificationPrefs.getDailyHour(this, userId),
                NotificationPrefs.getDailyMinute(this, userId)));
        testButton.setEnabled(granted);
    }

    private void requestOrOpenSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && NotificationPermissionHelper.needsRuntimePrompt(this)) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            return;
        }
        Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        startActivity(intent);
    }

    private void pickDailyTime() {
        int hour = NotificationPrefs.getDailyHour(this, userId);
        int minute = NotificationPrefs.getDailyMinute(this, userId);
        boolean is24Hour = DateFormat.is24HourFormat(this);
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(is24Hour ? TimeFormat.CLOCK_24H : TimeFormat.CLOCK_12H)
                .setHour(hour)
                .setMinute(minute)
                .setTitleText(R.string.notifications_daily_time_label)
                .build();
        picker.addOnPositiveButtonClickListener(v -> {
            int newHour = picker.getHour();
            int newMinute = picker.getMinute();
            NotificationPrefs.setDailyTime(this, userId, newHour, newMinute);
            DailyReminderScheduler.schedule(this, newHour, newMinute);
            dailyTimeView.setText(formatTime(newHour, newMinute));
            Motion.confirmHaptic(dailyTimeRow);
        });
        picker.show(getSupportFragmentManager(), "daily_reminder_time");
    }

    private String formatTime(int hour, int minute) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, minute);
        if (DateFormat.is24HourFormat(this)) {
            return String.format(Locale.getDefault(), "%02d:%02d", hour, minute);
        }
        return DateFormat.getTimeFormat(this).format(cal.getTime());
    }

    private void setSwitchSilently(MaterialSwitch sw, boolean checked) {
        updating = true;
        sw.setChecked(checked);
        updating = false;
    }
}
