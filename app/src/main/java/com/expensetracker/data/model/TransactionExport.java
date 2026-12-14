package com.expensetracker.data.model;

/** One transaction as it appears in an exported file. */
public class TransactionExport {

    public long date;
    public String type;
    public String category;
    public double amount;
    public String note;
}
