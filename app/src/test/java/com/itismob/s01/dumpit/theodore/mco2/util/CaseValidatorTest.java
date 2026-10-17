package com.itismob.s01.dumpit.theodore.mco2.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

public class CaseValidatorTest {

    private static final String TODAY = "2026-10-17";
    private CaseValidator.Input in;

    @Before
    public void setUp() {
        in = new CaseValidator.Input();
        in.caseNumber = "2026-00123";
        in.patientName = "Sample Patient";
        in.age = "28";
        in.gravidity = "2";
        in.parity = "1";
        in.t = "1";
        in.p = "0";
        in.a = "1";
        in.l = "1";
        in.dateAdmitted = "2026-10-10";
        in.dateDischarged = "2026-10-14";
        in.category = "OB";
        in.diagnosis = "Placenta Previa";
        in.indication = "Hemorrhage";
        in.procedure = "Primary Cesarean Section";
        in.procedureDate = "2026-10-11";
        in.anesthesia = "Spinal Anesthesia";
        in.outcome = "Live Birth, Good Condition";
        in.role = "Primary Surgeon";
        in.rotation = "Obstetrics";
    }

    private CaseValidator.Result run() {
        return CaseValidator.validate(in, TODAY);
    }

    @Test
    public void aCompleteLogIsValidWithNoWarnings() {
        CaseValidator.Result r = run();
        assertTrue(r.isValid());
        assertTrue(r.getWarnings().isEmpty());
    }

    @Test
    public void emptyOutcomeIsAllowedButIncomplete() {
        in.outcome = "";
        assertTrue(run().isValid());
        assertTrue(CaseValidator.isIncomplete(""));
        assertTrue(CaseValidator.isIncomplete("   "));
        assertTrue(CaseValidator.isIncomplete("Histopathology Pending"));
        assertFalse(CaseValidator.isIncomplete("Stillbirth"));
    }

    @Test
    public void dischargeDateIsOptional() {
        in.dateDischarged = "";
        assertTrue(run().isValid());
    }

    @Test
    public void blankRequiredFieldsAreReported() {
        in.caseNumber = " ";
        in.patientName = "";
        in.age = "";
        in.gravidity = "";
        in.parity = "";
        in.dateAdmitted = "";
        in.category = "";
        in.diagnosis = "";
        in.indication = "";
        in.procedure = "";
        in.procedureDate = "";
        in.anesthesia = "";
        in.role = "";
        in.rotation = "";
        CaseValidator.Result r = run();
        String[] required = {CaseValidator.CASE_NUMBER, CaseValidator.PATIENT_NAME, CaseValidator.AGE,
                CaseValidator.GRAVIDITY, CaseValidator.PARITY, CaseValidator.DATE_ADMITTED,
                CaseValidator.CATEGORY, CaseValidator.DIAGNOSIS, CaseValidator.INDICATION,
                CaseValidator.PROCEDURE, CaseValidator.PROCEDURE_DATE, CaseValidator.ANESTHESIA,
                CaseValidator.ROLE, CaseValidator.ROTATION};
        for (String field : required) {
            assertEquals(field, CaseValidator.Error.REQUIRED, r.getError(field));
        }
    }

    @Test
    public void caseNumberAllowsLettersDigitsHyphenAndSlashOnly() {
        in.caseNumber = "OB/2026-77";
        assertTrue(run().isValid());
        in.caseNumber = "bad number!";
        assertEquals(CaseValidator.Error.BAD_FORMAT, run().getError(CaseValidator.CASE_NUMBER));
    }

    @Test
    public void ageMustBeBetween10And70() {
        in.age = "9";
        assertEquals(CaseValidator.Error.OUT_OF_RANGE, run().getError(CaseValidator.AGE));
        in.age = "10";
        assertNull(run().getError(CaseValidator.AGE));
        in.age = "70";
        assertNull(run().getError(CaseValidator.AGE));
        in.age = "71";
        assertEquals(CaseValidator.Error.OUT_OF_RANGE, run().getError(CaseValidator.AGE));
    }

    @Test
    public void ageMustBeANumber() {
        in.age = "abc";
        assertEquals(CaseValidator.Error.NOT_A_NUMBER, run().getError(CaseValidator.AGE));
        in.age = "-5";
        assertEquals(CaseValidator.Error.NOT_A_NUMBER, run().getError(CaseValidator.AGE));
    }

    @Test
    public void parityCannotExceedGravidity() {
        in.gravidity = "2";
        in.parity = "3";
        assertEquals(CaseValidator.Error.PARITY_ABOVE_GRAVIDITY, run().getError(CaseValidator.PARITY));
        in.parity = "2";
        assertNull(run().getError(CaseValidator.PARITY));
    }

    @Test
    public void tpalNeedsAllFourNumbers() {
        in.l = "";
        assertEquals(CaseValidator.Error.REQUIRED, run().getError(CaseValidator.TPAL));
        in.l = "x";
        assertEquals(CaseValidator.Error.NOT_A_NUMBER, run().getError(CaseValidator.TPAL));
    }

    @Test
    public void tpalMismatchIsAWarningNotAnError() {
        in.gravidity = "2";
        in.parity = "1";
        in.t = "0";
        in.p = "0";   // T + P = 0 but parity = 1
        in.a = "0";
        in.l = "0";
        CaseValidator.Result r = run();
        assertTrue(r.isValid());
        assertTrue(r.getWarnings().contains(CaseValidator.Warning.TPAL_MISMATCH));
    }

    @Test
    public void tpalThatAddsUpGivesNoWarning() {
        in.gravidity = "3";
        in.parity = "2";
        in.t = "1";
        in.p = "1";
        in.a = "1";
        in.l = "2";
        assertTrue(run().getWarnings().isEmpty());
    }

    @Test
    public void currentPregnancyCountsInGravidityButNotInTpal() {
        // G2 P1 admitted in labor: T+P+A = 1, plus the current pregnancy = 2.
        in.gravidity = "2";
        in.parity = "1";
        in.t = "1";
        in.p = "0";
        in.a = "0";
        in.l = "1";
        assertTrue(run().getWarnings().isEmpty());
    }

    @Test
    public void gravidityTwoAboveTheTpalTotalStillWarns() {
        in.gravidity = "4";
        in.parity = "1";
        in.t = "1";
        in.p = "0";
        in.a = "0";
        in.l = "1";
        assertTrue(run().getWarnings().contains(CaseValidator.Warning.TPAL_MISMATCH));
    }

    @Test
    public void tpalFormatAndParse() {
        assertEquals("1-0-2-1", CaseValidator.joinTpal("1", "0", "2", "1"));
        String[] parts = CaseValidator.splitTpal("3-1-0-4");
        assertEquals(4, parts.length);
        assertEquals("3", parts[0]);
        assertEquals("4", parts[3]);
        assertEquals(4, CaseValidator.splitTpal("").length);
        assertEquals("", CaseValidator.splitTpal("garbage")[0]);
    }

    @Test
    public void dischargeCannotBeBeforeAdmission() {
        in.dateAdmitted = "2026-10-10";
        in.dateDischarged = "2026-10-09";
        assertEquals(CaseValidator.Error.DISCHARGE_BEFORE_ADMISSION, run().getError(CaseValidator.DATE_DISCHARGED));
        in.dateDischarged = "2026-10-10";   // same day is fine
        assertNull(run().getError(CaseValidator.DATE_DISCHARGED));
    }

    @Test
    public void procedureDateMustFallInsideTheStay() {
        in.procedureDate = "2026-10-09";
        assertEquals(CaseValidator.Error.PROCEDURE_BEFORE_ADMISSION, run().getError(CaseValidator.PROCEDURE_DATE));
        in.procedureDate = "2026-10-15";
        assertEquals(CaseValidator.Error.PROCEDURE_AFTER_DISCHARGE, run().getError(CaseValidator.PROCEDURE_DATE));
        in.procedureDate = "2026-10-10";
        assertNull(run().getError(CaseValidator.PROCEDURE_DATE));
        in.procedureDate = "2026-10-14";
        assertNull(run().getError(CaseValidator.PROCEDURE_DATE));
    }

    @Test
    public void withoutDischargeOnlyTheLowerBoundApplies() {
        in.dateDischarged = "";
        in.procedureDate = "2026-10-16";
        assertNull(run().getError(CaseValidator.PROCEDURE_DATE));
        in.procedureDate = "2026-10-09";
        assertEquals(CaseValidator.Error.PROCEDURE_BEFORE_ADMISSION, run().getError(CaseValidator.PROCEDURE_DATE));
    }

    @Test
    public void datesInTheFutureAreRejected() {
        in.dateAdmitted = "2026-10-18";
        in.dateDischarged = "";
        in.procedureDate = "2026-10-18";
        CaseValidator.Result r = run();
        assertEquals(CaseValidator.Error.FUTURE_DATE, r.getError(CaseValidator.DATE_ADMITTED));
        assertEquals(CaseValidator.Error.FUTURE_DATE, r.getError(CaseValidator.PROCEDURE_DATE));
    }

    @Test
    public void todayItselfIsAllowed() {
        in.dateAdmitted = TODAY;
        in.dateDischarged = TODAY;
        in.procedureDate = TODAY;
        assertTrue(run().isValid());
    }

    @Test
    public void garbageDateIsBadFormat() {
        in.dateAdmitted = "10/10/2026";
        assertEquals(CaseValidator.Error.BAD_FORMAT, run().getError(CaseValidator.DATE_ADMITTED));
    }

    @Test
    public void firstErrorFieldFollowsFormOrder() {
        in.age = "5";
        in.caseNumber = "";
        assertEquals(CaseValidator.CASE_NUMBER, run().getFirstErrorField());
    }
}
