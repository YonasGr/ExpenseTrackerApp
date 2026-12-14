package com.expensetracker.data.model;

/** How often a recurring rule repeats, as stored in the database. */
public final class Frequency {

    public static final String DAILY = "DAILY";
    public static final String WEEKLY = "WEEKLY";
    public static final String MONTHLY = "MONTHLY";
    public static final String YEARLY = "YEARLY";

    private Frequency() {
    }
}
