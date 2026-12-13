package com.expensetracker.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** A local account. Only a salt and a hash of the password are stored, never the password. */
@Entity(tableName = "users", indices = {@Index(value = {"email"}, unique = true)})
public class User {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String fullName = "";

    /** Stored normalized (trimmed, lowercase); unique. */
    @NonNull
    public String email = "";

    /** 16 random bytes, hex encoded. */
    @NonNull
    public String passwordSalt = "";

    /** PBKDF2WithHmacSHA256 output, hex encoded. */
    @NonNull
    public String passwordHash = "";

    /** Epoch millis. */
    public long createdAt;
}
