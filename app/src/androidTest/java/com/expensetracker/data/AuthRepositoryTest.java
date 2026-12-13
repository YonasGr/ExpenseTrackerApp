package com.expensetracker.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.expensetracker.auth.AuthResult;
import com.expensetracker.data.entity.User;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Account rules against a real (in-memory) Room database. Covers T-01, T-02, T-06 to T-10, T-13, T-14. */
@RunWith(AndroidJUnit4.class)
public class AuthRepositoryTest {

    private AppDatabase db;
    private Repository repository;

    @Before
    public void createDatabase() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class).allowMainThreadQueries().build();
        repository = new Repository(db);
    }

    @After
    public void closeDatabase() {
        db.close();
    }

    @Test
    public void registerCreatesAccountAndSeedsDefaultCategories() {
        AuthResult result = repository.register("Abebe Kebede", "abebe@example.com", "secret123");

        assertTrue(result.isOk());
        assertEquals(12, db.categoryDao().countForUser(result.getUserId())); // 7 expense + 5 income
    }

    @Test
    public void storedCredentialIsSaltedAndHashedNeverPlaintext() {
        AuthResult result = repository.register("A", "a@example.com", "secret123");

        User stored = db.userDao().findById(result.getUserId());
        assertNotNull(stored);
        assertEquals(32, stored.passwordSalt.length());
        assertNotEquals("secret123", stored.passwordHash);
        assertTrue(!stored.passwordHash.contains("secret123"));
    }

    @Test
    public void samePasswordForTwoUsersGivesDifferentHashes() {
        long first = repository.register("A", "a@example.com", "secret123").getUserId();
        long second = repository.register("B", "b@example.com", "secret123").getUserId();

        assertNotEquals(
                db.userDao().findById(first).passwordHash,
                db.userDao().findById(second).passwordHash);
    }

    @Test
    public void duplicateEmailIsRejectedCaseInsensitively() {
        repository.register("A", "a@example.com", "secret123");

        AuthResult duplicate = repository.register("A2", "  A@Example.COM ", "another123");

        assertEquals(AuthResult.Status.EMAIL_TAKEN, duplicate.getStatus());
    }

    @Test
    public void signInSucceedsWithCorrectCredentials() {
        long id = repository.register("A", "a@example.com", "secret123").getUserId();

        AuthResult result = repository.signIn("A@example.com", "secret123");

        assertTrue(result.isOk());
        assertEquals(id, result.getUserId());
    }

    @Test
    public void wrongPasswordAndUnknownEmailGiveTheSameFailure() {
        repository.register("A", "a@example.com", "secret123");

        AuthResult wrongPassword = repository.signIn("a@example.com", "nope-nope");
        AuthResult unknownEmail = repository.signIn("ghost@example.com", "secret123");

        assertEquals(AuthResult.Status.INVALID_CREDENTIALS, wrongPassword.getStatus());
        assertEquals(wrongPassword.getStatus(), unknownEmail.getStatus());
    }

    @Test
    public void updateProfileChangesNameAndNormalizesEmail() {
        long id = repository.register("A", "a@example.com", "secret123").getUserId();

        AuthResult result = repository.updateProfile(id, " New Name ", "New@Example.com");

        assertTrue(result.isOk());
        User stored = db.userDao().findById(id);
        assertEquals("New Name", stored.fullName);
        assertEquals("new@example.com", stored.email);
    }

    @Test
    public void updateProfileRejectsAnotherUsersEmail() {
        repository.register("A", "a@example.com", "secret123");
        long second = repository.register("B", "b@example.com", "secret123").getUserId();

        AuthResult result = repository.updateProfile(second, "B", "a@example.com");

        assertEquals(AuthResult.Status.EMAIL_TAKEN, result.getStatus());
    }

    @Test
    public void changePasswordRejectsWrongCurrentPassword() {
        long id = repository.register("A", "a@example.com", "secret123").getUserId();

        AuthResult result = repository.changePassword(id, "wrong-one", "newsecret1");

        assertEquals(AuthResult.Status.WRONG_PASSWORD, result.getStatus());
        assertTrue(repository.signIn("a@example.com", "secret123").isOk());
    }

    @Test
    public void changePasswordReplacesTheOldPassword() {
        long id = repository.register("A", "a@example.com", "secret123").getUserId();

        assertTrue(repository.changePassword(id, "secret123", "newsecret1").isOk());

        assertTrue(repository.signIn("a@example.com", "newsecret1").isOk());
        assertEquals(
                AuthResult.Status.INVALID_CREDENTIALS,
                repository.signIn("a@example.com", "secret123").getStatus());
    }

    @Test
    public void ensureDemoAccountIsIdempotent() {
        repository.ensureDemoAccount();
        repository.ensureDemoAccount();

        assertTrue(repository.signIn("demo@expensetracker.et", "demo12345").isOk());
    }
}
