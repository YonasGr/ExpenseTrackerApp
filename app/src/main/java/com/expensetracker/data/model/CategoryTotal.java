package com.expensetracker.data.model;

/** Sum of a category's expenses in a period (query projection). */
public class CategoryTotal {
    public long categoryId;
    public String name;
    public double total;
}
