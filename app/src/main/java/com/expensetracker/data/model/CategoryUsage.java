package com.expensetracker.data.model;

import androidx.room.Embedded;

import com.expensetracker.data.entity.Category;

/** A category with how many transactions use it and their total, over all time. */
public class CategoryUsage {

    @Embedded
    public Category category;

    public int entryCount;
    public double total;
}
