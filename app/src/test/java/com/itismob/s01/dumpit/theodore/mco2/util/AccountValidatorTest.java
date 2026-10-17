package com.itismob.s01.dumpit.theodore.mco2.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AccountValidatorTest {

    @Test
    public void acceptsNormalEmails() {
        assertTrue(AccountValidator.isValidEmail("elara.deguzman@pgh.ph"));
        assertTrue(AccountValidator.isValidEmail("  admin@pgh.ph  "));
        assertTrue(AccountValidator.isValidEmail("a+b@mail.example.com"));
    }

    @Test
    public void rejectsBadEmails() {
        assertFalse(AccountValidator.isValidEmail(null));
        assertFalse(AccountValidator.isValidEmail(""));
        assertFalse(AccountValidator.isValidEmail("plainaddress"));
        assertFalse(AccountValidator.isValidEmail("@pgh.ph"));
        assertFalse(AccountValidator.isValidEmail("name@"));
        assertFalse(AccountValidator.isValidEmail("name@pgh"));
        assertFalse(AccountValidator.isValidEmail("name@pgh."));
        assertFalse(AccountValidator.isValidEmail("na me@pgh.ph"));
        assertFalse(AccountValidator.isValidEmail("a@@pgh.ph"));
    }

    @Test
    public void passwordNeedsEightCharacters() {
        assertFalse(AccountValidator.isValidPassword(null));
        assertFalse(AccountValidator.isValidPassword("1234567"));
        assertTrue(AccountValidator.isValidPassword("12345678"));
        assertEquals(8, AccountValidator.MIN_PASSWORD_LENGTH);
    }

    @Test
    public void blankMeansNullEmptyOrSpaces() {
        assertTrue(AccountValidator.isBlank(null));
        assertTrue(AccountValidator.isBlank(""));
        assertTrue(AccountValidator.isBlank("   "));
        assertFalse(AccountValidator.isBlank(" x "));
    }

    @Test
    public void passwordsMatchOnlyWhenIdentical() {
        assertTrue(AccountValidator.passwordsMatch("abc12345", "abc12345"));
        assertFalse(AccountValidator.passwordsMatch("abc12345", "abc12346"));
        assertFalse(AccountValidator.passwordsMatch(null, "abc12345"));
    }

    @Test
    public void yearLevelMustBeOneToFour() {
        assertFalse(AccountValidator.isValidYearLevel(0));
        assertTrue(AccountValidator.isValidYearLevel(1));
        assertTrue(AccountValidator.isValidYearLevel(4));
        assertFalse(AccountValidator.isValidYearLevel(5));
    }

    @Test
    public void parseYearLevelReadsNumbersAndYearLabels() {
        assertEquals(3, AccountValidator.parseYearLevel("3"));
        assertEquals(2, AccountValidator.parseYearLevel("Year 2"));
        assertEquals(0, AccountValidator.parseYearLevel(""));
        assertEquals(0, AccountValidator.parseYearLevel(null));
        assertEquals(0, AccountValidator.parseYearLevel("abc"));
    }
}
