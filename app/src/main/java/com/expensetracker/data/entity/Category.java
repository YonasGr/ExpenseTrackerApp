package com.expensetracker.data.entity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import com.expensetracker.data.model.EntryType;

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

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long userId;

    @NonNull
    public String name = "";

    /** {@link EntryType#INCOME} or {@link EntryType#EXPENSE}. */
    @NonNull
    public String type = EntryType.EXPENSE;

    /** Color such as {@code #4CAF50}. Kept with the data; the calmer design no longer shows it. */
    @NonNull
    public String colorHex = "#757575";

    /** Name of the icon chosen for this category; empty for the plain label icon. */
    @NonNull
    @ColumnInfo(defaultValue = "")
    public String iconKey = "";

    /** Default categories may be renamed but not deleted. */
    public boolean isDefault;

    public static Category create(long userId, String name, String type, String colorHex,
            String iconKey, boolean isDefault) {
        Category category = new Category();
        category.userId = userId;
        category.name = name;
        category.type = type;
        category.colorHex = colorHex;
        category.iconKey = iconKey;
        category.isDefault = isDefault;
        return category;
    }
}
