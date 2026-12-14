package com.expensetracker.data.model;

import androidx.room.Embedded;

import com.expensetracker.data.entity.Transaction;

/** A transaction joined with its category's name and icon, ready for list rows. */
public class TransactionWithCategory {

    @Embedded
    public Transaction transaction;

    public String categoryName;
    public String categoryIcon;
}
