package com.expensetracker.reports;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.TransactionExport;
import com.expensetracker.ui.Dates;

import org.junit.Test;

import java.util.Collections;

/** The exported file (T-58). */
public class CsvWriterTest {

    private static String line(String category, double amount, String note) {
        TransactionExport row = new TransactionExport();
        row.date = Dates.startOfDay(2026, 11, 4);
        row.type = EntryType.EXPENSE;
        row.category = category;
        row.amount = amount;
        row.note = note;
        String csv = CsvWriter.write(Collections.singletonList(row));
        return csv.substring(csv.indexOf("\r\n") + 2);
    }

    @Test
    public void writesTheHeaderEvenWithoutRows() {
        assertEquals("\uFEFFDate,Type,Category,Amount (ETB),Note\r\n",
                CsvWriter.write(Collections.emptyList()));
    }

    @Test
    public void writesPlainDatesAndAmountsWithoutGrouping() {
        assertEquals("2026-12-04,EXPENSE,Food,1250.50,Lunch\r\n", line("Food", 1250.5, "Lunch"));
        assertEquals("2026-12-04,EXPENSE,Food,10.00,\r\n", line("Food", 10, null));
    }

    @Test
    public void quotesTextThatWouldBreakTheColumns() {
        assertEquals("2026-12-04,EXPENSE,\"Bread, milk\",10.00,\"a \"\"big\"\" one\"\r\n",
                line("Bread, milk", 10, "a \"big\" one"));
        assertTrue(line("Food", 10, "two\nlines").contains("\"two\nlines\""));
    }

    @Test
    public void textThatLooksLikeAFormulaStaysText() {
        assertTrue(line("Food", 10, "=1+1").endsWith(",'=1+1\r\n"));
        assertTrue(line("Food", 10, "-5 off").endsWith(",'-5 off\r\n"));
    }
}
