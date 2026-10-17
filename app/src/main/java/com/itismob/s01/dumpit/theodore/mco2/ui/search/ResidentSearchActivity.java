package com.itismob.s01.dumpit.theodore.mco2.ui.search;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AutoCompleteTextView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.data.ReferenceRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.SessionManager;
import com.itismob.s01.dumpit.theodore.mco2.data.UserRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.ui.attending.ResidentDetailActivity;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;
import com.itismob.s01.dumpit.theodore.mco2.util.ResidentSearch;

import java.util.ArrayList;
import java.util.List;

/**
 * Attending – Resident Search & Filter + Search Result (owner: Sanson).
 * Searches every active resident in the department by surname, first name, year level and
 * medical school, with an "Only my residents" switch. Results update as you type; tapping a
 * resident opens their dashboard and case history.
 */
public class ResidentSearchActivity extends AppCompatActivity {

    private static final int MAX_YEAR_LEVEL = 4;

    private final ResidentSearch.Criteria criteria = new ResidentSearch.Criteria();
    private List<User> allUsers;
    private long viewerId;
    private String anySchool;

    private TextInputEditText surnameEt, firstNameEt;
    private MaterialButton moreFiltersBtn, clearBtn;
    private LinearLayout moreFiltersLayout, emptyLayout;
    private ChipGroup yearCg;
    private AutoCompleteTextView schoolAc;
    private MaterialSwitch onlyMineSw;
    private TextView resultCountTv, onlyMineHintTv;
    private RecyclerView residentsRv;
    private ResidentResultAdapter adapter;
    private boolean resetting;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtils.enableEdgeToEdge(this);
        setContentView(R.layout.activity_resident_search);
        UiUtils.setupScreen(this, getString(R.string.rsearch_title), true);

        // 1. Data: everyone (for names) and who is searching.
        viewerId = new SessionManager(this).getUserId();
        allUsers = new UserRepository(this).getAllUsers();
        anySchool = getString(R.string.rsearch_any_school);

        // 2. Views.
        surnameEt = findViewById(R.id.surnameEt);
        firstNameEt = findViewById(R.id.firstNameEt);
        moreFiltersBtn = findViewById(R.id.moreFiltersBtn);
        moreFiltersLayout = findViewById(R.id.moreFiltersLayout);
        yearCg = findViewById(R.id.yearCg);
        schoolAc = findViewById(R.id.schoolAc);
        onlyMineSw = findViewById(R.id.onlyMineSw);
        onlyMineHintTv = findViewById(R.id.onlyMineHintTv);
        resultCountTv = findViewById(R.id.resultCountTv);
        clearBtn = findViewById(R.id.clearBtn);
        emptyLayout = findViewById(R.id.emptyLayout);
        residentsRv = findViewById(R.id.residentsRv);

        // 3. Results list.
        adapter = new ResidentResultAdapter(UiUtils.nameMap(allUsers), viewerId, this::openResident);
        residentsRv.setLayoutManager(new LinearLayoutManager(this));
        residentsRv.setAdapter(adapter);

        setUpFilters();
        runSearch();
    }

    private void setUpFilters() {
        // 1. Name fields search as you type.
        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) { runSearch(); }
        };
        surnameEt.addTextChangedListener(watcher);
        firstNameEt.addTextChangedListener(watcher);

        // 2. "More filters" shows / hides year level, medical school and the switch.
        moreFiltersBtn.setOnClickListener(v -> moreFiltersLayout.setVisibility(
                moreFiltersLayout.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));

        // 3. One filter chip per year level (several can be picked).
        for (int year = 1; year <= MAX_YEAR_LEVEL; year++) {
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.item_filter_chip, yearCg, false);
            chip.setText(getString(R.string.rsearch_year_chip_fmt, year));
            chip.setTag(year);
            chip.setOnCheckedChangeListener((button, checked) -> runSearch());
            yearCg.addView(chip);
        }

        // 4. Medical school dropdown: "Any" plus the reference list.
        List<String> schools = new ArrayList<>();
        schools.add(anySchool);
        schools.addAll(new ReferenceRepository(this).getMedicalSchools());
        UiUtils.setDropdown(schoolAc, schools);
        schoolAc.setText(anySchool, false);
        schoolAc.setOnItemClickListener((parent, view, position, id) -> runSearch());

        // 5. Only my residents (off = whole department).
        onlyMineSw.setOnCheckedChangeListener((button, checked) -> runSearch());

        clearBtn.setOnClickListener(v -> clearFilters());
    }

    /** Reads every filter into the criteria, filters, and refreshes the list and header. */
    private void runSearch() {
        if (resetting) return;

        // 1. Collect criteria.
        criteria.clear();
        criteria.setSurname(text(surnameEt));
        criteria.setFirstName(text(firstNameEt));
        for (int i = 0; i < yearCg.getChildCount(); i++) {
            Chip chip = (Chip) yearCg.getChildAt(i);
            if (chip.isChecked()) criteria.addYearLevel((Integer) chip.getTag());
        }
        String school = schoolAc.getText().toString();
        criteria.setMedicalSchool(school.equals(anySchool) ? "" : school);
        criteria.setAttendingId(onlyMineSw.isChecked() ? viewerId : 0);

        // 2. Filter and show.
        List<User> results = ResidentSearch.filter(allUsers, criteria);
        adapter.setResults(results, criteria.getSurname(), criteria.getFirstName());
        emptyLayout.setVisibility(results.isEmpty() ? View.VISIBLE : View.GONE);
        residentsRv.setVisibility(results.isEmpty() ? View.GONE : View.VISIBLE);

        // 3. Header: "N residents found across the department".
        String count = getResources().getQuantityString(R.plurals.rsearch_found, results.size(), results.size());
        String scope = getString(onlyMineSw.isChecked() ? R.string.rsearch_scope_mine : R.string.rsearch_scope_all);
        resultCountTv.setText(count + " " + scope);
        onlyMineHintTv.setText(onlyMineSw.isChecked() ? R.string.rsearch_only_mine_hint_on : R.string.rsearch_only_mine_hint);
        clearBtn.setVisibility(criteria.hasFilters() ? View.VISIBLE : View.INVISIBLE);

        // 4. The "More filters" button shows how many hidden filters are on.
        int hidden = criteria.getYearLevels().size() + (criteria.getMedicalSchool().isEmpty() ? 0 : 1)
                + (onlyMineSw.isChecked() ? 1 : 0);
        moreFiltersBtn.setText(hidden == 0 ? getString(R.string.rsearch_more_filters)
                : getString(R.string.rsearch_more_filters_count, hidden));
    }

    private void clearFilters() {
        resetting = true;
        surnameEt.setText("");
        firstNameEt.setText("");
        yearCg.clearCheck();
        for (int i = 0; i < yearCg.getChildCount(); i++) ((Chip) yearCg.getChildAt(i)).setChecked(false);
        schoolAc.setText(anySchool, false);
        onlyMineSw.setChecked(false);
        resetting = false;
        runSearch();
    }

    private void openResident(User resident) {
        Intent intent = new Intent(this, ResidentDetailActivity.class);
        intent.putExtra(ResidentDetailActivity.EXTRA_RESIDENT_ID, resident.getId());
        startActivity(intent);
    }

    private static String text(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString();
    }
}
