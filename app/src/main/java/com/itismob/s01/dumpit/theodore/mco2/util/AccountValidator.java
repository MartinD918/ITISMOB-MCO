package com.itismob.s01.dumpit.theodore.mco2.util;

/**
 * Plain-Java checks for the admin's account forms (Add Account, Edit Profile password change).
 * Kept free of Android classes so it can be unit-tested.
 */
public final class AccountValidator {

    public static final int MIN_PASSWORD_LENGTH = 8;

    private AccountValidator() { }

    public static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    /** One "@", something before it, and a domain with a dot that does not start or end with one. No spaces. */
    public static boolean isValidEmail(String email) {
        if (email == null) return false;
        String e = email.trim();
        if (e.isEmpty() || e.contains(" ")) return false;
        int at = e.indexOf('@');
        if (at <= 0 || at != e.lastIndexOf('@')) return false;
        String domain = e.substring(at + 1);
        int dot = domain.lastIndexOf('.');
        return dot > 0 && dot < domain.length() - 1 && !domain.startsWith(".");
    }

    public static boolean isValidPassword(String password) {
        return password != null && password.length() >= MIN_PASSWORD_LENGTH;
    }

    public static boolean passwordsMatch(String a, String b) {
        return a != null && a.equals(b);
    }

    public static boolean isValidYearLevel(int yearLevel) {
        return yearLevel >= 1 && yearLevel <= 4;
    }

    /** "3" or "Year 3" → 3; anything else → 0. */
    public static int parseYearLevel(String text) {
        if (text == null) return 0;
        String digits = text.replaceAll("[^0-9]", "");
        if (digits.isEmpty() || digits.length() > 2) return 0;
        return Integer.parseInt(digits);
    }
}
