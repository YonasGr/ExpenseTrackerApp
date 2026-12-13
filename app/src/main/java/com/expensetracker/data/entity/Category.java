package com.expensetracker.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** A user-owned income or expense category. Unique per (user, name, type). */
@Entity(
        tableName = "categories",
        foreignKeys = @ForeignKey(
                entity = User.class,
                parentColumns = "id",
                childColumns = "userId",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index(value = {"userId", "name", "type"}, unique = true)})
public class Category {

    public static final String TYPE_INCOME = "INCOME";
    public static final String TYPE_EXPENSE = "EXPENSE";

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long userId;

    @NonNull
    public String name = "";

    /** {@link #TYPE_INCOME} or {@link #TYPE_EXPENSE}. */
    @NonNull
    public String type = TYPE_EXPENSE;

    /** Display color such as {@code #4CAF50}. */
    @NonNull
    public String colorHex = "#757575";

    /** Default categories may be renamed but not deleted. */
    public boolean isDefault;

    public static Category create(long userId, String name, String type, String colorHex,
            boolean isDefault) {
        Category category = new Category();
        category.userId = userId;
        category.name = name;
        category.type = type;
        category.colorHex = colorHex;
        category.isDefault = isDefault;
        return category;
    }
}
