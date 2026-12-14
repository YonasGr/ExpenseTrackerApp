package com.expensetracker.reports;

import com.expensetracker.data.model.TransactionExport;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Turns transactions into a CSV file that spreadsheets open directly (FR-5.10). */
public final class CsvWriter {

    /** Tells spreadsheets the file is UTF-8, so notes in any script survive. */
    private static final String BYTE_ORDER_MARK = "\uFEFF";
    private static final String LINE_END = "\r\n";
    private static final String HEADER = "Date,Type,Category,Amount (ETB),Note";

    private CsvWriter() {
    }

    public static String write(List<TransactionExport> rows) {
        SimpleDateFormat dates = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        StringBuilder csv = new StringBuilder(BYTE_ORDER_MARK).append(HEADER).append(LINE_END);
        for (TransactionExport row : rows) {
            csv.append(dates.format(new Date(row.date))).append(',')
                    .append(row.type).append(',')
                    .append(text(row.category)).append(',')
                    .append(String.format(Locale.US, "%.2f", row.amount)).append(',')
                    .append(text(row.note)).append(LINE_END);
        }
        return csv.toString();
    }

    /**
     * Quotes text where needed. Text that a spreadsheet would run as a formula gets a leading
     * apostrophe, so a note such as {@code =1+1} stays a note.
     */
    private static String text(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        String safe = "=+-@\t\r".indexOf(value.charAt(0)) >= 0 ? "'" + value : value;
        boolean quote = safe.contains(",") || safe.contains("\"")
                || safe.contains("\n") || safe.contains("\r");
        return quote ? '"' + safe.replace("\"", "\"\"") + '"' : safe;
    }
}
