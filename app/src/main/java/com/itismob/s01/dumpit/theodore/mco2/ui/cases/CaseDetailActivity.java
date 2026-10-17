package com.itismob.s01.dumpit.theodore.mco2.ui.cases;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.data.CaseRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.SessionManager;
import com.itismob.s01.dumpit.theodore.mco2.data.UserRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.CaseEdit;
import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.StatusBadge;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;
import com.itismob.s01.dumpit.theodore.mco2.ui.review.CaseReviewActivity;
import com.itismob.s01.dumpit.theodore.mco2.util.CaseValidator;
import com.itismob.s01.dumpit.theodore.mco2.util.DateUtils;

import java.util.List;
import java.util.Map;

/**
 * Case Details + Edit History (owner: Estrella). The complete record in section cards.
 * The patient name is shown only to the resident who owns the case. The owner gets an
 * "Edit case" button while the case is pending or flagged; the supervising attending gets
 * "Review case" while it is pending.
 */
public class CaseDetailActivity extends AppCompatActivity {

    public static final String EXTRA_CASE_NUMBER = "case_number";

    private static final String FIELD_PATIENT_NAME = "Patient Name";   // as written by CaseDiff

    private String caseNumber;
    private CaseRepository cases;
    private UserRepository users;
    private User viewer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtils.enableEdgeToEdge(this);
        setContentView(R.layout.activity_case_detail);
        UiUtils.setupScreen(this, getString(R.string.cases_detail_title), true);

        caseNumber = getIntent().getStringExtra(EXTRA_CASE_NUMBER);
        cases = new CaseRepository(this);
        users = new UserRepository(this);
        viewer = users.getUser(new SessionManager(this).getUserId());
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    /** Reads the case again (it may have just been edited or reviewed) and redraws every card. */
    private void load() {
        PatientCase c = caseNumber == null ? null : cases.getCase(caseNumber);
        if (c == null || viewer == null) {
            Toast.makeText(this, R.string.cases_not_found, Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        // 1. Who is looking? This decides what is visible (patient name) and which button shows.
        boolean isOwner = viewer.isResident() && c.getResidentId() == viewer.getId();
        User resident = users.getUser(c.getResidentId());
        boolean supervises = viewer.isAttending() && resident != null && resident.getAttendingId() == viewer.getId();
        Map<Long, String> names = UiUtils.nameMap(users.getAllUsers());

        // 2. Cards, top to bottom.
        showSummary(c);
        showRemarks(c, names);
        showCaseCard(c, isOwner, names);
        showPatientCard(c, isOwner);
        showAdmissionCard(c);
        showClinicalCard(c);
        showHistory(c, isOwner);
        showAction(c, isOwner, supervises);
    }

    // ---- cards ---------------------------------------------------------------------------

    private void showSummary(PatientCase c) {
        ((TextView) findViewById(R.id.detailCaseNumberTv)).setText(getString(R.string.case_number_fmt, c.getCaseNumber()));
        StatusBadge.applyStatus(findViewById(R.id.detailStatusTv), c.getStatus());
        StatusBadge.applyComplexity(findViewById(R.id.detailComplexityTv), c.getComplexity());
        ((TextView) findViewById(R.id.detailProcedureTv)).setText(c.getProcedure());
        ((TextView) findViewById(R.id.detailSubtitleTv)).setText(getString(R.string.case_date_role_fmt,
                DateUtils.display(c.getProcedureDate()), c.getResidentRole()));
    }

    /** The attending's remarks; red-ish when the case was flagged for revision. Hidden while pending. */
    private void showRemarks(PatientCase c, Map<Long, String> names) {
        MaterialCardView card = findViewById(R.id.detailRemarksCard);
        if (c.isPending()) {
            card.setVisibility(View.GONE);
            return;
        }
        card.setVisibility(View.VISIBLE);
        boolean flagged = c.isFlagged();
        int accent = ContextCompat.getColor(this, flagged ? R.color.status_flagged : R.color.status_approved);
        card.setCardBackgroundColor(ContextCompat.getColor(this,
                flagged ? R.color.status_flagged_bg : R.color.status_approved_bg));

        ImageView icon = findViewById(R.id.detailRemarksIconIv);
        icon.setImageResource(flagged ? R.drawable.ic_flag : R.drawable.ic_check_circle);
        ImageViewCompat.setImageTintList(icon, android.content.res.ColorStateList.valueOf(accent));

        TextView title = findViewById(R.id.detailRemarksTitleTv);
        title.setText(flagged ? R.string.cases_remarks_flagged_title : R.string.cases_remarks_approved_title);
        title.setTextColor(accent);

        String remarks = c.getRemarks() == null ? "" : c.getRemarks().trim();
        ((TextView) findViewById(R.id.detailRemarksTv)).setText(remarks.isEmpty() ? getString(R.string.cases_remarks_none) : remarks);

        TextView reviewer = findViewById(R.id.detailReviewerTv);
        if (c.getReviewerId() != 0) {
            reviewer.setVisibility(View.VISIBLE);
            String name = names.get(c.getReviewerId());
            reviewer.setText(getString(R.string.cases_reviewed_fmt, name == null ? "—" : name,
                    DateUtils.display(c.getDateReviewed())));
        } else {
            reviewer.setVisibility(View.GONE);
        }
    }

    private void showCaseCard(PatientCase c, boolean isOwner, Map<Long, String> names) {
        LinearLayout rows = findViewById(R.id.detailCaseRows);
        rows.removeAllViews();
        if (!isOwner) {                                   // attendings and admins need to know whose case it is
            String name = names.get(c.getResidentId());
            addRow(rows, R.string.cases_row_resident, name == null ? "—" : name);
        }
        addRow(rows, R.string.cases_row_category, PatientCase.CATEGORY_GYN.equals(c.getCategory())
                ? getString(R.string.cases_category_gyn) : getString(R.string.cases_category_ob));
        addRow(rows, R.string.cases_row_rotation, c.getRotation());
        addRow(rows, R.string.cases_row_role, c.getResidentRole());
        addRow(rows, R.string.cases_row_logged, DateUtils.displayDateTime(c.getCreatedAt()));
    }

    private void showPatientCard(PatientCase c, boolean isOwner) {
        LinearLayout rows = findViewById(R.id.detailPatientRows);
        rows.removeAllViews();
        // Privacy: the name is added to the screen only for the owning resident.
        if (isOwner) addRow(rows, R.string.cases_row_patient_name, c.getPatientName());
        addRow(rows, R.string.cases_row_age, String.valueOf(c.getPatientAge()));
        addRow(rows, R.string.cases_row_gravidity, String.valueOf(c.getGravidity()));
        addRow(rows, R.string.cases_row_parity, String.valueOf(c.getParity()));
        addRow(rows, R.string.cases_row_tpal, c.getTpal());
        findViewById(R.id.detailPatientNoteTv).setVisibility(isOwner ? View.GONE : View.VISIBLE);
    }

    private void showAdmissionCard(PatientCase c) {
        LinearLayout rows = findViewById(R.id.detailAdmissionRows);
        rows.removeAllViews();
        addRow(rows, R.string.cases_row_admitted, DateUtils.display(c.getDateAdmitted()));
        boolean discharged = c.getDateDischarged() != null && !c.getDateDischarged().isEmpty();
        addRow(rows, R.string.cases_row_discharged,
                discharged ? DateUtils.display(c.getDateDischarged()) : getString(R.string.cases_not_discharged));
        if (discharged) {
            int days = (int) DateUtils.daysBetween(c.getDateAdmitted(), c.getDateDischarged());
            addRow(rows, R.string.cases_row_stay, getResources().getQuantityString(R.plurals.cases_stay, days, days));
        }
    }

    private void showClinicalCard(PatientCase c) {
        LinearLayout rows = findViewById(R.id.detailClinicalRows);
        rows.removeAllViews();
        addRow(rows, R.string.cases_row_diagnosis, c.getDiagnosis());
        addRow(rows, R.string.cases_row_indication, c.getIndication());
        addRow(rows, R.string.cases_row_procedure, c.getProcedure());
        addRow(rows, R.string.cases_row_procedure_date, DateUtils.display(c.getProcedureDate()));
        addRow(rows, R.string.cases_row_anesthesia, c.getAnesthesia());
        // An empty outcome means histopathology is still pending: say so, in the warning colour.
        boolean incomplete = CaseValidator.isIncomplete(c.getOutcome());
        TextView outcome = addRow(rows, R.string.cases_row_outcome,
                incomplete ? getString(R.string.cases_outcome_pending) : c.getOutcome());
        if (incomplete) outcome.setTextColor(ContextCompat.getColor(this, R.color.status_pending));
    }

    private void showHistory(PatientCase c, boolean isOwner) {
        LinearLayout list = findViewById(R.id.detailHistoryContainer);
        list.removeAllViews();
        List<CaseEdit> edits = cases.getEditHistory(c.getCaseNumber());
        findViewById(R.id.detailHistoryEmptyTv).setVisibility(edits.isEmpty() ? View.VISIBLE : View.GONE);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (CaseEdit e : edits) {
            View row = inflater.inflate(R.layout.item_edit_history, list, false);
            ((TextView) row.findViewById(R.id.editFieldTv)).setText(e.getField());
            // Privacy: earlier patient names are part of the history, so only the owner may read them.
            boolean hide = FIELD_PATIENT_NAME.equals(e.getField()) && !isOwner;
            String from = hide ? getString(R.string.cases_history_hidden) : valueOrEmpty(e.getOldValue());
            String to = hide ? getString(R.string.cases_history_hidden) : valueOrEmpty(e.getNewValue());
            ((TextView) row.findViewById(R.id.editChangeTv)).setText(getString(R.string.cases_history_change_fmt, from, to));
            ((TextView) row.findViewById(R.id.editWhenTv)).setText(DateUtils.displayDateTime(e.getEditedAt()));
            list.addView(row);
        }
    }

    /** One floating, labelled action: Edit (owner) or Review (supervising attending). */
    private void showAction(PatientCase c, boolean isOwner, boolean supervises) {
        ExtendedFloatingActionButton fab = findViewById(R.id.detailActionFab);
        if (isOwner && c.isEditable()) {
            fab.setText(R.string.cases_action_edit);
            fab.setIconResource(R.drawable.ic_edit);
            fab.setOnClickListener(v -> {
                Intent intent = new Intent(this, CaseFormActivity.class);
                intent.putExtra(CaseFormActivity.EXTRA_CASE_NUMBER, c.getCaseNumber());
                startActivity(intent);
            });
            fab.setVisibility(View.VISIBLE);
        } else if (supervises && c.isPending()) {
            fab.setText(R.string.cases_action_review);
            fab.setIconResource(R.drawable.ic_review);
            fab.setOnClickListener(v -> {
                Intent intent = new Intent(this, CaseReviewActivity.class);
                intent.putExtra(CaseReviewActivity.EXTRA_CASE_NUMBER, c.getCaseNumber());
                startActivity(intent);
            });
            fab.setVisibility(View.VISIBLE);
        } else {
            fab.setVisibility(View.GONE);
        }
    }

    // ---- helpers -------------------------------------------------------------------------

    private TextView addRow(LinearLayout container, int labelRes, String value) {
        View row = LayoutInflater.from(this).inflate(R.layout.item_case_detail_row, container, false);
        ((TextView) row.findViewById(R.id.rowLabelTv)).setText(labelRes);
        TextView valueTv = row.findViewById(R.id.rowValueTv);
        valueTv.setText(value == null || value.isEmpty() ? "—" : value);
        container.addView(row);
        return valueTv;
    }

    private String valueOrEmpty(String v) {
        return v == null || v.isEmpty() ? getString(R.string.cases_history_empty_value) : v;
    }
}
