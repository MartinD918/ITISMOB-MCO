package com.itismob.s01.dumpit.theodore.mco2.util;

import com.itismob.s01.dumpit.theodore.mco2.model.User;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * Attending – Resident Search & Filter (owner: Sanson).
 * Narrows the department's active residents by surname, first name, year level(s),
 * medical school and, optionally, "only my residents". Results are sorted by surname.
 */
public final class ResidentSearch {

    private ResidentSearch() { }

    public static List<User> filter(List<User> users, Criteria c) {
        List<User> out = new ArrayList<>();
        for (User u : users) {
            if (u.isResident() && u.isActive() && c.matches(u)) out.add(u);
        }
        out.sort((a, b) -> {
            int bySurname = a.getLastName().compareToIgnoreCase(b.getLastName());
            return bySurname != 0 ? bySurname : a.getFirstName().compareToIgnoreCase(b.getFirstName());
        });
        return out;
    }

    /** What the attending typed and picked. Empty fields mean "any". */
    public static class Criteria {
        private String surname = "";
        private String firstName = "";
        private final Set<Integer> yearLevels = new TreeSet<>();
        private String medicalSchool = "";
        private long attendingId;          // 0 = all residents

        public void setSurname(String surname) { this.surname = normalize(surname); }
        public void setFirstName(String firstName) { this.firstName = normalize(firstName); }
        public void addYearLevel(int year) { yearLevels.add(year); }
        public void removeYearLevel(int year) { yearLevels.remove(year); }
        public void setMedicalSchool(String school) { this.medicalSchool = school == null ? "" : school.trim(); }
        public void setAttendingId(long attendingId) { this.attendingId = attendingId; }

        public String getSurname() { return surname; }
        public String getFirstName() { return firstName; }
        public Set<Integer> getYearLevels() { return yearLevels; }
        public String getMedicalSchool() { return medicalSchool; }
        public long getAttendingId() { return attendingId; }

        public boolean hasFilters() {
            return !surname.isEmpty() || !firstName.isEmpty() || !yearLevels.isEmpty()
                    || !medicalSchool.isEmpty() || attendingId != 0;
        }

        public void clear() {
            surname = "";
            firstName = "";
            yearLevels.clear();
            medicalSchool = "";
            attendingId = 0;
        }

        boolean matches(User u) {
            if (!surname.isEmpty() && !normalize(u.getLastName()).contains(surname)) return false;
            if (!firstName.isEmpty() && !normalize(u.getFirstName()).contains(firstName)) return false;
            if (!yearLevels.isEmpty() && !yearLevels.contains(u.getYearLevel())) return false;
            if (!medicalSchool.isEmpty() && !medicalSchool.equalsIgnoreCase(u.getMedicalSchool())) return false;
            return attendingId == 0 || u.getAttendingId() == attendingId;
        }

        private static String normalize(String s) {
            return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
        }
    }
}
