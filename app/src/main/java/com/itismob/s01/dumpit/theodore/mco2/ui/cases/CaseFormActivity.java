package com.itismob.s01.dumpit.theodore.mco2.ui.cases;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AutoCompleteTextView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.data.CaseRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.ReferenceRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.SessionManager;
import com.itismob.s01.dumpit.theodore.mco2.data.UserRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;
import com.itismob.s01.dumpit.theodore.mco2.util.CaseValidator;
import com.itismob.s01.dumpit.theodore.mco2.util.DateUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

/**
 * Patient Case Log – New / Edit (owner: Estrella). One form, grouped into section cards,
 * for logging a new case or editing one that is still pending or flagged for revision
 * (pass {@link #EXTRA_CASE_NUMBER}). The rules live in {@link CaseValidator}; the Case
 * Ownership Lock is enforced by {@link CaseRepository#insertCase}.
 */
public class CaseFormActivity extends AppCompatActivity {

    public static final String EXTRA_CASE_NUMBER = "case_number";

    private static final String STATE_INPUT = "input";
    private static final String STATE_BASELINE = "baseline";

    private CaseRepository cases;
    private ReferenceRepository refs;
    private User me;
    private PatientCase editing;                 // null when logging a new case
    private boolean wasFlagged;
    private String baseline = "";                // form contents when it opened, to spot unsaved changes

    private ScrollView formScroll;
    private View formContent;
    private TextInputLayout caseNumberTil, patientNameTil, ageTil, gravidityTil, parityTil;
    private TextInputEditText caseNumberEt, patientNameEt, ageEt, gravidityEt, parityEt;
    private TextInputEditText tEt, pEt, aEt, lEt;
    private TextView tpalErrorTv, tpalWarningTv, categoryHintTv;
    private ChipGroup categoryCg;
    private Chip obChip, gynChip;
    private boolean categoryAutoSet;
    private DateField admitted, discharged, procedureDate;
    private DropdownField rotationField, diagnosisField, indicationField, procedureField,
            anesthesiaField, outcomeField, roleField;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        cases = new CaseRepository(this);
        refs = new ReferenceRepository(this);

        // 1. Who is logging, and (when editing) are they allowed to edit this case?
        me = new UserRepository(this).getUser(new SessionManager(this).getUserId());
        if (me == null || !me.isResident()) {
            Toast.makeText(this, R.string.form_error_not_resident, Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        String number = getIntent().getStringExtra(EXTRA_CASE_NUMBER);
        if (number != null) {
            editing = cases.getCase(number);
            if (editing == null || editing.getResidentId() != me.getId() || !editing.isEditable()) {
                Toast.makeText(this, R.string.form_error_not_editable, Toast.LENGTH_LONG).show();
                finish();
                return;
            }
            wasFlagged = editing.isFlagged();
        }

        UiUtils.enableEdgeToEdge(this);
        setContentView(R.layout.activity_case_form);
        UiUtils.setupScreen(this, getString(editing == null ? R.string.form_title_new : R.string.form_title_edit), true);

        // 2. Build the form: fields, dropdowns, date pickers.
        findViews();
        buildDropdowns();
        buildDateFields();
        wireInputs();

        // 3. Fill it: from a saved rotation state, the case being edited, or a blank form.
        if (savedInstanceState != null && savedInstanceState.getStringArray(STATE_INPUT) != null) {
            fillForm(unpack(savedInstanceState.getStringArray(STATE_INPUT)));
            baseline = savedInstanceState.getString(STATE_BASELINE, "");
        } else {
            fillForm(editing == null ? blankInput() : inputFromCase(editing));
            baseline = signature();
        }
        showRevisionBanner();

        // 4. Buttons and the "discard changes?" guard on Back.
        MaterialButton saveBtn = findViewById(R.id.formSaveBtn);
        saveBtn.setText(editing == null ? R.string.form_save_new
                : wasFlagged ? R.string.form_save_resubmit : R.string.form_save_edit);
        saveBtn.setOnClickListener(v -> save());
        findViewById(R.id.formCancelBtn).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (signature().equals(baseline)) {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                    return;
                }
                new MaterialAlertDialogBuilder(CaseFormActivity.this)
                        .setTitle(R.string.form_discard_title)
                        .setMessage(R.string.form_discard_message)
                        .setNegativeButton(R.string.form_discard_keep, null)
                        .setPositiveButton(R.string.form_discard_confirm, (d, w) -> {
                            setEnabled(false);
                            getOnBackPressedDispatcher().onBackPressed();
                        })
                        .show();
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (caseNumberEt == null) return;
        outState.putStringArray(STATE_INPUT, pack(buildInput()));
        outState.putString(STATE_BASELINE, baseline);
    }

    // ---- building the screen -------------------------------------------------------------

    private void findViews() {
        formScroll = findViewById(R.id.formScroll);
        formContent = findViewById(R.id.formContent);
        caseNumberTil = findViewById(R.id.formCaseNumberTil);
        caseNumberEt = findViewById(R.id.formCaseNumberEt);
        patientNameTil = findViewById(R.id.formPatientNameTil);
        patientNameEt = findViewById(R.id.formPatientNameEt);
        ageTil = findViewById(R.id.formAgeTil);
        ageEt = findViewById(R.id.formAgeEt);
        gravidityTil = findViewById(R.id.formGravidityTil);
        gravidityEt = findViewById(R.id.formGravidityEt);
        parityTil = findViewById(R.id.formParityTil);
        parityEt = findViewById(R.id.formParityEt);
        tEt = findViewById(R.id.formTEt);
        pEt = findViewById(R.id.formPEt);
        aEt = findViewById(R.id.formAEt);
        lEt = findViewById(R.id.formLEt);
        tpalErrorTv = findViewById(R.id.formTpalErrorTv);
        tpalWarningTv = findViewById(R.id.formTpalWarningTv);
        categoryHintTv = findViewById(R.id.formCategoryHintTv);
        categoryCg = findViewById(R.id.formCategoryCg);
        obChip = findViewById(R.id.formChipOb);
        gynChip = findViewById(R.id.formChipGyn);
    }

    private void buildDropdowns() {
        rotationField = new DropdownField(R.id.formRotationSlot, R.string.form_hint_rotation, refs.getRotations(), false);
        diagnosisField = new DropdownField(R.id.formDiagnosisSlot, R.string.form_hint_diagnosis, refs.getDiagnoses(), true);
        indicationField = new DropdownField(R.id.formIndicationSlot, R.string.form_hint_indication, refs.getIndications(), true);
        procedureField = new DropdownField(R.id.formProcedureSlot, R.string.form_hint_procedure, refs.getProcedures(), true);
        anesthesiaField = new DropdownField(R.id.formAnesthesiaSlot, R.string.form_hint_anesthesia, refs.getAnesthesiaTypes(), true);
        outcomeField = new DropdownField(R.id.formOutcomeSlot, R.string.form_hint_outcome, refs.getOutcomes(), true);
        roleField = new DropdownField(R.id.formRoleSlot, R.string.form_hint_role, refs.getResidentRoles(), false);
        outcomeField.til.setHelperText(getString(R.string.form_help_outcome));
        // The category follows the procedure.
        procedureField.onChange = this::applyProcedureCategory;
    }

    private void buildDateFields() {
        admitted = new DateField(R.id.formAdmittedTil, R.id.formAdmittedEt, R.string.form_picker_admitted, false);
        discharged = new DateField(R.id.formDischargedTil, R.id.formDischargedEt, R.string.form_picker_discharged, true);
        procedureDate = new DateField(R.id.formProcedureDateTil, R.id.formProcedureDateEt, R.string.form_picker_procedure, false);
    }

    /** Clears an error as soon as the user types, and checks the ownership lock when the case number loses focus. */
    private void wireInputs() {
        clearOnType(caseNumberTil, caseNumberEt);
        clearOnType(patientNameTil, patientNameEt);
        clearOnType(ageTil, ageEt);
        clearOnType(gravidityTil, gravidityEt);
        clearOnType(parityTil, parityEt);
        for (TextInputEditText et : new TextInputEditText[]{tEt, pEt, aEt, lEt}) {
            et.addTextChangedListener(new SimpleWatcher(() -> tpalErrorTv.setVisibility(View.GONE)));
        }
        for (TextInputEditText et : new TextInputEditText[]{gravidityEt, parityEt, tEt, pEt, aEt, lEt}) {
            et.addTextChangedListener(new SimpleWatcher(this::refreshTpalWarning));
        }
        caseNumberEt.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) checkOwnershipLock();
        });
        if (editing != null) {
            caseNumberTil.setEnabled(false);
            caseNumberTil.setHelperText(getString(R.string.form_help_case_number_locked));
        }
    }

    private void showRevisionBanner() {
        if (!wasFlagged) return;
        UserRepository users = new UserRepository(this);
        User reviewer = users.getUser(editing.getReviewerId());
        String remarks = editing.getRemarks();
        String text = reviewer == null
                ? remarks
                : getString(R.string.form_revision_remarks_fmt, remarks, reviewer.getDisplayName(),
                        DateUtils.display(editing.getDateReviewed()));
        ((TextView) findViewById(R.id.formRemarksTv)).setText(text);
        findViewById(R.id.formRevisionCard).setVisibility(View.VISIBLE);
    }

    // ---- reading and filling the form ------------------------------------------------------

    private CaseValidator.Input blankInput() {
        CaseValidator.Input in = new CaseValidator.Input();
        in.caseNumber = cases.generateNextCaseNumber();
        in.rotation = me.getRotation() == null ? "" : me.getRotation();       // default: the resident's rotation
        return in;
    }

    private CaseValidator.Input inputFromCase(PatientCase c) {
        CaseValidator.Input in = new CaseValidator.Input();
        in.caseNumber = c.getCaseNumber();
        in.patientName = c.getPatientName();
        in.age = String.valueOf(c.getPatientAge());
        in.gravidity = String.valueOf(c.getGravidity());
        in.parity = String.valueOf(c.getParity());
        String[] tpal = CaseValidator.splitTpal(c.getTpal());
        in.t = tpal[0];
        in.p = tpal[1];
        in.a = tpal[2];
        in.l = tpal[3];
        in.dateAdmitted = c.getDateAdmitted();
        in.dateDischarged = c.getDateDischarged();
        in.category = c.getCategory();
        in.diagnosis = c.getDiagnosis();
        in.indication = c.getIndication();
        in.procedure = c.getProcedure();
        in.procedureDate = c.getProcedureDate();
        in.anesthesia = c.getAnesthesia();
        in.outcome = c.getOutcome();
        in.role = c.getResidentRole();
        in.rotation = c.getRotation();
        return in;
    }

    /** What the user has typed and picked right now. */
    private CaseValidator.Input buildInput() {
        CaseValidator.Input in = new CaseValidator.Input();
        in.caseNumber = text(caseNumberEt);
        in.patientName = text(patientNameEt);
        in.age = text(ageEt);
        in.gravidity = text(gravidityEt);
        in.parity = text(parityEt);
        in.t = text(tEt);
        in.p = text(pEt);
        in.a = text(aEt);
        in.l = text(lEt);
        in.dateAdmitted = admitted.iso;
        in.dateDischarged = discharged.iso;
        in.category = checkedCategory();
        in.diagnosis = diagnosisField.value();
        in.indication = indicationField.value();
        in.procedure = procedureField.value();
        in.procedureDate = procedureDate.iso;
        in.anesthesia = anesthesiaField.value();
        in.outcome = outcomeField.value();
        in.role = roleField.value();
        in.rotation = rotationField.value();
        return in;
    }

    private void fillForm(CaseValidator.Input in) {
        caseNumberEt.setText(in.caseNumber);
        patientNameEt.setText(in.patientName);
        ageEt.setText(in.age);
        gravidityEt.setText(in.gravidity);
        parityEt.setText(in.parity);
        tEt.setText(in.t);
        pEt.setText(in.p);
        aEt.setText(in.a);
        lEt.setText(in.l);
        admitted.set(in.dateAdmitted);
        discharged.set(in.dateDischarged);
        procedureDate.set(in.procedureDate);
        diagnosisField.setValue(in.diagnosis);
        indicationField.setValue(in.indication);
        procedureField.setValue(in.procedure);
        anesthesiaField.setValue(in.anesthesia);
        outcomeField.setValue(in.outcome);
        roleField.setValue(in.role);
        rotationField.setValue(in.rotation);
        applyProcedureCategory();
        if (procedureField.isOthers()) setCategory(in.category);    // not on the list: keep the saved choice
        refreshTpalWarning();
    }

    private static String[] pack(CaseValidator.Input in) {
        return new String[]{in.caseNumber, in.patientName, in.age, in.gravidity, in.parity, in.t, in.p, in.a, in.l,
                in.dateAdmitted, in.dateDischarged, in.category, in.diagnosis, in.indication, in.procedure,
                in.procedureDate, in.anesthesia, in.outcome, in.role, in.rotation};
    }

    private static CaseValidator.Input unpack(String[] v) {
        CaseValidator.Input in = new CaseValidator.Input();
        in.caseNumber = v[0];
        in.patientName = v[1];
        in.age = v[2];
        in.gravidity = v[3];
        in.parity = v[4];
        in.t = v[5];
        in.p = v[6];
        in.a = v[7];
        in.l = v[8];
        in.dateAdmitted = v[9];
        in.dateDischarged = v[10];
        in.category = v[11];
        in.diagnosis = v[12];
        in.indication = v[13];
        in.procedure = v[14];
        in.procedureDate = v[15];
        in.anesthesia = v[16];
        in.outcome = v[17];
        in.role = v[18];
        in.rotation = v[19];
        return in;
    }

    /** One string for the whole form, used to tell whether anything changed. */
    private String signature() {
        return String.join("\u0001", pack(buildInput()));
    }

    // ---- category, TPAL, ownership lock ----------------------------------------------------

    /** OB / GYN follows the chosen procedure; for an "Others" procedure the resident picks it. */
    private void applyProcedureCategory() {
        categoryHintTv.setTextColor(ContextCompat.getColor(this, R.color.mv_text_muted));
        String procedure = procedureField.selected();
        if (procedure.isEmpty()) {
            setCategory("");
            lockCategory(true);
            categoryHintTv.setText(R.string.form_category_wait);
        } else if (procedureField.isOthers()) {
            if (categoryAutoSet) setCategory("");
            categoryAutoSet = false;
            lockCategory(false);
            categoryHintTv.setText(R.string.form_category_pick);
        } else {
            setCategory(refs.getProcedureCategory(procedure));
            categoryAutoSet = true;
            lockCategory(true);
            categoryHintTv.setText(R.string.form_category_auto);
        }
    }

    private void lockCategory(boolean locked) {
        obChip.setClickable(!locked);
        gynChip.setClickable(!locked);
    }

    private void setCategory(String category) {
        if (PatientCase.CATEGORY_OB.equals(category)) obChip.setChecked(true);
        else if (PatientCase.CATEGORY_GYN.equals(category)) gynChip.setChecked(true);
        else categoryCg.clearCheck();
    }

    private String checkedCategory() {
        int id = categoryCg.getCheckedChipId();
        return id == R.id.formChipOb ? PatientCase.CATEGORY_OB : id == R.id.formChipGyn ? PatientCase.CATEGORY_GYN : "";
    }

    /** Shows a soft warning (never blocks saving) when the TPAL does not add up. */
    private void refreshTpalWarning() {
        CaseValidator.Result r = CaseValidator.validate(buildInput(), DateUtils.today());
        tpalWarningTv.setVisibility(r.getWarnings().contains(CaseValidator.Warning.TPAL_MISMATCH)
                ? View.VISIBLE : View.GONE);
    }

    /**
     * Case Ownership Lock: the first resident to log a case number owns it.
     * Returns false (and shows the error) if the number is taken.
     */
    private boolean checkOwnershipLock() {
        if (editing != null) return true;
        String number = text(caseNumberEt);
        if (number.isEmpty()) return true;
        long owner = cases.getOwnerId(number);
        if (owner == 0) return true;
        showCaseNumberTaken(owner);
        return false;
    }

    private void showCaseNumberTaken(long ownerId) {
        caseNumberTil.setError(getString(ownerId == me.getId()
                ? R.string.form_error_case_mine : R.string.form_error_case_claimed));
    }

    // ---- saving --------------------------------------------------------------------------

    private void save() {
        // 1. Check every rule; show the errors on their fields.
        clearErrors();
        CaseValidator.Input in = buildInput();
        CaseValidator.Result result = CaseValidator.validate(in, DateUtils.today());
        for (Map.Entry<String, CaseValidator.Error> e : result.getErrors().entrySet()) {
            showError(e.getKey(), e.getValue());
        }

        // 2. Case Ownership Lock (new logs only).
        boolean claimed = result.getError(CaseValidator.CASE_NUMBER) == null && !checkOwnershipLock();
        if (claimed || !result.isValid()) {
            scrollTo(claimed ? caseNumberTil : viewFor(result.getFirstErrorField()));
            Snackbar.make(formScroll, R.string.form_fix_errors, Snackbar.LENGTH_SHORT).show();
            return;
        }

        // 3. Copy the form into a case and store it.
        PatientCase c = editing != null ? editing : new PatientCase();
        c.setCaseNumber(in.caseNumber.trim());
        c.setResidentId(me.getId());
        c.setPatientName(in.patientName.trim());
        c.setPatientAge(Integer.parseInt(in.age.trim()));
        c.setGravidity(Integer.parseInt(in.gravidity.trim()));
        c.setParity(Integer.parseInt(in.parity.trim()));
        c.setTpal(CaseValidator.joinTpal(in.t, in.p, in.a, in.l));
        c.setDateAdmitted(in.dateAdmitted);
        c.setDateDischarged(in.dateDischarged);
        c.setCategory(in.category);
        c.setDiagnosis(in.diagnosis);
        c.setIndication(in.indication);
        c.setProcedure(in.procedure);
        c.setProcedureDate(in.procedureDate);
        c.setAnesthesia(in.anesthesia);
        c.setOutcome(in.outcome);
        c.setResidentRole(in.role);
        c.setRotation(in.rotation);

        if (editing == null) {
            if (!cases.insertCase(c)) {                        // someone claimed it a moment ago
                showCaseNumberTaken(cases.getOwnerId(c.getCaseNumber()));
                scrollTo(caseNumberTil);
                return;
            }
            Toast.makeText(this, R.string.form_saved_new, Toast.LENGTH_LONG).show();
        } else {
            if (cases.updateCase(c, me.getId()) == 0) {
                Toast.makeText(this, R.string.form_no_changes, Toast.LENGTH_SHORT).show();
                if (wasFlagged) return;                        // still needs changes before it can be resubmitted
            } else {
                Toast.makeText(this, wasFlagged ? R.string.form_saved_resubmit : R.string.form_saved_edit,
                        Toast.LENGTH_LONG).show();
            }
        }
        baseline = signature();                                // saved: nothing left to discard
        setResult(RESULT_OK);
        finish();
    }

    // ---- errors --------------------------------------------------------------------------

    private void clearErrors() {
        for (TextInputLayout til : new TextInputLayout[]{caseNumberTil, patientNameTil, ageTil, gravidityTil, parityTil,
                admitted.til, discharged.til, procedureDate.til}) {
            til.setError(null);
        }
        for (DropdownField f : new DropdownField[]{rotationField, diagnosisField, indicationField, procedureField,
                anesthesiaField, outcomeField, roleField}) {
            f.clearErrors();
        }
        tpalErrorTv.setVisibility(View.GONE);
        categoryHintTv.setTextColor(ContextCompat.getColor(this, R.color.mv_text_muted));
    }

    private void showError(String field, CaseValidator.Error error) {
        String message = getString(messageFor(field, error));
        switch (field) {
            case CaseValidator.CASE_NUMBER: caseNumberTil.setError(message); break;
            case CaseValidator.CATEGORY:
                categoryHintTv.setText(R.string.form_error_category);
                categoryHintTv.setTextColor(ContextCompat.getColor(this, R.color.mv_accent));
                break;
            case CaseValidator.ROTATION: rotationField.showError(message, error); break;
            case CaseValidator.PATIENT_NAME: patientNameTil.setError(message); break;
            case CaseValidator.AGE: ageTil.setError(message); break;
            case CaseValidator.GRAVIDITY: gravidityTil.setError(message); break;
            case CaseValidator.PARITY: parityTil.setError(message); break;
            case CaseValidator.TPAL:
                tpalErrorTv.setText(message);
                tpalErrorTv.setVisibility(View.VISIBLE);
                break;
            case CaseValidator.DATE_ADMITTED: admitted.til.setError(message); break;
            case CaseValidator.DATE_DISCHARGED: discharged.til.setError(message); break;
            case CaseValidator.DIAGNOSIS: diagnosisField.showError(message, error); break;
            case CaseValidator.INDICATION: indicationField.showError(message, error); break;
            case CaseValidator.PROCEDURE: procedureField.showError(message, error); break;
            case CaseValidator.PROCEDURE_DATE: procedureDate.til.setError(message); break;
            case CaseValidator.ANESTHESIA: anesthesiaField.showError(message, error); break;
            case CaseValidator.ROLE: roleField.showError(message, error); break;
            default: break;
        }
    }

    private int messageFor(String field, CaseValidator.Error error) {
        switch (error) {
            case REQUIRED: return R.string.form_error_required;
            case NOT_A_NUMBER: return R.string.form_error_number;
            case OUT_OF_RANGE: return CaseValidator.AGE.equals(field) ? R.string.form_error_age : R.string.form_error_count;
            case PARITY_ABOVE_GRAVIDITY: return R.string.form_error_parity;
            case BAD_FORMAT: return CaseValidator.CASE_NUMBER.equals(field)
                    ? R.string.form_error_case_format : R.string.form_error_date_format;
            case FUTURE_DATE: return R.string.form_error_future;
            case DISCHARGE_BEFORE_ADMISSION: return R.string.form_error_discharge_before;
            case PROCEDURE_BEFORE_ADMISSION: return R.string.form_error_procedure_before;
            case PROCEDURE_AFTER_DISCHARGE: return R.string.form_error_procedure_after;
            default: return R.string.form_error_required;
        }
    }

    /** The view to scroll to for a field key. */
    private View viewFor(String field) {
        if (field == null) return formContent;
        switch (field) {
            case CaseValidator.CASE_NUMBER: return caseNumberTil;
            case CaseValidator.CATEGORY: return categoryCg;
            case CaseValidator.ROTATION: return rotationField.til;
            case CaseValidator.PATIENT_NAME: return patientNameTil;
            case CaseValidator.AGE: return ageTil;
            case CaseValidator.GRAVIDITY: return gravidityTil;
            case CaseValidator.PARITY: return parityTil;
            case CaseValidator.TPAL: return tpalErrorTv;
            case CaseValidator.DATE_ADMITTED: return admitted.til;
            case CaseValidator.DATE_DISCHARGED: return discharged.til;
            case CaseValidator.DIAGNOSIS: return diagnosisField.til;
            case CaseValidator.INDICATION: return indicationField.til;
            case CaseValidator.PROCEDURE: return procedureField.til;
            case CaseValidator.PROCEDURE_DATE: return procedureDate.til;
            case CaseValidator.ANESTHESIA: return anesthesiaField.til;
            case CaseValidator.ROLE: return roleField.til;
            default: return formContent;
        }
    }

    private void scrollTo(View target) {
        int y = 0;
        View v = target;
        while (v != null && v != formContent) {
            y += v.getTop();
            v = (View) v.getParent();
        }
        final int top = Math.max(0, y - (int) (24 * getResources().getDisplayMetrics().density));
        formScroll.post(() -> formScroll.smoothScrollTo(0, top));
    }

    // ---- small helpers --------------------------------------------------------------------

    private static String text(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }

    private void clearOnType(TextInputLayout til, TextInputEditText et) {
        et.addTextChangedListener(new SimpleWatcher(() -> til.setError(null)));
    }

    /** A TextWatcher that only cares that the text changed. */
    private static class SimpleWatcher implements TextWatcher {
        private final Runnable onChange;

        SimpleWatcher(Runnable onChange) { this.onChange = onChange; }

        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
        @Override public void afterTextChanged(Editable s) { onChange.run(); }
    }

    // ---- one dropdown (with "Others") -------------------------------------------------------

    /** An exposed dropdown inside a slot of the layout, plus the free-text field that "Others" reveals. */
    private class DropdownField {
        final TextInputLayout til, otherTil;
        final AutoCompleteTextView act;
        final TextInputEditText otherEt;
        final List<String> baseItems;
        final boolean allowOthers;
        Runnable onChange;

        DropdownField(int slotId, int hintRes, List<String> items, boolean allowOthers) {
            this.baseItems = items;
            this.allowOthers = allowOthers;
            android.view.ViewGroup slot = findViewById(slotId);
            View view = getLayoutInflater().inflate(R.layout.item_case_form_dropdown, slot, false);
            slot.addView(view);
            til = view.findViewById(R.id.dropdownTil);
            act = view.findViewById(R.id.dropdownAct);
            otherTil = view.findViewById(R.id.otherTil);
            otherEt = view.findViewById(R.id.otherEt);
            // The same ids repeat in every slot, so the form saves its own state instead (see onSaveInstanceState).
            act.setSaveEnabled(false);
            otherEt.setSaveEnabled(false);

            til.setHint(hintRes);
            UiUtils.setDropdown(act, allowOthers ? refs.withOthers(items) : items);
            act.setOnItemClickListener((parent, v, position, id) -> {
                til.setError(null);
                otherTil.setError(null);
                updateOthers();
                if (onChange != null) onChange.run();
            });
            otherEt.addTextChangedListener(new SimpleWatcher(() -> otherTil.setError(null)));
        }

        String selected() { return act.getText() == null ? "" : act.getText().toString().trim(); }

        boolean isOthers() { return allowOthers && ReferenceRepository.OTHERS.equals(selected()); }

        /** The value to save: the picked item, or the typed text when "Others" is picked. */
        String value() { return isOthers() ? text(otherEt) : selected(); }

        void setValue(String value) {
            String v = value == null ? "" : value.trim();
            otherEt.setText("");
            if (v.isEmpty() || baseItems.contains(v) || !allowOthers) {
                act.setText(v, false);
            } else {
                act.setText(ReferenceRepository.OTHERS, false);
                otherEt.setText(v);
            }
            updateOthers();
        }

        void updateOthers() { otherTil.setVisibility(isOthers() ? View.VISIBLE : View.GONE); }

        void showError(String message, CaseValidator.Error error) {
            if (isOthers()) {
                otherTil.setError(error == CaseValidator.Error.REQUIRED
                        ? getString(R.string.form_error_specify) : message);
            } else {
                til.setError(message);
            }
        }

        void clearErrors() {
            til.setError(null);
            otherTil.setError(null);
        }
    }

    // ---- one date field ---------------------------------------------------------------------

    /** A read-only field that opens a date picker; the optional one can also be cleared. */
    private class DateField {
        final TextInputLayout til;
        final TextInputEditText et;
        final int pickerTitle;
        final boolean clearable;
        String iso = "";

        DateField(int tilId, int etId, int pickerTitle, boolean clearable) {
            this.til = findViewById(tilId);
            this.et = findViewById(etId);
            this.pickerTitle = pickerTitle;
            this.clearable = clearable;
            et.setOnClickListener(v -> openPicker());
            til.setEndIconOnClickListener(v -> {
                if (clearable && !iso.isEmpty()) set("");
                else openPicker();
            });
        }

        void set(String value) {
            iso = value == null ? "" : value;
            et.setText(iso.isEmpty() ? "" : DateUtils.display(iso));
            til.setError(null);
            if (clearable && !iso.isEmpty()) {
                til.setEndIconDrawable(R.drawable.ic_close);
                til.setEndIconContentDescription(getString(R.string.form_clear_date_cd));
            } else {
                til.setEndIconDrawable(R.drawable.ic_event);
                til.setEndIconContentDescription(getString(R.string.form_pick_date_cd));
            }
        }

        void openPicker() {
            // Dates are shown as UTC midnight by the picker; future days are not selectable.
            LocalDate current = DateUtils.parse(iso);
            long selection = utcMillis(current != null ? current : LocalDate.now());
            CalendarConstraints constraints = new CalendarConstraints.Builder()
                    .setValidator(DateValidatorPointBackward.before(utcMillis(LocalDate.now())))
                    .build();
            MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                    .setTitleText(pickerTitle)
                    .setSelection(selection)
                    .setCalendarConstraints(constraints)
                    .build();
            picker.addOnPositiveButtonClickListener(millis ->
                    set(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()));
            picker.show(getSupportFragmentManager(), "date-" + pickerTitle);
        }

        private long utcMillis(LocalDate d) {
            return d.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
        }
    }
}
