package com.expensetracker.auth;

import static com.expensetracker.auth.AuthValidator.Error;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class AuthValidatorTest {

    @Test
    public void emptyFieldsAreRejected() {
        assertEquals(Error.EMPTY, AuthValidator.validateName("   "));
        assertEquals(Error.EMPTY, AuthValidator.validateName(null));
        assertEquals(Error.EMPTY, AuthValidator.validateEmail(""));
        assertEquals(Error.EMPTY, AuthValidator.validateNewPassword(""));
        assertEquals(Error.EMPTY, AuthValidator.validateConfirmation("secret123", ""));
    }

    @Test
    public void validEmailsPass() {
        assertEquals(Error.NONE, AuthValidator.validateEmail("a@b.co"));
        assertEquals(Error.NONE, AuthValidator.validateEmail("  first.last+tag@mail.example.com "));
    }

    @Test
    public void malformedEmailsAreRejected() {
        for (String bad : new String[] {"abc", "a@b", "a@b.c", "@b.com", "a b@c.com", "a@b..com"}) {
            assertEquals(bad, Error.INVALID_EMAIL, AuthValidator.validateEmail(bad));
        }
    }

    @Test
    public void passwordLengthBoundary() {
        assertEquals(Error.PASSWORD_TOO_SHORT, AuthValidator.validateNewPassword("1234567"));
        assertEquals(Error.NONE, AuthValidator.validateNewPassword("12345678"));
    }

    @Test
    public void passwordsAreNotTrimmed() {
        assertEquals(Error.NONE, AuthValidator.validateNewPassword("       x"));
    }

    @Test
    public void confirmationMustMatch() {
        assertEquals(Error.PASSWORD_MISMATCH, AuthValidator.validateConfirmation("secret123", "secret124"));
        assertEquals(Error.NONE, AuthValidator.validateConfirmation("secret123", "secret123"));
    }

    @Test
    public void emailNormalizationTrimsAndLowercases() {
        assertEquals("user@example.com", AuthValidator.normalizeEmail("  User@Example.COM "));
    }
}
