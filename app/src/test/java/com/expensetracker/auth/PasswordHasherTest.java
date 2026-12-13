package com.expensetracker.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import org.junit.Test;

public class PasswordHasherTest {

    private static String referenceHash(String password, String saltHex) throws GeneralSecurityException {
        byte[] salt = new byte[saltHex.length() / 2];
        for (int i = 0; i < salt.length; i++) {
            salt[i] = (byte) Integer.parseInt(saltHex.substring(i * 2, i * 2 + 2), 16);
        }
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, PasswordHasher.ITERATIONS, 256);
        byte[] key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        StringBuilder sb = new StringBuilder();
        for (byte b : key) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    @Test
    public void matchesJcaPbkdf2WithHmacSha256() throws Exception {
        String salt = PasswordHasher.generateSalt();
        assertEquals(referenceHash("correct horse", salt), PasswordHasher.hash("correct horse", salt));
    }

    @Test
    public void matchesJcaForNonAsciiPasswords() throws Exception {
        String salt = PasswordHasher.generateSalt();
        assertEquals(referenceHash("pässwörd-ሰላም", salt), PasswordHasher.hash("pässwörd-ሰላም", salt));
    }

    @Test
    public void saltAndHashHaveExpectedShape() {
        String salt = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hash("secret123", salt);
        assertEquals(32, salt.length());
        assertEquals(64, hash.length());
        assertNotEquals("secret123", hash);
    }

    @Test
    public void samePasswordWithDifferentSaltsGivesDifferentHashes() {
        String saltA = PasswordHasher.generateSalt();
        String saltB = PasswordHasher.generateSalt();
        assertNotEquals(saltA, saltB);
        assertNotEquals(PasswordHasher.hash("secret123", saltA), PasswordHasher.hash("secret123", saltB));
    }

    @Test
    public void verifyAcceptsCorrectAndRejectsWrongPassword() {
        String salt = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hash("secret123", salt);
        assertTrue(PasswordHasher.verify("secret123", salt, hash));
        assertFalse(PasswordHasher.verify("secret124", salt, hash));
    }

    @Test
    public void verifyRejectsMalformedStoredValuesInsteadOfThrowing() {
        assertFalse(PasswordHasher.verify("secret123", "zz", "abc"));
    }
}
