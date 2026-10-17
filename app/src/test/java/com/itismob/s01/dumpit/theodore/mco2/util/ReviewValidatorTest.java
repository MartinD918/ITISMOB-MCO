package com.itismob.s01.dumpit.theodore.mco2.util;

import static org.junit.Assert.assertEquals;

import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;

import org.junit.Test;

public class ReviewValidatorTest {

    @Test
    public void approvingWithoutCommentsIsFine() {
        assertEquals(ReviewValidator.Problem.NONE, ReviewValidator.check(
                PatientCase.COMPLEXITY_ROUTINE, PatientCase.STATUS_APPROVED, ""));
    }

    @Test
    public void flaggingNeedsComments() {
        assertEquals(ReviewValidator.Problem.COMMENTS_REQUIRED, ReviewValidator.check(
                PatientCase.COMPLEXITY_COMPLEX, PatientCase.STATUS_FLAGGED, "   "));
        assertEquals(ReviewValidator.Problem.NONE, ReviewValidator.check(
                PatientCase.COMPLEXITY_COMPLEX, PatientCase.STATUS_FLAGGED, "Add the indication."));
    }

    @Test
    public void complexityAndStatusMustBeChosen() {
        assertEquals(ReviewValidator.Problem.COMPLEXITY_MISSING, ReviewValidator.check(
                "", PatientCase.STATUS_APPROVED, ""));
        assertEquals(ReviewValidator.Problem.STATUS_MISSING, ReviewValidator.check(
                PatientCase.COMPLEXITY_ROUTINE, "", ""));
        assertEquals(ReviewValidator.Problem.STATUS_MISSING, ReviewValidator.check(
                PatientCase.COMPLEXITY_ROUTINE, PatientCase.STATUS_PENDING, ""));
    }
}
