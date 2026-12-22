package com.expensetracker.data.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import com.expensetracker.data.model.EntryType;

/** One income or expense entry. {@code amount} is always positive; {@code type} gives the sign. */
@Entity(
        tableName = "transactions",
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
                        onDelete = ForeignKey.RESTRICT)},
        indices = {
                @Index(value = {"userId", "date"}),
                @Index(value = {"categoryId"}),
                @Index(value = {"userId", "smsRef"})})
public class Transaction {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long userId;

    public long categoryId;

    /** {@link EntryType#INCOME} or {@link EntryType#EXPENSE}. */
    @NonNull
    public String type = EntryType.EXPENSE;

    /** ETB, greater than zero. */
    public double amount;

    /** Epoch millis of the transaction date. */
    public long date;

    @Nullable
    public String note;

    /** Epoch millis. */
    public long createdAt;

    /** Key of the bank text this entry came from; stops the same message being added twice. */
    @Nullable
    public String smsRef;
}
