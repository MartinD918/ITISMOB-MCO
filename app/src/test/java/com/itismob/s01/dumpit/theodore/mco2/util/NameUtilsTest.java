package com.itismob.s01.dumpit.theodore.mco2.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class NameUtilsTest {

    @Test
    public void initialsAreFirstLettersOfFirstAndLastName() {
        assertEquals("ED", NameUtils.initials("Elara", "De Guzman"));
        assertEquals("RC", NameUtils.initials("roberto", "cruz"));
    }

    @Test
    public void missingPartsAreSkipped() {
        assertEquals("E", NameUtils.initials("Elara", ""));
        assertEquals("C", NameUtils.initials(null, "Cruz"));
        assertEquals("?", NameUtils.initials(null, null));
    }

    @Test
    public void roleLabelIsReadable() {
        assertEquals("Resident", NameUtils.roleLabel("RESIDENT"));
        assertEquals("Attending", NameUtils.roleLabel("ATTENDING"));
        assertEquals("Admin", NameUtils.roleLabel("ADMIN"));
    }
}
