package com.expensetracker.sms;

import com.expensetracker.R;
import android.content.Context;
import android.database.Cursor;
import android.provider.Telephony;

import com.expensetracker.data.Repository;

/** Reads the messages already on the phone, and says plainly what it found. */
public final class SmsImporter {

    private static final long YEAR_MS = 365L * 24 * 60 * 60 * 1000;

    /** What one import did. */
    public static final class Report {
        public int scanned;
        public int recognized;
        public int added;
        public int duplicates;
        public int failed;
        public String error = "";
    }

    /** The one line shown after an import. */
    public static String summary(Context context, Report report) {
        if (report.failed > 0) {
            return context.getString(R.string.sms_sync_failed, report.added, report.failed);
        }
        if (!report.error.isEmpty()) {
            return context.getString(R.string.sms_sync_read_failed);
        }
        return context.getString(R.string.sms_sync_done, report.added);
    }

    private SmsImporter() {
    }

    /** Last 12 months. Call off the main thread. */
    public static Report importPast(Context context, Repository repo, long userId) {
        return importSince(context, repo, userId, System.currentTimeMillis() - YEAR_MS);
    }

    public static Report importSince(Context context, Repository repo, long userId, long since) {
        Report report = new Report();
        String[] columns = {Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE};
        try (Cursor c = context.getContentResolver().query(Telephony.Sms.Inbox.CONTENT_URI, columns,
                Telephony.Sms.DATE + " >= " + since, null, Telephony.Sms.DATE + " ASC")) {
            if (c == null) {
                report.error = "Android would not let ExTrack read the message inbox.";
                return report;
            }
            while (c.moveToNext()) {
                report.scanned++;
                String body = c.getString(1);
                SmsParser.Parsed parsed = SmsParser.parse(c.getString(0), body);
                if (parsed == null) {
                    continue;
                }
                report.recognized++;
                int result = repo.importSms(userId, parsed, c.getLong(2));
                if (result == Repository.SMS_ADDED) {
                    report.added++;
                } else if (result == Repository.SMS_DUPLICATE) {
                    report.duplicates++;
                } else {
                    report.failed++;
                    report.error = Repository.lastSmsError;
                }
            }
        } catch (RuntimeException e) {
            report.error = e.toString();
        }
        if (report.error.isEmpty() && report.failed == 0) {
            SmsSyncPrefs.setLastSync(context, System.currentTimeMillis());
        }
        com.expensetracker.payee.PayeeRules.apply(context, repo, userId);
        return report;
    }

    /** Safety net for phones that stop background receivers: catches up whenever the app opens. */
    public static void catchUp(Context context, Repository repo, long userId) {
        if (!SmsSyncPrefs.isEnabled(context)
                || context.checkSelfPermission(android.Manifest.permission.READ_SMS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return;
        }
        long since = Math.max(SmsSyncPrefs.lastSync(context) - 24L * 60 * 60 * 1000,
                System.currentTimeMillis() - YEAR_MS);
        importSince(context, repo, userId, since);
    }
}
