package com.itismob.s01.dumpit.theodore.mco2.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CaseFilterTest {

    private PatientCase a, b, c, d;
    private List<PatientCase> all;

    private static PatientCase make(String number, long residentId, String procedure, String diagnosis,
                                    String date, String role, String rotation, String category,
                                    String status, String complexity, int age) {
        PatientCase p = new PatientCase();
        p.setCaseNumber(number);
        p.setResidentId(residentId);
        p.setProcedure(procedure);
        p.setDiagnosis(diagnosis);
        p.setProcedureDate(date);
        p.setResidentRole(role);
        p.setRotation(rotation);
        p.setCategory(category);
        p.setStatus(status);
        p.setComplexity(complexity);
        p.setPatientAge(age);
        return p;
    }

    @Before
    public void setUp() {
        a = make("2026-00001", 1, "Primary Cesarean Section", "Placenta Previa", "2026-10-02",
                "Primary Surgeon", "Obstetrics", PatientCase.CATEGORY_OB,
                PatientCase.STATUS_APPROVED, PatientCase.COMPLEXITY_COMPLEX, 31);
        b = make("2026-00002", 1, "Total Abdominal Hysterectomy", "Myoma Uteri", "2026-09-15",
                "First Assist", "Gynecology", PatientCase.CATEGORY_GYN,
                PatientCase.STATUS_PENDING, "", 47);
        c = make("2026-00003", 2, "Normal Spontaneous Delivery", "Pregnancy Uterine, Term, Cephalic, in Labor",
                "2026-08-20", "Primary Surgeon", "Obstetrics", PatientCase.CATEGORY_OB,
                PatientCase.STATUS_FLAGGED, PatientCase.COMPLEXITY_ROUTINE, 19);
        d = make("OB-77", 2, "Hysteroscopy", "Endometrial Hyperplasia", "2026-07-01",
                "Observer", "Gynecologic Oncology", PatientCase.CATEGORY_GYN,
                PatientCase.STATUS_APPROVED, PatientCase.COMPLEXITY_ROUTINE, 55);
        all = new ArrayList<>(Arrays.asList(a, b, c, d));
    }

    private List<PatientCase> run(CaseFilter f) {
        return f.apply(all);
    }

    @Test
    public void emptyFilterKeepsEverythingInOrder() {
        assertEquals(Arrays.asList(a, b, c, d), run(new CaseFilter()));
    }

    @Test
    public void applyDoesNotChangeTheInputList() {
        CaseFilter f = new CaseFilter();
        f.setStatus(PatientCase.STATUS_PENDING);
        run(f);
        assertEquals(4, all.size());
    }

    @Test
    public void queryMatchesCaseNumber() {
        CaseFilter f = new CaseFilter();
        f.setQuery("00002");
        assertEquals(Arrays.asList(b), run(f));
    }

    @Test
    public void queryMatchesDiagnosisIgnoringCase() {
        CaseFilter f = new CaseFilter();
        f.setQuery("PLACENTA");
        assertEquals(Arrays.asList(a), run(f));
    }

    @Test
    public void queryMatchesProcedureAndIsTrimmed() {
        CaseFilter f = new CaseFilter();
        f.setQuery("  hysterectomy ");
        assertEquals(Arrays.asList(b), run(f));
    }

    @Test
    public void queryNeverMatchesThePatientName() {
        a.setPatientName("Jane Placenta Doe");
        CaseFilter f = new CaseFilter();
        f.setQuery("jane");
        assertTrue(run(f).isEmpty());
    }

    @Test
    public void dateRangeIsInclusiveOnBothEnds() {
        CaseFilter f = new CaseFilter();
        f.setDateFrom("2026-08-20");
        f.setDateTo("2026-09-15");
        assertEquals(Arrays.asList(b, c), run(f));
    }

    @Test
    public void dateFromAloneAndDateToAlone() {
        CaseFilter from = new CaseFilter();
        from.setDateFrom("2026-09-16");
        assertEquals(Arrays.asList(a), run(from));

        CaseFilter to = new CaseFilter();
        to.setDateTo("2026-08-31");
        assertEquals(Arrays.asList(c, d), run(to));
    }

    @Test
    public void rotationRoleCategoryStatusComplexityMatchExactly() {
        CaseFilter rotation = new CaseFilter();
        rotation.setRotation("Obstetrics");
        assertEquals(Arrays.asList(a, c), run(rotation));

        CaseFilter role = new CaseFilter();
        role.setRole("Observer");
        assertEquals(Arrays.asList(d), run(role));

        CaseFilter category = new CaseFilter();
        category.setCategory(PatientCase.CATEGORY_GYN);
        assertEquals(Arrays.asList(b, d), run(category));

        CaseFilter status = new CaseFilter();
        status.setStatus(PatientCase.STATUS_APPROVED);
        assertEquals(Arrays.asList(a, d), run(status));

        CaseFilter complexity = new CaseFilter();
        complexity.setComplexity(PatientCase.COMPLEXITY_ROUTINE);
        assertEquals(Arrays.asList(c, d), run(complexity));
    }

    @Test
    public void untaggedCaseDoesNotMatchAComplexityFilter() {
        CaseFilter f = new CaseFilter();
        f.setComplexity(PatientCase.COMPLEXITY_COMPLEX);
        assertFalse(run(f).contains(b));
    }

    @Test
    public void residentIdFilter() {
        CaseFilter f = new CaseFilter();
        f.setResidentId(2);
        assertEquals(Arrays.asList(c, d), run(f));
    }

    @Test
    public void ageBracketBoundaries() {
        assertTrue(CaseFilter.AgeBracket.UNDER_20.contains(19));
        assertFalse(CaseFilter.AgeBracket.UNDER_20.contains(20));
        assertTrue(CaseFilter.AgeBracket.AGE_20_34.contains(20));
        assertTrue(CaseFilter.AgeBracket.AGE_20_34.contains(34));
        assertFalse(CaseFilter.AgeBracket.AGE_20_34.contains(35));
        assertTrue(CaseFilter.AgeBracket.AGE_35_49.contains(35));
        assertTrue(CaseFilter.AgeBracket.AGE_35_49.contains(49));
        assertFalse(CaseFilter.AgeBracket.AGE_35_49.contains(50));
        assertTrue(CaseFilter.AgeBracket.AGE_50_PLUS.contains(50));
        assertTrue(CaseFilter.AgeBracket.ANY.contains(3));
    }

    @Test
    public void ageBracketFilter() {
        CaseFilter f = new CaseFilter();
        f.setAgeBracket(CaseFilter.AgeBracket.AGE_35_49);
        assertEquals(Arrays.asList(b), run(f));
        f.setAgeBracket(CaseFilter.AgeBracket.UNDER_20);
        assertEquals(Arrays.asList(c), run(f));
    }

    @Test
    public void criteriaCombineWithAnd() {
        CaseFilter f = new CaseFilter();
        f.setCategory(PatientCase.CATEGORY_OB);
        f.setStatus(PatientCase.STATUS_APPROVED);
        f.setResidentId(1);
        assertEquals(Arrays.asList(a), run(f));
        f.setRole("Observer");
        assertTrue(run(f).isEmpty());
    }

    @Test
    public void activeCountCountsFiltersButNotTheSearchText() {
        CaseFilter f = new CaseFilter();
        assertFalse(f.isActive());
        assertEquals(0, f.activeCount());

        f.setQuery("cesarean");
        assertTrue(f.isActive());
        assertEquals(0, f.activeCount());

        f.setDateFrom("2026-01-01");
        f.setDateTo("2026-02-01");     // a date range is one filter
        f.setRotation("Obstetrics");
        f.setAgeBracket(CaseFilter.AgeBracket.AGE_50_PLUS);
        assertEquals(3, f.activeCount());
    }

    @Test
    public void clearResetsEverything() {
        CaseFilter f = new CaseFilter();
        f.setQuery("x");
        f.setDateFrom("2026-01-01");
        f.setRotation("Obstetrics");
        f.setRole("Observer");
        f.setComplexity(PatientCase.COMPLEXITY_ROUTINE);
        f.setCategory(PatientCase.CATEGORY_OB);
        f.setStatus(PatientCase.STATUS_PENDING);
        f.setResidentId(5);
        f.setAgeBracket(CaseFilter.AgeBracket.UNDER_20);
        f.clear();
        assertFalse(f.isActive());
        assertEquals(Arrays.asList(a, b, c, d), run(f));
    }
}
