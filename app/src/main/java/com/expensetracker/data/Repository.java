package com.expensetracker.data;

import android.database.sqlite.SQLiteConstraintException;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.expensetracker.auth.AuthResult;
import com.expensetracker.auth.AuthValidator;
import com.expensetracker.auth.DemoAccount;
import com.expensetracker.auth.PasswordHasher;
import com.expensetracker.data.entity.User;

/**
 * The only door to the database for the rest of the app. Methods that return an
 * {@link AuthResult} or a plain value block (hashing and disk I/O): call them from a background
 * thread. Methods that return {@link LiveData} are safe on the main thread.
 */
public class Repository {

    /** Used to spend the same hashing time when the email is unknown, so timing reveals nothing. */
    private static final String DUMMY_SALT = "00000000000000000000000000000000";

    private final AppDatabase db;

    public Repository(AppDatabase db) {
        this.db = db;
    }

    // ---- Accounts ----

    /** Creates the account and its default categories atomically (FR-1.1, FR-4.1). */
    public AuthResult register(String fullName, String email, String password) {
        String normalizedEmail = AuthValidator.normalizeEmail(email);
        if (db.userDao().findByEmail(normalizedEmail) != null) {
            return AuthResult.failure(AuthResult.Status.EMAIL_TAKEN);
        }

        String salt = PasswordHasher.generateSalt();
        User user = new User();
        user.fullName = fullName.trim();
        user.email = normalizedEmail;
        user.passwordSalt = salt;
        user.passwordHash = PasswordHasher.hash(password, salt);
        user.createdAt = System.currentTimeMillis();

        try {
            Long userId = db.runInTransaction(() -> {
                long id = db.userDao().insertUser(user);
                db.categoryDao().insertAll(DefaultCategories.forUser(id));
                return id;
            });
            return AuthResult.ok(userId);
        } catch (SQLiteConstraintException raceOnUniqueEmail) {
            return AuthResult.failure(AuthResult.Status.EMAIL_TAKEN);
        }
    }

    public AuthResult signIn(String email, String password) {
        User user = db.userDao().findByEmail(AuthValidator.normalizeEmail(email));
        if (user == null) {
            PasswordHasher.hash(password, DUMMY_SALT);
            return AuthResult.failure(AuthResult.Status.INVALID_CREDENTIALS);
        }
        if (!PasswordHasher.verify(password, user.passwordSalt, user.passwordHash)) {
            return AuthResult.failure(AuthResult.Status.INVALID_CREDENTIALS);
        }
        return AuthResult.ok(user.id);
    }

    public AuthResult updateProfile(long userId, String fullName, String email) {
        try {
            int rows = db.userDao().updateProfile(
                    userId, fullName.trim(), AuthValidator.normalizeEmail(email));
            return rows > 0
                    ? AuthResult.ok(userId)
                    : AuthResult.failure(AuthResult.Status.USER_NOT_FOUND);
        } catch (SQLiteConstraintException emailBelongsToAnotherUser) {
            return AuthResult.failure(AuthResult.Status.EMAIL_TAKEN);
        }
    }

    public AuthResult changePassword(long userId, String currentPassword, String newPassword) {
        User user = db.userDao().findById(userId);
        if (user == null) {
            return AuthResult.failure(AuthResult.Status.USER_NOT_FOUND);
        }
        if (!PasswordHasher.verify(currentPassword, user.passwordSalt, user.passwordHash)) {
            return AuthResult.failure(AuthResult.Status.WRONG_PASSWORD);
        }
        String salt = PasswordHasher.generateSalt();
        db.userDao().updatePassword(userId, salt, PasswordHasher.hash(newPassword, salt));
        return AuthResult.ok(userId);
    }

    @Nullable
    public User findUser(long userId) {
        return db.userDao().findById(userId);
    }

    public LiveData<User> observeUser(long userId) {
        return db.userDao().observeById(userId);
    }

    /** Creates the demo account on first launch; does nothing if it already exists (FR-1.11). */
    public void ensureDemoAccount() {
        if (db.userDao().findByEmail(DemoAccount.EMAIL) == null) {
            register(DemoAccount.NAME, DemoAccount.EMAIL, DemoAccount.PASSWORD);
        }
    }
}
