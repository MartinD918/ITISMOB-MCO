package com.itismob.s01.dumpit.theodore.mco2.util;

import com.itismob.s01.dumpit.theodore.mco2.model.User;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Role chip + search box filtering for the admin's User Management list. */
public final class UserFilter {

    private UserFilter() { }

    /**
     * @param role  one of the {@code User.ROLE_*} constants, or null/empty for everyone
     * @param query text matched against name and email, ignoring case; null/empty matches all
     */
    public static List<User> filter(List<User> users, String role, String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.US);
        List<User> out = new ArrayList<>();
        for (User u : users) {
            if (role != null && !role.isEmpty() && !role.equals(u.getRole())) continue;
            if (!q.isEmpty()) {
                String haystack = (u.getFirstName() + " " + u.getLastName() + " " + u.getEmail()).toLowerCase(Locale.US);
                if (!haystack.contains(q)) continue;
            }
            out.add(u);
        }
        return out;
    }
}
