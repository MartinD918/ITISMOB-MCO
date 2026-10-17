package com.itismob.s01.dumpit.theodore.mco2.util;

import static org.junit.Assert.assertEquals;

import com.itismob.s01.dumpit.theodore.mco2.model.User;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class UserFilterTest {

    private static User u(long id, String role, String first, String last, String email) {
        return new User(id, email, "pw", role, first, last);
    }

    private static List<User> sample() {
        return new ArrayList<>(Arrays.asList(
                u(1, User.ROLE_ADMIN, "Department", "Administrator", "admin@pgh.ph"),
                u(2, User.ROLE_ATTENDING, "Roberto", "Cruz", "roberto.cruz@pgh.ph"),
                u(3, User.ROLE_RESIDENT, "Elara", "De Guzman", "elara.deguzman@pgh.ph"),
                u(4, User.ROLE_RESIDENT, "Paolo", "Villanueva", "paolo.villanueva@pgh.ph")));
    }

    private static List<Long> ids(List<User> users) {
        List<Long> ids = new ArrayList<>();
        for (User x : users) ids.add(x.getId());
        return ids;
    }

    @Test
    public void nullRoleAndEmptyQueryKeepEveryone() {
        assertEquals(Arrays.asList(1L, 2L, 3L, 4L), ids(UserFilter.filter(sample(), null, "")));
    }

    @Test
    public void roleFilterKeepsOnlyThatRole() {
        assertEquals(Arrays.asList(3L, 4L), ids(UserFilter.filter(sample(), User.ROLE_RESIDENT, null)));
        assertEquals(Arrays.asList(2L), ids(UserFilter.filter(sample(), User.ROLE_ATTENDING, "")));
    }

    @Test
    public void queryMatchesNameOrEmailIgnoringCase() {
        assertEquals(Arrays.asList(3L), ids(UserFilter.filter(sample(), null, "de guz")));
        assertEquals(Arrays.asList(4L), ids(UserFilter.filter(sample(), null, "PAOLO.V")));
        assertEquals(Arrays.asList(1L), ids(UserFilter.filter(sample(), null, "  admin ")));
    }

    @Test
    public void roleAndQueryCombine() {
        assertEquals(Arrays.asList(), ids(UserFilter.filter(sample(), User.ROLE_ATTENDING, "elara")));
        assertEquals(Arrays.asList(3L, 4L), ids(UserFilter.filter(sample(), User.ROLE_RESIDENT, "pgh.ph")));
    }
}
