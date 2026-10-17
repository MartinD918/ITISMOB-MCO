package com.itismob.s01.dumpit.theodore.mco2.util;

import com.itismob.s01.dumpit.theodore.mco2.model.User;

import java.util.Locale;

/** Small text helpers for names and roles shown on profile and list screens. */
public final class NameUtils {

    private NameUtils() { }

    /** "Elara", "De Guzman" → "ED" (for the initials avatar when a user has no photo). */
    public static String initials(String first, String last) {
        StringBuilder sb = new StringBuilder();
        if (first != null && !first.trim().isEmpty()) sb.append(first.trim().substring(0, 1));
        if (last != null && !last.trim().isEmpty()) sb.append(last.trim().substring(0, 1));
        return sb.length() == 0 ? "?" : sb.toString().toUpperCase(Locale.US);
    }

    /** "RESIDENT" → "Resident". */
    public static String roleLabel(String role) {
        if (User.ROLE_ATTENDING.equals(role)) return "Attending";
        if (User.ROLE_ADMIN.equals(role)) return "Admin";
        return "Resident";
    }
}
