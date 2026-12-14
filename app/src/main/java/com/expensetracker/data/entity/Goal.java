package com.expensetracker.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Something the user is saving for. It is a note to self and never changes the balance. */
@Entity(
        tableName = "goals",
        foreignKeys = @ForeignKey(
                entity = User.class,
                parentColumns = "id",
                childColumns = "userId",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index(value = {"userId"})})
public class Goal {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long userId;

    @NonNull
    public String name = "";

    /** ETB, greater than zero. */
    public double targetAmount;

    /** ETB, zero or more; may pass the target. */
    public double savedAmount;

    /** Epoch millis. */
    public long createdAt;
}
