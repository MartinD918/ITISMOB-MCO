package com.itismob.s01.dumpit.theodore.mco2.util;

import com.itismob.s01.dumpit.theodore.mco2.model.CaseEdit;
import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;

import java.util.ArrayList;
import java.util.List;

/**
 * Works out the edit history entries for a resident's edit: one {@link CaseEdit} per
 * field whose value changed, in form order. Review fields (status, complexity, remarks)
 * are the attending's and are not part of this history. A patient-name edit is logged
 * without the names themselves (Data Privacy Act).
 */
public final class CaseDiff {

    /** Stored instead of patient names: the history syncs to the server, the name must not. */
    public static final String HIDDEN = "(private)";

    private CaseDiff() { }

    public static List<CaseEdit> diff(PatientCase before, PatientCase after, long editedAt, long editorId) {
        String[][] fields = {
                {"Patient Name", before.getPatientName(), after.getPatientName()},
                {"Date Admitted", before.getDateAdmitted(), after.getDateAdmitted()},
                {"Date Discharged", before.getDateDischarged(), after.getDateDischarged()},
                {"Patient Age", String.valueOf(before.getPatientAge()), String.valueOf(after.getPatientAge())},
                {"Gravidity", String.valueOf(before.getGravidity()), String.valueOf(after.getGravidity())},
                {"Parity", String.valueOf(before.getParity()), String.valueOf(after.getParity())},
                {"TPAL", before.getTpal(), after.getTpal()},
                {"Category", before.getCategory(), after.getCategory()},
                {"Diagnosis", before.getDiagnosis(), after.getDiagnosis()},
                {"Indication", before.getIndication(), after.getIndication()},
                {"Procedure", before.getProcedure(), after.getProcedure()},
                {"Procedure Date", before.getProcedureDate(), after.getProcedureDate()},
                {"Anesthesia", before.getAnesthesia(), after.getAnesthesia()},
                {"Histopathology / Outcome", before.getOutcome(), after.getOutcome()},
                {"Role in Procedure", before.getResidentRole(), after.getResidentRole()},
                {"Rotation", before.getRotation(), after.getRotation()},
        };
        List<CaseEdit> edits = new ArrayList<>();
        for (String[] f : fields) {
            String oldValue = f[1] == null ? "" : f[1];
            String newValue = f[2] == null ? "" : f[2];
            if (oldValue.equals(newValue)) continue;
            if (f == fields[0]) {          // patient name: record that it changed, never the names
                oldValue = HIDDEN;
                newValue = HIDDEN;
            }
            edits.add(new CaseEdit(before.getCaseNumber(), f[0], oldValue, newValue, editedAt, editorId));
        }
        return edits;
    }
}
