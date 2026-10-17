package com.itismob.s01.dumpit.theodore.mco2.ui.cases;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AutoCompleteTextView;
import android.widget.HorizontalScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.util.Pair;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.data.CaseRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.ReferenceRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.SessionManager;
import com.itismob.s01.dumpit.theodore.mco2.data.UserRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.CaseAdapter;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;
import com.itismob.s01.dumpit.theodore.mco2.util.CaseFilter;
import com.itismob.s01.dumpit.theodore.mco2.util.DateUtils;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

/**
 * Case Search &amp; Filter + Results (owners: Dumpit = resident filters, Estrella = attending
 * filters, Navato = results). One screen for every role: a search box that filters live,
 * a Filters sheet, removable chips for the active filters, and the results list.
 * Residents search only their own cases; attendings search their residents' cases (with a
 * switch to include everyone); the admin searches all. The matching itself is {@link CaseFilter}.
 */
public class CaseSearchActivity extends AppCompatActivity {

    private User me;
    private CaseRepository cases;
    private UserRepository users;
    private ReferenceRepository refs;

    private final CaseFilter filter = new CaseFilter();
    private boolean includeAllResidents;                 // attendings only
    private List<PatientCase> baseCases = new ArrayList<>();
    private CaseAdapter adapter;

    // Main screen
    private TextInputEditText queryEt;
    private MaterialButton filtersBtn, clearBtn;
    private HorizontalScrollView activeScroll;
    private ChipGroup activeCg;
    private TextView countTv;
    private RecyclerView resultsRv;
    private View emptyView;

    // Filter sheet (built the first time it is opened)
    private BottomSheetDialog sheet;
    private TextInputLayout sheetDateTil;
    private TextInputEditText sheetDateEt;
    private AutoCompleteTextView rotationAct, roleAct, residentAct;
    private ChipGroup complexityCg, categoryCg, ageCg, statusCg;
    private MaterialSwitch includeAllSwitch;
    private View staffGroup;
    private String pendingFrom = "", pendingTo = "";
    private long pendingResidentId;
    private List<User> sheetResidents = new ArrayList<>();
    private boolean binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        users = new UserRepository(this);
        cases = new CaseRepository(this);
        refs = new ReferenceRepository(this);
        me = users.getUser(new SessionManager(this).getUserId());
        if (me == null) {
            finish();
            return;
        }
        UiUtils.enableEdgeToEdge(this);
        setContentView(R.layout.activity_case_search);
        UiUtils.setupScreen(this, getString(me.isResident() ? R.string.csearch_title_resident
                : R.string.csearch_title_staff), true);

        queryEt = findViewById(R.id.csearchQueryEt);
        filtersBtn = findViewById(R.id.csearchFiltersBtn);
        clearBtn = findViewById(R.id.csearchClearBtn);
        activeScroll = findViewById(R.id.csearchActiveScroll);
        activeCg = findViewById(R.id.csearchActiveCg);
        countTv = findViewById(R.id.csearchCountTv);
        resultsRv = findViewById(R.id.csearchResultsRv);
        emptyView = findViewById(R.id.csearchEmpty);

        resultsRv.setLayoutManager(new LinearLayoutManager(this));
        ((TextView) emptyView.findViewById(R.id.emptyMessageTv)).setText(R.string.csearch_empty_no_match);
        ((android.widget.ImageView) emptyView.findViewById(R.id.emptyIconIv)).setImageResource(R.drawable.ic_search);

        // Live search: every keystroke narrows the list.
        queryEt.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) {
                filter.setQuery(s.toString());
                refresh();
            }
        });
        queryEt.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideKeyboard();
                return true;
            }
            return false;
        });
        filtersBtn.setOnClickListener(v -> showSheet());
        clearBtn.setOnClickListener(v -> clearAll());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (me == null) return;
        // Cases may have been edited or reviewed since last time: read them again.
        loadBase();
        adapter = new CaseAdapter(UiUtils.nameMap(users.getAllUsers()), !me.isResident(), this::openCase);
        resultsRv.setAdapter(adapter);
        refresh();
    }

    // ---- data ----------------------------------------------------------------------------

    /** The cases this person is allowed to search, before any filter. */
    private void loadBase() {
        if (me.isResident()) baseCases = cases.getCasesForResident(me.getId());
        else if (me.isAttending() && !includeAllResidents) baseCases = cases.getCasesForAttending(me.getId());
        else baseCases = cases.getAllCases();
    }

    private void setIncludeAll(boolean include) {
        includeAllResidents = include;
        loadBase();
        // A resident chosen from "everyone" may no longer be in scope.
        if (!include && me.isAttending() && filter.getResidentId() != 0) {
            boolean mine = false;
            for (User r : users.getResidentsOf(me.getId())) mine |= r.getId() == filter.getResidentId();
            if (!mine) filter.setResidentId(0);
        }
    }

    /** Applies the filter and redraws the count, list, chips and buttons. */
    private void refresh() {
        List<PatientCase> results = filter.apply(baseCases);
        if (adapter != null) adapter.setCases(results);

        countTv.setText(getResources().getQuantityString(R.plurals.csearch_results, results.size(), results.size()));
        boolean empty = results.isEmpty();
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        resultsRv.setVisibility(empty ? View.GONE : View.VISIBLE);
        boolean active = filter.isActive() || includeAllResidents;
        TextView message = emptyView.findViewById(R.id.emptyMessageTv);
        MaterialButton action = emptyView.findViewById(R.id.emptyActionBtn);
        message.setText(baseCases.isEmpty() ? R.string.csearch_empty_no_cases : R.string.csearch_empty_no_match);
        action.setText(R.string.csearch_clear_filters);
        action.setOnClickListener(v -> clearAll());
        action.setVisibility(empty && active && !baseCases.isEmpty() ? View.VISIBLE : View.GONE);

        int filters = filter.activeCount() + (includeAllResidents ? 1 : 0);
        filtersBtn.setText(filters > 0 ? getString(R.string.csearch_filters_count_fmt, filters)
                : getString(R.string.csearch_filters));
        clearBtn.setVisibility(active ? View.VISIBLE : View.GONE);
        showActiveChips();
    }

    private void clearAll() {
        filter.clear();
        includeAllResidents = false;
        queryEt.setText("");
        loadBase();
        refresh();
    }

    private void openCase(PatientCase c) {
        Intent intent = new Intent(this, CaseDetailActivity.class);
        intent.putExtra(CaseDetailActivity.EXTRA_CASE_NUMBER, c.getCaseNumber());
        startActivity(intent);
    }

    // ---- active filter chips -----------------------------------------------------------------

    private void showActiveChips() {
        activeCg.removeAllViews();
        if (filter.hasDateRange()) {
            addChip(rangeText(filter.getDateFrom(), filter.getDateTo()), () -> {
                filter.setDateFrom("");
                filter.setDateTo("");
            });
        }
        if (!filter.getRotation().isEmpty()) addChip(filter.getRotation(), () -> filter.setRotation(""));
        if (!filter.getRole().isEmpty()) addChip(filter.getRole(), () -> filter.setRole(""));
        if (!filter.getComplexity().isEmpty()) {
            addChip(getString(PatientCase.COMPLEXITY_COMPLEX.equals(filter.getComplexity())
                    ? R.string.complexity_complex : R.string.complexity_routine), () -> filter.setComplexity(""));
        }
        if (!filter.getCategory().isEmpty()) addChip(filter.getCategory(), () -> filter.setCategory(""));
        if (filter.getResidentId() != 0) {
            User r = users.getUser(filter.getResidentId());
            addChip(r == null ? "—" : r.getDisplayName(), () -> filter.setResidentId(0));
        }
        if (filter.getAgeBracket() != CaseFilter.AgeBracket.ANY) {
            addChip(getString(R.string.csearch_age) + ": " + ageLabel(filter.getAgeBracket()),
                    () -> filter.setAgeBracket(CaseFilter.AgeBracket.ANY));
        }
        if (!filter.getStatus().isEmpty()) {
            addChip(getString(statusLabel(filter.getStatus())), () -> filter.setStatus(""));
        }
        if (includeAllResidents) addChip(getString(R.string.csearch_all_residents), () -> setIncludeAll(false));
        activeScroll.setVisibility(activeCg.getChildCount() > 0 ? View.VISIBLE : View.GONE);
    }

    private void addChip(String text, Runnable remove) {
        Chip chip = (Chip) LayoutInflater.from(this).inflate(R.layout.item_csearch_chip, activeCg, false);
        chip.setText(text);
        chip.setCloseIconContentDescription(getString(R.string.csearch_close_chip_cd));
        chip.setOnCloseIconClickListener(v -> {
            remove.run();
            refresh();
        });
        activeCg.addView(chip);
    }

    // ---- filter sheet ----------------------------------------------------------------------

    private void showSheet() {
        hideKeyboard();
        if (sheet == null) buildSheet();
        bindSheet();
        sheet.show();
    }

    private void buildSheet() {
        sheet = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.sheet_case_filters, null);
        sheet.setContentView(view);
        sheet.setOnShowListener(d -> {
            BottomSheetBehavior<?> behavior = sheet.getBehavior();
            behavior.setSkipCollapsed(true);
            behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
        });

        sheetDateTil = view.findViewById(R.id.sheetDateTil);
        sheetDateEt = view.findViewById(R.id.sheetDateEt);
        rotationAct = view.findViewById(R.id.sheetRotationAct);
        roleAct = view.findViewById(R.id.sheetRoleAct);
        residentAct = view.findViewById(R.id.sheetResidentAct);
        complexityCg = view.findViewById(R.id.sheetComplexityCg);
        categoryCg = view.findViewById(R.id.sheetCategoryCg);
        ageCg = view.findViewById(R.id.sheetAgeCg);
        statusCg = view.findViewById(R.id.sheetStatusCg);
        includeAllSwitch = view.findViewById(R.id.sheetIncludeAllSwitch);
        staffGroup = view.findViewById(R.id.sheetStaffGroup);

        String any = getString(R.string.csearch_any);
        UiUtils.setDropdown(rotationAct, withAny(refs.getRotations(), any));
        UiUtils.setDropdown(roleAct, withAny(refs.getResidentRoles(), any));

        sheetDateEt.setOnClickListener(v -> pickRange());
        sheetDateTil.setEndIconOnClickListener(v -> {
            if (!pendingFrom.isEmpty() || !pendingTo.isEmpty()) {
                pendingFrom = "";
                pendingTo = "";
                showPendingRange();
            } else {
                pickRange();
            }
        });
        residentAct.setOnItemClickListener((parent, v, position, id) ->
                pendingResidentId = position == 0 ? 0 : sheetResidents.get(position - 1).getId());
        includeAllSwitch.setOnCheckedChangeListener((button, checked) -> {
            if (!binding) fillResidentDropdown(checked);
        });

        view.findViewById(R.id.sheetApplyBtn).setOnClickListener(v -> applySheet());
        view.findViewById(R.id.sheetClearBtn).setOnClickListener(v -> {
            sheet.dismiss();
            clearAll();
        });
    }

    /** Puts the current search criteria into the sheet's widgets. */
    private void bindSheet() {
        binding = true;
        String any = getString(R.string.csearch_any);
        pendingFrom = filter.getDateFrom();
        pendingTo = filter.getDateTo();
        showPendingRange();
        rotationAct.setText(filter.getRotation().isEmpty() ? any : filter.getRotation(), false);
        roleAct.setText(filter.getRole().isEmpty() ? any : filter.getRole(), false);
        complexityCg.check(PatientCase.COMPLEXITY_ROUTINE.equals(filter.getComplexity()) ? R.id.sheetComplexityRoutine
                : PatientCase.COMPLEXITY_COMPLEX.equals(filter.getComplexity()) ? R.id.sheetComplexityComplex
                : R.id.sheetComplexityAny);
        categoryCg.check(PatientCase.CATEGORY_OB.equals(filter.getCategory()) ? R.id.sheetCategoryOb
                : PatientCase.CATEGORY_GYN.equals(filter.getCategory()) ? R.id.sheetCategoryGyn
                : R.id.sheetCategoryAny);

        staffGroup.setVisibility(me.isResident() ? View.GONE : View.VISIBLE);
        if (!me.isResident()) {
            includeAllSwitch.setVisibility(me.isAttending() ? View.VISIBLE : View.GONE);
            includeAllSwitch.setChecked(includeAllResidents);
            pendingResidentId = filter.getResidentId();
            fillResidentDropdown(includeAllResidents);
            ageCg.check(ageChipId(filter.getAgeBracket()));
            statusCg.check(PatientCase.STATUS_PENDING.equals(filter.getStatus()) ? R.id.sheetStatusPending
                    : PatientCase.STATUS_APPROVED.equals(filter.getStatus()) ? R.id.sheetStatusApproved
                    : PatientCase.STATUS_FLAGGED.equals(filter.getStatus()) ? R.id.sheetStatusFlagged
                    : R.id.sheetStatusAny);
        }
        binding = false;
    }

    /** Lists the residents that can be picked: an attending's own, or everyone. */
    private void fillResidentDropdown(boolean everyone) {
        sheetResidents = me.isAdmin() || everyone ? users.getResidents() : users.getResidentsOf(me.getId());
        List<String> names = new ArrayList<>();
        names.add(getString(R.string.csearch_all_residents));
        String selectedName = names.get(0);
        boolean stillInList = pendingResidentId == 0;
        for (User r : sheetResidents) {
            names.add(r.getDisplayName());
            if (r.getId() == pendingResidentId) {
                selectedName = r.getDisplayName();
                stillInList = true;
            }
        }
        if (!stillInList) pendingResidentId = 0;
        UiUtils.setDropdown(residentAct, names);
        residentAct.setText(selectedName, false);
    }

    /** Reads the sheet's widgets into the filter, then refreshes the results. */
    private void applySheet() {
        // 1. Filters everyone has.
        filter.setDateFrom(pendingFrom);
        filter.setDateTo(pendingTo);
        filter.setRotation(anyToEmpty(rotationAct));
        filter.setRole(anyToEmpty(roleAct));
        int complexity = complexityCg.getCheckedChipId();
        filter.setComplexity(complexity == R.id.sheetComplexityRoutine ? PatientCase.COMPLEXITY_ROUTINE
                : complexity == R.id.sheetComplexityComplex ? PatientCase.COMPLEXITY_COMPLEX : "");
        int category = categoryCg.getCheckedChipId();
        filter.setCategory(category == R.id.sheetCategoryOb ? PatientCase.CATEGORY_OB
                : category == R.id.sheetCategoryGyn ? PatientCase.CATEGORY_GYN : "");

        // 2. Attending / admin filters.
        if (!me.isResident()) {
            if (me.isAttending() && includeAllSwitch.isChecked() != includeAllResidents) {
                setIncludeAll(includeAllSwitch.isChecked());
            }
            filter.setResidentId(pendingResidentId);
            filter.setAgeBracket(ageBracketOf(ageCg.getCheckedChipId()));
            int status = statusCg.getCheckedChipId();
            filter.setStatus(status == R.id.sheetStatusPending ? PatientCase.STATUS_PENDING
                    : status == R.id.sheetStatusApproved ? PatientCase.STATUS_APPROVED
                    : status == R.id.sheetStatusFlagged ? PatientCase.STATUS_FLAGGED : "");
        }
        sheet.dismiss();
        refresh();
    }

    private void pickRange() {
        MaterialDatePicker.Builder<Pair<Long, Long>> builder = MaterialDatePicker.Builder.dateRangePicker()
                .setTitleText(R.string.csearch_range_picker_title);
        if (!pendingFrom.isEmpty() && !pendingTo.isEmpty()) {
            builder.setSelection(new Pair<>(utcMillis(pendingFrom), utcMillis(pendingTo)));
        }
        MaterialDatePicker<Pair<Long, Long>> picker = builder.build();
        picker.addOnPositiveButtonClickListener(range -> {
            pendingFrom = Instant.ofEpochMilli(range.first).atZone(ZoneOffset.UTC).toLocalDate().toString();
            pendingTo = Instant.ofEpochMilli(range.second).atZone(ZoneOffset.UTC).toLocalDate().toString();
            showPendingRange();
        });
        picker.show(getSupportFragmentManager(), "csearch-range");
    }

    private void showPendingRange() {
        boolean set = !pendingFrom.isEmpty() || !pendingTo.isEmpty();
        sheetDateEt.setText(set ? rangeText(pendingFrom, pendingTo) : "");
        sheetDateTil.setEndIconDrawable(set ? R.drawable.ic_close : R.drawable.ic_event);
        sheetDateTil.setEndIconContentDescription(getString(set ? R.string.csearch_clear_range_cd
                : R.string.csearch_pick_range_cd));
    }

    // ---- small helpers ---------------------------------------------------------------------

    private String rangeText(String from, String to) {
        if (!from.isEmpty() && !to.isEmpty()) {
            return getString(R.string.csearch_range_fmt, DateUtils.display(from), DateUtils.display(to));
        }
        return !from.isEmpty() ? getString(R.string.csearch_range_from_fmt, DateUtils.display(from))
                : getString(R.string.csearch_range_to_fmt, DateUtils.display(to));
    }

    private static long utcMillis(String iso) {
        return DateUtils.parse(iso).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
    }

    private static List<String> withAny(List<String> items, String any) {
        List<String> out = new ArrayList<>();
        out.add(any);
        out.addAll(items);
        return out;
    }

    private String anyToEmpty(AutoCompleteTextView view) {
        String text = view.getText() == null ? "" : view.getText().toString().trim();
        return text.equals(getString(R.string.csearch_any)) ? "" : text;
    }

    private int ageChipId(CaseFilter.AgeBracket bracket) {
        switch (bracket) {
            case UNDER_20: return R.id.sheetAgeUnder20;
            case AGE_20_34: return R.id.sheetAge2034;
            case AGE_35_49: return R.id.sheetAge3549;
            case AGE_50_PLUS: return R.id.sheetAge50;
            default: return R.id.sheetAgeAny;
        }
    }

    private CaseFilter.AgeBracket ageBracketOf(int chipId) {
        if (chipId == R.id.sheetAgeUnder20) return CaseFilter.AgeBracket.UNDER_20;
        if (chipId == R.id.sheetAge2034) return CaseFilter.AgeBracket.AGE_20_34;
        if (chipId == R.id.sheetAge3549) return CaseFilter.AgeBracket.AGE_35_49;
        if (chipId == R.id.sheetAge50) return CaseFilter.AgeBracket.AGE_50_PLUS;
        return CaseFilter.AgeBracket.ANY;
    }

    private String ageLabel(CaseFilter.AgeBracket bracket) {
        switch (bracket) {
            case UNDER_20: return getString(R.string.csearch_age_under20);
            case AGE_20_34: return getString(R.string.csearch_age_20_34);
            case AGE_35_49: return getString(R.string.csearch_age_35_49);
            case AGE_50_PLUS: return getString(R.string.csearch_age_50_plus);
            default: return getString(R.string.csearch_any);
        }
    }

    private int statusLabel(String status) {
        return PatientCase.STATUS_APPROVED.equals(status) ? R.string.status_approved
                : PatientCase.STATUS_FLAGGED.equals(status) ? R.string.status_flagged : R.string.status_pending;
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        View focus = getCurrentFocus();
        if (imm != null && focus != null) imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
    }
}
