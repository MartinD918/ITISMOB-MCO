package com.itismob.s01.dumpit.theodore.mco2.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.itismob.s01.dumpit.theodore.mco2.model.CaseEdit;
import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;

import org.junit.Test;

import java.util.List;

public class CaseDiffTest {

    private static PatientCase base() {
        PatientCase c = new PatientCase();
        c.setCaseNumber("2026-100001");
        c.setPatientAge(29);
        c.setProcedure("Primary Cesarean Section");
        c.setDiagnosis("Placenta Previa");
        c.setOutcome("");
        return c;
    }

    @Test
    public void identicalCasesHaveNoEdits() {
        assertTrue(CaseDiff.diff(base(), base(), 1000L, 7L).isEmpty());
    }

    @Test
    public void eachChangedFieldBecomesOneEditWithOldAndNewValue() {
        PatientCase after = base();
        after.setPatientAge(30);
        after.setOutcome("Live Birth, Good Condition");

        List<CaseEdit> edits = CaseDiff.diff(base(), after, 1000L, 7L);

        assertEquals(2, edits.size());
        CaseEdit age = edits.get(0);
        assertEquals("Patient Age", age.getField());
        assertEquals("29", age.getOldValue());
        assertEquals("30", age.getNewValue());
        assertEquals("2026-100001", age.getCaseNumber());
        assertEquals(1000L, age.getEditedAt());
        assertEquals(7L, age.getEditorId());
        assertEquals("Histopathology / Outcome", edits.get(1).getField());
        assertEquals("", edits.get(1).getOldValue());
    }

    @Test
    public void patientNameChangeIsRecordedWithoutTheNames() {
        PatientCase before = base();
        before.setPatientName("Maria Santos");
        PatientCase after = base();
        after.setPatientName("Maria Santos-Reyes");

        List<CaseEdit> edits = CaseDiff.diff(before, after, 1000L, 7L);

        assertEquals(1, edits.size());
        assertEquals("Patient Name", edits.get(0).getField());
        assertEquals(CaseDiff.HIDDEN, edits.get(0).getOldValue());
        assertEquals(CaseDiff.HIDDEN, edits.get(0).getNewValue());
    }

    @Test
    public void reviewFieldsAreNotPartOfTheResidentEditHistory() {
        PatientCase after = base();
        after.setStatus(PatientCase.STATUS_APPROVED);
        after.setRemarks("ok");
        after.setUpdatedAt(99L);
        assertTrue(CaseDiff.diff(base(), after, 1000L, 7L).isEmpty());
    }
}
