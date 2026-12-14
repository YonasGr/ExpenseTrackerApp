package com.expensetracker.data.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.Frequency;

/**
 * An income or expense that repeats. The rule itself is not a transaction: each time it falls due
 * the app adds an ordinary transaction and moves {@code nextDate} on.
 */
@Entity(
        tableName = "recurring_rules",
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
                @Index(value = {"userId", "nextDate"}),
                @Index(value = {"categoryId"})})
public class RecurringRule {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long userId;

    public long categoryId;

    /** {@link EntryType#INCOME} or {@link EntryType#EXPENSE}. */
    @NonNull
    public String type = EntryType.EXPENSE;

    /** ETB, greater than zero. */
    public double amount;

    @Nullable
    public String note;

    /** One of the {@link Frequency} values. */
    @NonNull
    public String frequency = Frequency.MONTHLY;

    /** Local midnight of the first occurrence; it also fixes the day of the month. */
    public long startDate;

    /** Local midnight of the next occurrence that has not been added yet. */
    public long nextDate;

    /** False while paused; nothing is added for a paused rule. */
    public boolean active = true;
}
