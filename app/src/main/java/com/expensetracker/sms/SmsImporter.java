package com.expensetracker.sms;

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
        public long oldest = Long.MAX_VALUE;
        public long newest = 0;
        final java.util.Map<String, Integer> missCount = new java.util.LinkedHashMap<>();
        final java.util.Map<String, String> missSample = new java.util.HashMap<>();

        public String text() {
            StringBuilder t = new StringBuilder();
            t.append("Looked at ").append(scanned).append(" messages. Recognised ").append(recognized)
                    .append(": added ").append(added).append(", already added ").append(duplicates)
                    .append(", could not add ").append(failed).append(".");
            if (!error.isEmpty()) {
                t.append("\nReason: ").append(error);
            }
            if (newest > 0) {
                java.text.SimpleDateFormat day = new java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale.US);
                t.append("\n\nThese entries are dated ").append(day.format(new java.util.Date(oldest)))
                        .append(" to ").append(day.format(new java.util.Date(newest)))
                        .append(". On Transactions, use the month at the top to open those months.");
            }
            if (!missCount.isEmpty()) {
                t.append("\n\nMessages with an amount that I did not recognise, by sender (long numbers hidden):");
                int shown = 0;
                for (java.util.Map.Entry<String, Integer> e : missCount.entrySet()) {
                    if (shown++ == 8) {
                        break;
                    }
                    t.append("\n- ").append(e.getKey()).append(" (").append(e.getValue()).append("): ")
                            .append(missSample.get(e.getKey()));
                }
            }
            return t.toString();
        }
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
                    if (body != null && body.contains("ETB")) {
                        String from = String.valueOf(c.getString(0));
                        report.missCount.merge(from, 1, Integer::sum);
                        if (!report.missSample.containsKey(from)) {
                            String clean = body.replaceAll("\\d{6,}", "######").replaceAll("\\s+", " ");
                            report.missSample.put(from, clean.length() > 260 ? clean.substring(0, 260) + "..." : clean);
                        }
                    }
                    continue;
                }
                report.recognized++;
                long when = parsed.occurredAt != 0 ? parsed.occurredAt : c.getLong(2);
                report.oldest = Math.min(report.oldest, when);
                report.newest = Math.max(report.newest, when);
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
        SmsSyncPrefs.setLastSync(context, System.currentTimeMillis());
        SmsSyncPrefs.setReport(context, report.text());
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
