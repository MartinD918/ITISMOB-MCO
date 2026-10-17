package com.itismob.s01.dumpit.theodore.mco2.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CaseSummaryTest {

    private static PatientCase c(String number, String procedure, String role, String complexity, String status, String date) {
        PatientCase p = new PatientCase();
        p.setCaseNumber(number);
        p.setProcedure(procedure);
        p.setResidentRole(role);
        p.setComplexity(complexity);
        p.setStatus(status);
        p.setProcedureDate(date);
        p.setPatientName("Secret Patient");
        return p;
    }

    private static List<PatientCase> sample() {
        return new ArrayList<>(Arrays.asList(
                c("1", "Primary Cesarean Section", "Primary Surgeon", "ROUTINE", PatientCase.STATUS_APPROVED, "2026-10-02"),
                c("2", "Primary Cesarean Section", "First Assist", "COMPLEX", PatientCase.STATUS_APPROVED, "2026-09-15"),
                c("3", "Primary Cesarean Section", "Primary Surgeon", "", PatientCase.STATUS_PENDING, "2026-10-10"),
                c("4", "Myomectomy", "Second Assist", "COMPLEX", PatientCase.STATUS_FLAGGED, "2026-08-01"),
                c("5", "Myomectomy", "Observer", "ROUTINE", PatientCase.STATUS_APPROVED, "2026-05-20")));
    }

    @Test
    public void filterKeepsDateRangeInclusiveAndOptionallyApprovedOnly() {
        List<PatientCase> inRange = CaseSummary.filter(sample(), "2026-08-01", "2026-10-02", false);
        assertEquals(3, inRange.size());
        List<PatientCase> approved = CaseSummary.filter(sample(), "", "", true);
        assertEquals(3, approved.size());
    }

    @Test
    public void countsByProcedureWithRoleAndComplexityPerProcedure() {
        CaseSummary s = CaseSummary.of(sample());

        assertEquals(5, s.getTotal());
        assertEquals(2, s.getProcedures().size());
        CaseSummary.ProcedureRow cs = s.getProcedures().get(0);
        assertEquals("Primary Cesarean Section", cs.getProcedure());
        assertEquals(3, cs.getTotal());
        assertEquals(2, cs.getRoleCount("Primary Surgeon"));
        assertEquals(1, cs.getRoleCount("First Assist"));
        assertEquals(0, cs.getRoleCount("Observer"));
        assertEquals(1, cs.getRoutine());
        assertEquals(1, cs.getComplex());
        assertEquals(1, cs.getUntagged());
    }

    @Test
    public void rolesFollowStandardOrderAndTotalsAddUp() {
        CaseSummary s = CaseSummary.of(sample());
        assertEquals(Arrays.asList("Primary Surgeon", "First Assist", "Second Assist", "Observer"), s.getRoles());
        assertEquals(2, s.getRoleTotal("Primary Surgeon"));
        assertEquals(2, s.getRoutineTotal());
        assertEquals(2, s.getComplexTotal());
        assertEquals(1, s.getUntaggedTotal());
    }

    @Test
    public void nonStandardRoleIsAddedAfterTheStandardOnes() {
        List<PatientCase> cases = sample();
        cases.add(c("6", "Myomectomy", "Scrub Nurse Cover", "", PatientCase.STATUS_PENDING, "2026-10-01"));
        assertEquals("Scrub Nurse Cover", CaseSummary.of(cases).getRoles().get(4));
    }

    @Test
    public void emptySummaryHasNoRows() {
        CaseSummary s = CaseSummary.of(new ArrayList<>());
        assertEquals(0, s.getTotal());
        assertTrue(s.getProcedures().isEmpty());
    }
}
