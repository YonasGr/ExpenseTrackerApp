package com.expensetracker.data.model;

/** The two kinds of money entry. Used for both categories and transactions. */
public final class EntryType {

    public static final String INCOME = "INCOME";
    public static final String EXPENSE = "EXPENSE";

    /** In filters only: income and expenses together. Never stored. */
    public static final String ALL = "";

    private EntryType() {
    }
}
