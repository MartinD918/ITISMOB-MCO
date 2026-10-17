package com.itismob.s01.dumpit.theodore.mco2.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.itismob.s01.dumpit.theodore.mco2.model.User;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ResidentSearchTest {

    private static User resident(long id, String first, String last, int year, String school, long attending) {
        User u = new User(id, first + "@pgh.ph", "x", User.ROLE_RESIDENT, first, last);
        u.setYearLevel(year);
        u.setMedicalSchool(school);
        u.setAttendingId(attending);
        return u;
    }

    private static List<User> people() {
        User inactive = resident(5, "Luis", "Fernandez", 3, "UERM", 2);
        inactive.setActive(false);
        return new ArrayList<>(Arrays.asList(
                resident(1, "Elara", "De Guzman", 2, "UP College of Medicine", 10),
                resident(2, "Paolo", "Villanueva", 1, "UERM", 10),
                resident(3, "Andrea", "Mendoza", 3, "UP College of Medicine", 11),
                resident(4, "Carlo", "Bautista", 4, "UST", 11),
                inactive,
                new User(9, "roberto@pgh.ph", "x", User.ROLE_ATTENDING, "Roberto", "Cruz")));
    }

    private static List<String> surnames(List<User> users) {
        List<String> out = new ArrayList<>();
        for (User u : users) out.add(u.getLastName());
        return out;
    }

    @Test
    public void noFiltersReturnsActiveResidentsSortedBySurname() {
        List<User> out = ResidentSearch.filter(people(), new ResidentSearch.Criteria());
        assertEquals(Arrays.asList("Bautista", "De Guzman", "Mendoza", "Villanueva"), surnames(out));
    }

    @Test
    public void surnameAndFirstNameMatchIgnoringCaseAndSpacesAround() {
        ResidentSearch.Criteria c = new ResidentSearch.Criteria();
        c.setSurname("  de g ");
        assertEquals(Arrays.asList("De Guzman"), surnames(ResidentSearch.filter(people(), c)));

        c = new ResidentSearch.Criteria();
        c.setFirstName("AN");
        assertEquals(Arrays.asList("Mendoza"), surnames(ResidentSearch.filter(people(), c)));
    }

    @Test
    public void yearLevelsAndMedicalSchoolNarrowTogether() {
        ResidentSearch.Criteria c = new ResidentSearch.Criteria();
        c.addYearLevel(2);
        c.addYearLevel(3);
        c.setMedicalSchool("UP College of Medicine");
        assertEquals(Arrays.asList("De Guzman", "Mendoza"), surnames(ResidentSearch.filter(people(), c)));

        c.setMedicalSchool("UST");
        assertTrue(ResidentSearch.filter(people(), c).isEmpty());
    }

    @Test
    public void onlyMyResidentsKeepsThoseSupervisedByTheAttending() {
        ResidentSearch.Criteria c = new ResidentSearch.Criteria();
        c.setAttendingId(11);
        assertEquals(Arrays.asList("Bautista", "Mendoza"), surnames(ResidentSearch.filter(people(), c)));
    }

    @Test
    public void hasFiltersIsFalseOnlyWhenNothingIsSet() {
        ResidentSearch.Criteria c = new ResidentSearch.Criteria();
        assertFalse(c.hasFilters());
        c.setSurname("   ");
        assertFalse(c.hasFilters());
        c.addYearLevel(1);
        assertTrue(c.hasFilters());
        c.clear();
        assertFalse(c.hasFilters());
    }
}
