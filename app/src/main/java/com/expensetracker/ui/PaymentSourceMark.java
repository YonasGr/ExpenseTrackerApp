package com.expensetracker.ui;

import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.expensetracker.R;
import com.expensetracker.data.entity.Transaction;

import java.util.Locale;

/** Compact source mark for imported entries; manual entries have no inferred payment provider. */
public final class PaymentSourceMark {

    private PaymentSourceMark() {
    }

    public static void bind(TextView mark, @Nullable String smsRef) {
        String source = sourceName(smsRef);
        if (source == null) {
            mark.setVisibility(View.GONE);
            mark.setContentDescription(null);
            return;
        }
        mark.setText(monogram(source));
        mark.setContentDescription(mark.getContext().getString(
                R.string.payment_source_description, source));
        mark.setVisibility(View.VISIBLE);
    }

    /** SMS identity keys start with the parser's recognized source followed by a colon. */
    @Nullable
    public static String sourceName(@Nullable String smsRef) {
        if (smsRef == null) {
            return null;
        }
        int separator = smsRef.indexOf(':');
        if (separator <= 0) {
            return null;
        }
        return smsRef.substring(0, separator).trim();
    }

    /** Removes the automatically added provider prefix from the visible counterparty note. */
    @Nullable
    public static String entryNote(Transaction transaction) {
        String note = transaction.note == null ? "" : transaction.note.trim();
        String source = sourceName(transaction.smsRef);
        if (note.isEmpty() || source == null
                || !note.regionMatches(true, 0, source, 0, source.length())) {
            return note.isEmpty() ? null : note;
        }
        String remainder = note.substring(source.length()).trim();
        while (!remainder.isEmpty() && "·:-–—".indexOf(remainder.charAt(0)) >= 0) {
            remainder = remainder.substring(1).trim();
        }
        return remainder.isEmpty() ? null : remainder;
    }

    private static String monogram(String source) {
        String normalized = source.toLowerCase(Locale.ROOT);
        if (normalized.contains("telebirr")) {
            return "TB";
        }
        if (normalized.contains("cbe") && normalized.contains("birr")) {
            return "CB";
        }
        if (normalized.equals("cbe") || normalized.startsWith("cbe ")) {
            return "CBE";
        }

        String[] words = source.replaceAll("\\(.*?\\)", "").trim().split("[^\\p{L}\\p{N}]+");
        StringBuilder initials = new StringBuilder(2);
        for (String word : words) {
            if (!word.isEmpty()) {
                initials.append(word.charAt(0));
                if (initials.length() == 2) {
                    break;
                }
            }
        }
        if (initials.length() == 0) {
            initials.append(source, 0, Math.min(2, source.length()));
        }
        return initials.toString().toUpperCase(Locale.ROOT);
    }
}
