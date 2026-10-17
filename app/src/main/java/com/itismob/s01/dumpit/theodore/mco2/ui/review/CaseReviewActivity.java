package com.itismob.s01.dumpit.theodore.mco2.ui.review;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.data.CaseRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.SessionManager;
import com.itismob.s01.dumpit.theodore.mco2.data.UserRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.ui.attending.AttUi;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.StatusBadge;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;
import com.itismob.s01.dumpit.theodore.mco2.util.DateUtils;
import com.itismob.s01.dumpit.theodore.mco2.util.ReviewValidator;

import java.util.Arrays;

/**
 * Attending Review (owner: Chiuten). Shows the resident's case log (never the patient's name)
 * and, for a pending case of one of the logged-in attending's residents, the review form:
 * complexity, approve / flag for revision, and comments (required when flagging).
 * Any other case is shown read-only with its existing decision.
 */
public class CaseReviewActivity extends AppCompatActivity {

    public static final String EXTRA_CASE_NUMBER = "case_number";

    private CaseRepository cases;
    private UserRepository users;
    private PatientCase patientCase;
    private User resident;
    private User attending;

    private TextInputLayout complexityTil, decisionTil, commentsTil;
    private MaterialAutoCompleteTextView complexityAc, decisionAc;
    private TextInputEditText commentsEt;

    /** The dropdown choices, as the constants the repository stores. */
    private String chosenComplexity = "";
    private String chosenStatus = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtils.enableEdgeToEdge(this);
        setContentView(R.layout.activity_case_review);
        UiUtils.setupScreen(this, getString(R.string.review_title), true);

        // 1. Load the case, its resident and the logged-in attending.
        cases = new CaseRepository(this);
        users = new UserRepository(this);
        String caseNumber = getIntent().getStringExtra(EXTRA_CASE_NUMBER);
        patientCase = caseNumber == null ? null : cases.getCase(caseNumber);
        attending = users.getUser(new SessionManager(this).getUserId());
        resident = patientCase == null ? null : users.getUser(patientCase.getResidentId());
        if (patientCase == null || resident == null || attending == null) {
            Toast.makeText(this, R.string.review_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // 2. Show the case log, then either the form or the read-only decision.
        bindHeader();
        bindCaseLog();
        if (canReview()) bindForm();
        else bindDecision();
    }

    /** Only the resident's own supervising attending may submit, and only while the case is pending. */
    private boolean canReview() {
        return patientCase.isPending() && attending.isAttending()
                && resident.getAttendingId() == attending.getId();
    }

    // ---- case log -----------------------------------------------------------------------

    private void bindHeader() {
        ((TextView) findViewById(R.id.caseNumberTv)).setText(getString(R.string.case_number_fmt, patientCase.getCaseNumber()));
        ((TextView) findViewById(R.id.procedureTv)).setText(patientCase.getProcedure());
        StatusBadge.applyStatus(findViewById(R.id.statusTv), patientCase.getStatus());
        StatusBadge.applyComplexity(findViewById(R.id.complexityTv), patientCase.getComplexity());

        ((TextView) findViewById(R.id.residentNameTv)).setText(resident.getDisplayName());
        String rotation = resident.getRotation();
        ((TextView) findViewById(R.id.residentDetailTv)).setText(rotation == null || rotation.isEmpty()
                ? getString(R.string.review_resident_no_rotation_fmt, resident.getYearLevel())
                : getString(R.string.review_resident_detail_fmt, resident.getYearLevel(), rotation));
        AttUi.bindAvatar(findViewById(R.id.residentAvatar), resident);
    }

    /** Clinical fields only, in section cards. The patient's name is deliberately not shown. */
    private void bindCaseLog() {
        PatientCase c = patientCase;
        ViewGroup patient = findViewById(R.id.patientLl);
        AttUi.addField(patient, getString(R.string.review_field_age), getString(R.string.review_field_age_fmt, c.getPatientAge()));
        AttUi.addField(patient, getString(R.string.review_field_gravidity), String.valueOf(c.getGravidity()));
        AttUi.addField(patient, getString(R.string.review_field_parity), String.valueOf(c.getParity()));
        AttUi.addField(patient, getString(R.string.review_field_tpal), c.getTpal());

        ViewGroup admission = findViewById(R.id.admissionLl);
        AttUi.addField(admission, getString(R.string.review_field_admitted), DateUtils.display(c.getDateAdmitted()));
        AttUi.addField(admission, getString(R.string.review_field_discharged), DateUtils.display(c.getDateDischarged()));

        ViewGroup diagnosis = findViewById(R.id.diagnosisLl);
        AttUi.addField(diagnosis, getString(R.string.review_field_category), c.getCategory());
        AttUi.addField(diagnosis, getString(R.string.review_field_diagnosis), c.getDiagnosis());
        AttUi.addField(diagnosis, getString(R.string.review_field_indication), c.getIndication());

        ViewGroup procedure = findViewById(R.id.procedureLl);
        AttUi.addField(procedure, getString(R.string.review_field_procedure), c.getProcedure());
        AttUi.addField(procedure, getString(R.string.review_field_procedure_date), DateUtils.display(c.getProcedureDate()));
        AttUi.addField(procedure, getString(R.string.review_field_anesthesia), c.getAnesthesia());
        AttUi.addField(procedure, getString(R.string.review_field_role), c.getResidentRole());
        AttUi.addField(procedure, getString(R.string.review_field_rotation), c.getRotation());

        AttUi.addField((ViewGroup) findViewById(R.id.outcomeLl), getString(R.string.review_field_outcome), c.getOutcome());
    }

    // ---- review form --------------------------------------------------------------------

    private void bindForm() {
        findViewById(R.id.reviewFormCard).setVisibility(View.VISIBLE);
        complexityTil = findViewById(R.id.complexityTil);
        decisionTil = findViewById(R.id.decisionTil);
        commentsTil = findViewById(R.id.commentsTil);
        complexityAc = findViewById(R.id.complexityAc);
        decisionAc = findViewById(R.id.decisionAc);
        commentsEt = findViewById(R.id.commentsEt);

        // 1. Dropdowns map the visible words to the stored constants.
        String complex = getString(R.string.review_option_complex);
        String routine = getString(R.string.review_option_routine);
        String approve = getString(R.string.review_option_approve);
        String flag = getString(R.string.review_option_flag);
        UiUtils.setDropdown(complexityAc, Arrays.asList(complex, routine));
        UiUtils.setDropdown(decisionAc, Arrays.asList(approve, flag));
        complexityAc.setOnItemClickListener((parent, v, position, id) -> {
            chosenComplexity = position == 0 ? PatientCase.COMPLEXITY_COMPLEX : PatientCase.COMPLEXITY_ROUTINE;
            complexityTil.setError(null);
        });
        decisionAc.setOnItemClickListener((parent, v, position, id) -> {
            chosenStatus = position == 0 ? PatientCase.STATUS_APPROVED : PatientCase.STATUS_FLAGGED;
            decisionTil.setError(null);
            commentsTil.setError(null);
        });

        // 2. Submit asks for confirmation first.
        findViewById(R.id.submitBtn).setOnClickListener(v -> trySubmit());
    }

    private void trySubmit() {
        // 1. Validate: both dropdowns chosen, comments when flagging.
        String comments = commentsEt.getText() == null ? "" : commentsEt.getText().toString().trim();
        ReviewValidator.Problem problem = ReviewValidator.check(chosenComplexity, chosenStatus, comments);
        complexityTil.setError(problem == ReviewValidator.Problem.COMPLEXITY_MISSING
                ? getString(R.string.review_error_complexity) : null);
        decisionTil.setError(problem == ReviewValidator.Problem.STATUS_MISSING
                ? getString(R.string.review_error_decision) : null);
        commentsTil.setError(problem == ReviewValidator.Problem.COMMENTS_REQUIRED
                ? getString(R.string.review_error_comments) : null);
        if (problem != ReviewValidator.Problem.NONE) return;

        // 2. Confirm, then save.
        boolean approved = PatientCase.STATUS_APPROVED.equals(chosenStatus);
        String decisionWord = getString(approved ? R.string.status_approved : R.string.status_flagged);
        String complexityWord = getString(PatientCase.COMPLEXITY_COMPLEX.equals(chosenComplexity)
                ? R.string.complexity_complex : R.string.complexity_routine);
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.review_confirm_title)
                .setMessage(getString(R.string.review_confirm_message_fmt, patientCase.getCaseNumber(),
                        decisionWord, complexityWord, resident.getDisplayName()))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.review_confirm_yes, (d, w) -> submit(comments))
                .show();
    }

    private void submit(String comments) {
        // 1. Save (this also notifies the resident), 2. tell the attending, 3. leave.
        cases.reviewCase(patientCase.getCaseNumber(), chosenComplexity, chosenStatus, comments, attending.getId());
        Toast.makeText(this, getString(R.string.review_submitted_fmt, resident.getDisplayName()), Toast.LENGTH_LONG).show();
        finish();
    }

    // ---- read-only decision -------------------------------------------------------------

    private void bindDecision() {
        findViewById(R.id.decisionCard).setVisibility(View.VISIBLE);
        TextView note = findViewById(R.id.decisionNoteTv);
        ViewGroup box = findViewById(R.id.decisionLl);

        if (patientCase.isPending()) {
            // Not this attending's resident (e.g. opened by an admin): explain who can review it.
            User supervisor = resident.getAttendingId() == 0 ? null : users.getUser(resident.getAttendingId());
            note.setText(supervisor == null ? getString(R.string.review_waiting_note_unassigned)
                    : getString(R.string.review_waiting_note, supervisor.getDisplayName()));
            return;
        }
        // Already reviewed: who, when, and what they said.
        User reviewer = users.getUser(patientCase.getReviewerId());
        note.setText(getString(R.string.review_decision_by_fmt,
                reviewer == null ? "—" : reviewer.getDisplayName(), DateUtils.display(patientCase.getDateReviewed())));
        String remarks = patientCase.getRemarks();
        AttUi.addField(box, getString(R.string.review_decision_comments),
                remarks == null || remarks.isEmpty() ? getString(R.string.review_decision_no_comments) : remarks);
    }
}
