package com.itismob.s01.dumpit.theodore.mco2.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import com.itismob.s01.dumpit.theodore.mco2.model.AppNotification;
import com.itismob.s01.dumpit.theodore.mco2.model.CaseEdit;
import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.util.CaseDiff;
import com.itismob.s01.dumpit.theodore.mco2.util.CaseNumberGenerator;
import com.itismob.s01.dumpit.theodore.mco2.util.DateUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

/**
 * Patient cases: logging (with the ownership lock), editing (with edit history),
 * and attending review. Writes also create the matching in-app notifications.
 * Lists are newest procedure date first. Filtering is done in Java (see util/CaseFilter).
 */
public class CaseRepository {

    private final Context context;
    private final DbHelper db;

    public CaseRepository(Context context) {
        this.context = context.getApplicationContext();
        this.db = DbHelper.getInstance(context);
        SampleData.ensureSeeded(context);
    }

    // ---- reads --------------------------------------------------------------------------

    public PatientCase getCase(String caseNumber) {
        List<PatientCase> list = query("case_number=?", new String[]{caseNumber});
        return list.isEmpty() ? null : list.get(0);
    }

    public List<PatientCase> getAllCases() { return query(null, null); }

    public List<PatientCase> getCasesForResident(long residentId) {
        return query("resident_id=?", new String[]{String.valueOf(residentId)});
    }

    /** Cases of every resident this attending supervises. */
    public List<PatientCase> getCasesForAttending(long attendingId) {
        return query("resident_id IN (SELECT id FROM " + DbHelper.T_USERS + " WHERE attending_id=?)",
                new String[]{String.valueOf(attendingId)});
    }

    /** Pending cases waiting for this attending, oldest first (review queue order). */
    public List<PatientCase> getPendingForAttending(long attendingId) {
        List<PatientCase> pending = query(
                "status=? AND resident_id IN (SELECT id FROM " + DbHelper.T_USERS + " WHERE attending_id=?)",
                new String[]{PatientCase.STATUS_PENDING, String.valueOf(attendingId)});
        Collections.reverse(pending);
        return pending;
    }

    /** Id of the resident who owns this case number, or 0 if nobody has logged it. */
    public long getOwnerId(String caseNumber) {
        try (Cursor c = db.getReadableDatabase().query(DbHelper.T_CASES, new String[]{"resident_id"},
                "case_number=?", new String[]{caseNumber.trim()}, null, null, null)) {
            return c.moveToFirst() ? c.getLong(0) : 0;
        }
    }

    public boolean isCaseNumberTaken(String caseNumber) { return getOwnerId(caseNumber) != 0; }

    /** Generates the next sequential case number for the current year, e.g. "2026-00389". */
    public String generateNextCaseNumber() {
        int year = Calendar.getInstance().get(Calendar.YEAR);
        List<String> existing = new ArrayList<>();
        try (Cursor c = db.getReadableDatabase().query(DbHelper.T_CASES, new String[]{"case_number"},
                null, null, null, null, null)) {
            while (c.moveToNext()) {
                existing.add(c.getString(0));
            }
        }
        return CaseNumberGenerator.generateNext(existing, year);
    }

    public List<CaseEdit> getEditHistory(String caseNumber) {
        List<CaseEdit> out = new ArrayList<>();
        try (Cursor c = db.getReadableDatabase().query(DbHelper.T_EDITS, null, "case_number=?",
                new String[]{caseNumber}, null, null, "edited_at DESC, id DESC")) {
            while (c.moveToNext()) {
                CaseEdit e = new CaseEdit(
                        UserRepository.str(c, "case_number"), UserRepository.str(c, "field"),
                        UserRepository.str(c, "old_value"), UserRepository.str(c, "new_value"),
                        c.getLong(c.getColumnIndexOrThrow("edited_at")),
                        c.getLong(c.getColumnIndexOrThrow("editor_id")));
                e.setId(c.getLong(c.getColumnIndexOrThrow("id")));
                out.add(e);
            }
        }
        return out;
    }

    // ---- writes -------------------------------------------------------------------------

    /**
     * Logs a new case. Returns false (and saves nothing) if the case number is already
     * claimed — the Case Ownership Lock. Notifies the resident's attending.
     */
    public boolean insertCase(PatientCase c) {
        if (isCaseNumberTaken(c.getCaseNumber())) return false;
        long now = System.currentTimeMillis();
        c.setCaseNumber(c.getCaseNumber().trim());
        c.setStatus(PatientCase.STATUS_PENDING);
        c.setCreatedAt(now);
        c.setUpdatedAt(now);
        db.getWritableDatabase().insert(DbHelper.T_CASES, null, toValues(c));
        User owner = new UserRepository(context).getUser(c.getResidentId());
        if (owner != null) new FirestoreDataRepository(context).saveCase(c, owner.getAttendingId(), true, this::notifyCloudSyncError);
        notifyAttendingOfNewCase(c, now, false);
        return true;
    }

    /**
     * Saves a resident's edit to a pending or flagged case and records every changed field
     * in the edit history. A flagged case goes back to pending so the attending re-reviews it.
     * Returns the number of fields changed.
     */
    public int updateCase(PatientCase updated, long editorId) {
        PatientCase before = getCase(updated.getCaseNumber());
        if (before == null || !before.isEditable()) return 0;
        long now = System.currentTimeMillis();
        List<CaseEdit> edits = CaseDiff.diff(before, updated, now, editorId);
        if (edits.isEmpty()) return 0;

        boolean resubmitted = before.isFlagged();
        updated.setStatus(PatientCase.STATUS_PENDING);
        updated.setComplexity(before.getComplexity());
        updated.setRemarks(before.getRemarks());
        updated.setReviewerId(before.getReviewerId());
        updated.setDateReviewed(before.getDateReviewed());
        updated.setCreatedAt(before.getCreatedAt());
        updated.setUpdatedAt(now);

        SQLiteDatabase w = db.getWritableDatabase();
        w.beginTransaction();
        try {
            w.update(DbHelper.T_CASES, toValues(updated), "case_number=?", new String[]{updated.getCaseNumber()});
            for (CaseEdit e : edits) {
                ContentValues cv = new ContentValues();
                cv.put("case_number", e.getCaseNumber());
                cv.put("field", e.getField());
                cv.put("old_value", e.getOldValue());
                cv.put("new_value", e.getNewValue());
                cv.put("edited_at", e.getEditedAt());
                cv.put("editor_id", e.getEditorId());
                w.insert(DbHelper.T_EDITS, null, cv);
            }
            w.setTransactionSuccessful();
        } finally {
            w.endTransaction();
        }
        User owner = new UserRepository(context).getUser(updated.getResidentId());
        if (owner != null) new FirestoreDataRepository(context).saveCase(updated, owner.getAttendingId(), false, this::notifyCloudSyncError);
        if (resubmitted) notifyAttendingOfNewCase(updated, now, true);
        return edits.size();
    }

    /**
     * Attending review: tag complexity, then approve or flag for revision with a remark.
     * {@code status} is {@link PatientCase#STATUS_APPROVED} or {@link PatientCase#STATUS_FLAGGED}.
     * Notifies the owning resident.
     */
    public void reviewCase(String caseNumber, String complexity, String status, String remarks, long reviewerId) {
        PatientCase c = getCase(caseNumber);
        if (c == null) return;
        long now = System.currentTimeMillis();
        ContentValues cv = new ContentValues();
        cv.put("complexity", complexity);
        cv.put("status", status);
        cv.put("remarks", remarks == null ? "" : remarks);
        cv.put("reviewer_id", reviewerId);
        cv.put("date_reviewed", DateUtils.today());
        cv.put("updated_at", now);
        db.getWritableDatabase().update(DbHelper.T_CASES, cv, "case_number=?", new String[]{caseNumber});
        c.setComplexity(complexity);
        c.setStatus(status);
        c.setRemarks(remarks == null ? "" : remarks);
        c.setReviewerId(reviewerId);
        c.setDateReviewed(DateUtils.today());
        c.setUpdatedAt(now);
        User owner = new UserRepository(context).getUser(c.getResidentId());
        if (owner != null) new FirestoreDataRepository(context).saveCase(c, owner.getAttendingId(), false, this::notifyCloudSyncError);

        User reviewer = new UserRepository(context).getUser(reviewerId);
        String by = reviewer == null ? "your attending" : reviewer.getDisplayName();
        boolean approved = PatientCase.STATUS_APPROVED.equals(status);
        String title = approved ? "Case approved" : "Case flagged for revision";
        String message = approved
                ? "Case " + caseNumber + " (" + c.getProcedure() + ") was approved by " + by + "."
                : "Case " + caseNumber + " (" + c.getProcedure() + ") needs revision: "
                  + (remarks == null || remarks.isEmpty() ? "see remarks." : remarks);
        new NotificationRepository(context).add(new AppNotification(c.getResidentId(),
                approved ? AppNotification.TYPE_APPROVED : AppNotification.TYPE_FLAGGED,
                title, message, caseNumber, "", now));
    }

    private void notifyCloudSyncError(String message) {
        new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(context,
                "Saved locally, but cloud sync failed: " + (message == null ? "check connection." : message),
                Toast.LENGTH_LONG).show());
    }

    private void notifyAttendingOfNewCase(PatientCase c, long now, boolean resubmitted) {
        User resident = new UserRepository(context).getUser(c.getResidentId());
        if (resident == null || resident.getAttendingId() == 0) return;
        String title = resubmitted ? "Revised case to review" : "New case to review";
        String message = resident.getDisplayName() + (resubmitted ? " revised case " : " logged case ")
                + c.getCaseNumber() + " (" + c.getProcedure() + ").";
        new NotificationRepository(context).add(new AppNotification(resident.getAttendingId(),
                AppNotification.TYPE_NEW_CASE, title, message, c.getCaseNumber(), "", now));
    }

    // ---- mapping ------------------------------------------------------------------------

    private List<PatientCase> query(String where, String[] args) {
        List<PatientCase> out = new ArrayList<>();
        try (Cursor c = db.getReadableDatabase().query(DbHelper.T_CASES, null, where, args, null, null,
                "procedure_date DESC, created_at DESC")) {
            while (c.moveToNext()) out.add(fromCursor(c));
        }
        return out;
    }

    /** Applies cloud case fields to the local cache while retaining any resident-only patient name. */
    public void cacheRemoteCase(PatientCase remote) {
        ContentValues values = toValues(remote);
        String localPatientName = "";
        try (Cursor cursor = db.getReadableDatabase().query(DbHelper.T_CASES,
                new String[]{"patient_name"}, "case_number=?", new String[]{remote.getCaseNumber()}, null, null, null)) {
            if (cursor.moveToFirst()) localPatientName = UserRepository.str(cursor, "patient_name");
        }
        values.put("patient_name", localPatientName);
        values.remove("case_number");
        db.getWritableDatabase().insertWithOnConflict(DbHelper.T_CASES, null,
                mergeCaseNumber(values, remote.getCaseNumber()), SQLiteDatabase.CONFLICT_REPLACE);
    }

    private static ContentValues mergeCaseNumber(ContentValues values, String caseNumber) {
        values.put("case_number", caseNumber);
        return values;
    }

    static PatientCase fromCursor(Cursor c) {
        PatientCase p = new PatientCase();
        p.setCaseNumber(UserRepository.str(c, "case_number"));
        p.setResidentId(c.getLong(c.getColumnIndexOrThrow("resident_id")));
        p.setPatientName(UserRepository.str(c, "patient_name"));
        p.setDateAdmitted(UserRepository.str(c, "date_admitted"));
        p.setDateDischarged(UserRepository.str(c, "date_discharged"));
        p.setPatientAge(c.getInt(c.getColumnIndexOrThrow("patient_age")));
        p.setGravidity(c.getInt(c.getColumnIndexOrThrow("gravidity")));
        p.setParity(c.getInt(c.getColumnIndexOrThrow("parity")));
        p.setTpal(UserRepository.str(c, "tpal"));
        p.setCategory(UserRepository.str(c, "category"));
        p.setDiagnosis(UserRepository.str(c, "diagnosis"));
        p.setIndication(UserRepository.str(c, "indication"));
        p.setProcedure(UserRepository.str(c, "procedure_name"));
        p.setProcedureDate(UserRepository.str(c, "procedure_date"));
        p.setAnesthesia(UserRepository.str(c, "anesthesia"));
        p.setOutcome(UserRepository.str(c, "outcome"));
        p.setResidentRole(UserRepository.str(c, "resident_role"));
        p.setRotation(UserRepository.str(c, "rotation"));
        p.setStatus(UserRepository.str(c, "status"));
        p.setComplexity(UserRepository.str(c, "complexity"));
        p.setRemarks(UserRepository.str(c, "remarks"));
        p.setReviewerId(c.getLong(c.getColumnIndexOrThrow("reviewer_id")));
        p.setDateReviewed(UserRepository.str(c, "date_reviewed"));
        p.setCreatedAt(c.getLong(c.getColumnIndexOrThrow("created_at")));
        p.setUpdatedAt(c.getLong(c.getColumnIndexOrThrow("updated_at")));
        return p;
    }

    static ContentValues toValues(PatientCase p) {
        ContentValues cv = new ContentValues();
        cv.put("case_number", p.getCaseNumber());
        cv.put("resident_id", p.getResidentId());
        cv.put("patient_name", p.getPatientName());
        cv.put("date_admitted", p.getDateAdmitted());
        cv.put("date_discharged", p.getDateDischarged());
        cv.put("patient_age", p.getPatientAge());
        cv.put("gravidity", p.getGravidity());
        cv.put("parity", p.getParity());
        cv.put("tpal", p.getTpal());
        cv.put("category", p.getCategory());
        cv.put("diagnosis", p.getDiagnosis());
        cv.put("indication", p.getIndication());
        cv.put("procedure_name", p.getProcedure());
        cv.put("procedure_date", p.getProcedureDate());
        cv.put("anesthesia", p.getAnesthesia());
        cv.put("outcome", p.getOutcome());
        cv.put("resident_role", p.getResidentRole());
        cv.put("rotation", p.getRotation());
        cv.put("status", p.getStatus());
        cv.put("complexity", p.getComplexity());
        cv.put("remarks", p.getRemarks());
        cv.put("reviewer_id", p.getReviewerId());
        cv.put("date_reviewed", p.getDateReviewed());
        cv.put("created_at", p.getCreatedAt());
        cv.put("updated_at", p.getUpdatedAt());
        return cv;
    }
}
