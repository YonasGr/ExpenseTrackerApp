package com.expensetracker.data.dao;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.expensetracker.data.entity.User;

@Dao
public interface UserDao {

    /** Throws {@code SQLiteConstraintException} when the email is already registered. */
    @Insert
    long insertUser(User user);

    @Nullable
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    User findByEmail(String email);

    @Nullable
    @Query("SELECT * FROM users WHERE id = :id")
    User findById(long id);

    @Query("SELECT * FROM users WHERE id = :id")
    LiveData<User> observeById(long id);

    @Query("UPDATE users SET fullName = :fullName, email = :email WHERE id = :id")
    int updateProfile(long id, String fullName, String email);

    @Query("UPDATE users SET passwordSalt = :salt, passwordHash = :hash WHERE id = :id")
    int updatePassword(long id, String salt, String hash);
}
