package com.expensetracker.auth;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Password hashing for local accounts (FR-1.4): PBKDF2 with HMAC-SHA256, 210,000 iterations,
 * 256-bit key, random 16-byte per-user salt. Salt and hash are stored as lowercase hex.
 *
 * <p>PBKDF2 is built directly on {@code HmacSHA256} instead of
 * {@code SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")} because that factory only exists
 * from Android API 26 and the app supports API 24. The output is identical to the JCA
 * implementation (verified in {@code PasswordHasherTest}). Hashing is deliberately slow: call it
 * off the main thread.
 */
public final class PasswordHasher {

    public static final int ITERATIONS = 210_000;
    private static final int SALT_BYTES = 16;
    /** 32 bytes equals one SHA-256 output block, so PBKDF2 needs exactly one block (i = 1). */
    private static final int KEY_BYTES = 32;
    private static final String HMAC = "HmacSHA256";
    private static final char[] HEX = "0123456789abcdef".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {
    }

    /** Returns a new random salt as 32 hex characters. */
    public static String generateSalt() {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        return toHex(salt);
    }

    /** Derives the hash (64 hex characters) of {@code password} with the given hex salt. */
    public static String hash(String password, String saltHex) {
        return toHex(derive(password, fromHex(saltHex)));
    }

    /** Constant-time check of {@code password} against a stored salt and hash. */
    public static boolean verify(String password, String saltHex, String expectedHashHex) {
        try {
            byte[] expected = fromHex(expectedHashHex);
            return MessageDigest.isEqual(derive(password, fromHex(saltHex)), expected);
        } catch (IllegalArgumentException malformedStoredValue) {
            return false;
        }
    }

    private static byte[] derive(String password, byte[] salt) {
        byte[] passwordBytes = password.getBytes(StandardCharsets.UTF_8);
        try {
            Mac mac = Mac.getInstance(HMAC);
            mac.init(new SecretKeySpec(passwordBytes, HMAC));

            mac.update(salt);
            mac.update(new byte[] {0, 0, 0, 1}); // INT(1): the only block
            byte[] u = mac.doFinal();
            byte[] result = u.clone();
            for (int i = 1; i < ITERATIONS; i++) {
                u = mac.doFinal(u);
                for (int j = 0; j < KEY_BYTES; j++) {
                    result[j] ^= u[j];
                }
            }
            return result;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 is unavailable", e);
        } finally {
            Arrays.fill(passwordBytes, (byte) 0);
        }
    }

    private static String toHex(byte[] bytes) {
        char[] out = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            out[i * 2] = HEX[(bytes[i] >> 4) & 0xF];
            out[i * 2 + 1] = HEX[bytes[i] & 0xF];
        }
        return new String(out);
    }

    private static byte[] fromHex(String hex) {
        if (hex.length() % 2 != 0) {
            throw new IllegalArgumentException("Odd-length hex string");
        }
        byte[] out = new byte[hex.length() / 2];
        for (int i = 0; i < out.length; i++) {
            int hi = Character.digit(hex.charAt(i * 2), 16);
            int lo = Character.digit(hex.charAt(i * 2 + 1), 16);
            if (hi < 0 || lo < 0) {
                throw new IllegalArgumentException("Invalid hex character");
            }
            out[i] = (byte) ((hi << 4) | lo);
        }
        return out;
    }
}
