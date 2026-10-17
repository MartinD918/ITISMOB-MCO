package com.itismob.s01.dumpit.theodore.mco2.util;

import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;

/** Rules for the attending's review form: both dropdowns chosen, and comments when flagging. */
public final class ReviewValidator {

    public enum Problem { NONE, COMPLEXITY_MISSING, STATUS_MISSING, COMMENTS_REQUIRED }

    private ReviewValidator() { }

    public static Problem check(String complexity, String status, String comments) {
        if (complexity == null || complexity.isEmpty()) return Problem.COMPLEXITY_MISSING;
        if (!PatientCase.STATUS_APPROVED.equals(status) && !PatientCase.STATUS_FLAGGED.equals(status)) {
            return Problem.STATUS_MISSING;
        }
        if (PatientCase.STATUS_FLAGGED.equals(status) && AccountValidator.isBlank(comments)) {
            return Problem.COMMENTS_REQUIRED;
        }
        return Problem.NONE;
    }
}
