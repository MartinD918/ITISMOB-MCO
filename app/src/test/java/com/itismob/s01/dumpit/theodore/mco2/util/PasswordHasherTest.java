package com.itismob.s01.dumpit.theodore.mco2.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PasswordHasherTest {

    @Test
    public void hashIsNotThePlainPassword() {
        String stored = PasswordHasher.hash("medvault123");
        assertFalse(stored.contains("medvault123"));
        assertTrue(PasswordHasher.isHashed(stored));
    }

    @Test
    public void rightPasswordVerifies() {
        assertTrue(PasswordHasher.verify("medvault123", PasswordHasher.hash("medvault123")));
    }

    @Test
    public void wrongPasswordFails() {
        String stored = PasswordHasher.hash("medvault123");
        assertFalse(PasswordHasher.verify("medvault124", stored));
        assertFalse(PasswordHasher.verify("", stored));
        assertFalse(PasswordHasher.verify(null, stored));
    }

    @Test
    public void samePasswordGetsADifferentSaltEachTime() {
        String a = PasswordHasher.hash("medvault123");
        String b = PasswordHasher.hash("medvault123");
        assertNotEquals(a, b);
        assertTrue(PasswordHasher.verify("medvault123", a));
        assertTrue(PasswordHasher.verify("medvault123", b));
    }

    @Test
    public void plainOrBrokenStoredValuesNeverVerify() {
        assertFalse(PasswordHasher.isHashed("medvault123"));
        assertFalse(PasswordHasher.verify("medvault123", "medvault123"));
        assertFalse(PasswordHasher.verify("medvault123", "pbkdf2$broken"));
        assertFalse(PasswordHasher.verify("medvault123", null));
    }
}
