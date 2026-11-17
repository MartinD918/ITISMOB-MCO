package com.itismob.s01.dumpit.theodore.mco2.util;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.spec.KeySpec;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Log-In / accounts (foundation: Sanson). Passwords are never stored as typed: each one is
 * turned into a salted PBKDF2-SHA256 hash, saved as {@code pbkdf2$<iterations>$<salt hex>$<hash hex>}.
 * Plain Java, unit-tested.
 */
public final class PasswordHasher {

    private static final String PREFIX = "pbkdf2";
    private static final int ITERATIONS = 10_000;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() { }

    /** A new salted hash of {@code plain}; hashing the same password twice gives different results. */
    public static String hash(String plain) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        return PREFIX + "$" + ITERATIONS + "$" + hex(salt) + "$" + hex(derive(plain, salt, ITERATIONS));
    }

    /** True when {@code plain} is the password that produced {@code stored}. */
    public static boolean verify(String plain, String stored) {
        if (plain == null || !isHashed(stored)) return false;
        String[] parts = stored.split("\\$");
        if (parts.length != 4) return false;
        try {
            int iterations = Integer.parseInt(parts[1]);
            byte[] expected = unhex(parts[3]);
            byte[] actual = derive(plain, unhex(parts[2]), iterations);
            return MessageDigest.isEqual(expected, actual);   // constant-time compare
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** True when the stored value is already a hash (not a plain password). */
    public static boolean isHashed(String stored) {
        return stored != null && stored.startsWith(PREFIX + "$");
    }

    private static byte[] derive(String plain, byte[] salt, int iterations) {
        try {
            KeySpec spec = new PBEKeySpec(plain.toCharArray(), salt, iterations, HASH_BITS);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 is not available", e);
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private static byte[] unhex(String s) {
        if (s.length() % 2 != 0) throw new IllegalArgumentException("odd length");
        byte[] out = new byte[s.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        }
        return out;
    }
}
