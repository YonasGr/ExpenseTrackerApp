package com.expensetracker.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** A monthly spending limit for one category. One row per (user, category, month). */
@Entity(
        tableName = "budgets",
        foreignKeys = {
                @ForeignKey(
                        entity = User.class,
                        parentColumns = "id",
                        childColumns = "userId",
                        onDelete = ForeignKey.CASCADE),
                @ForeignKey(
                        entity = Category.class,
                        parentColumns = "id",
                        childColumns = "categoryId",
                        onDelete = ForeignKey.CASCADE)},
        indices = {
                @Index(value = {"userId", "categoryId", "yearMonth"}, unique = true),
                @Index(value = {"categoryId"})})
public class Budget {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long userId;

    public long categoryId;

    /** Month as {@code YYYY-MM}. */
    @NonNull
    public String yearMonth = "";

    /** ETB, greater than zero. */
    public double limitAmount;
}
