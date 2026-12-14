package com.expensetracker.data.model;

import androidx.room.Embedded;

import com.expensetracker.data.entity.RecurringRule;

/** A recurring rule joined with its category's name and icon, ready for list rows. */
public class RecurringWithCategory {

    @Embedded
    public RecurringRule rule;

    public String categoryName;
    public String categoryIcon;
}
