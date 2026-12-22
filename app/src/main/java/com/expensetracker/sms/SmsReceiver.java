package com.expensetracker.sms;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Telephony;
import android.telephony.SmsMessage;

import com.expensetracker.ExpensetrackerApp;

/** Adds a bank or wallet text to the signed-in person's entries the moment it arrives. */
public final class SmsReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction())
                || !SmsSyncPrefs.isEnabled(context)) {
            return;
        }
        SmsMessage[] parts = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        if (parts == null || parts.length == 0) {
            return;
        }
        StringBuilder body = new StringBuilder();
        for (SmsMessage part : parts) {
            body.append(part.getMessageBody());
        }
        String sender = parts[0].getOriginatingAddress();
        long received = parts[0].getTimestampMillis();
        ExpensetrackerApp app = (ExpensetrackerApp) context.getApplicationContext();
        PendingResult pending = goAsync();
        app.getIoExecutor().execute(() -> {
            try {
                SmsParser.Parsed parsed = SmsParser.parse(sender, body.toString());
                String when = new java.text.SimpleDateFormat("d MMM HH:mm", java.util.Locale.US)
                        .format(new java.util.Date());
                String note;
                if (parsed == null) {
                    note = "not a transaction I recognise";
                } else if (!app.getSessionManager().isSignedIn()) {
                    note = "nobody is signed in";
                } else {
                    int result = app.getRepository().importSms(
                            app.getSessionManager().getUserId(), parsed, received);
                    note = result == com.expensetracker.data.Repository.SMS_ADDED ? "added"
                            : result == com.expensetracker.data.Repository.SMS_DUPLICATE ? "already added"
                            : "failed: " + com.expensetracker.data.Repository.lastSmsError;
                }
                SmsSyncPrefs.setReport(context, "Live message at " + when + " from " + sender + ": " + note);
            } finally {
                pending.finish();
            }
        });
    }
}
