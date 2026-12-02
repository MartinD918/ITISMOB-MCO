package com.itismob.s01.dumpit.theodore.mco2.ui.review;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.data.CaseRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.SessionManager;
import com.itismob.s01.dumpit.theodore.mco2.data.UserRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.ui.attending.AttUi;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.CaseAdapter;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.Refreshable;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Review Queue (owner: Chiuten). The pending cases of the logged-in attending's residents,
 * oldest first, with a chip row to narrow the list to one resident. Tap a case to open
 * {@link CaseReviewActivity}.
 */
public class ReviewQueueFragment extends Fragment implements Refreshable {

    private static final long ALL = 0;

    private TextView waitingTv;
    private ChipGroup residentCg;
    private View filterScroll, emptyState;
    private RecyclerView casesRv;
    private CaseAdapter adapter;

    private CaseRepository cases;
    private UserRepository users;
    private long attendingId;
    private long filterResidentId = ALL;
    private List<PatientCase> pending = new ArrayList<>();
    private List<User> residents = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_review_queue, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        cases = new CaseRepository(requireContext());
        users = new UserRepository(requireContext());
        attendingId = new SessionManager(requireContext()).getUserId();

        waitingTv = view.findViewById(R.id.waitingTv);
        residentCg = view.findViewById(R.id.residentCg);
        filterScroll = view.findViewById(R.id.filterScroll);
        emptyState = view.findViewById(R.id.emptyState);
        casesRv = view.findViewById(R.id.casesRv);
        casesRv.setLayoutManager(new LinearLayoutManager(requireContext()));
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }

    @Override
    public void refreshData() {
        if (isAdded() && getView() != null) load();
    }

    /** Re-reads the queue; called on resume so a just-reviewed case disappears. */
    private void load() {
        // 1. Pending cases, oldest first, and the residents who own them.
        pending = cases.getPendingForAttending(attendingId);
        residents = users.getResidentsOf(attendingId);

        // 2. Rows show the resident's name (never the patient's).
        adapter = new CaseAdapter(UiUtils.nameMap(residents), true, this::openReview);
        casesRv.setAdapter(adapter);

        // 3. One chip per resident that has something waiting, then apply the filter.
        buildChips();
        applyFilter();
    }

    private void applyFilter() {
        // 1. Keep only the chosen resident's cases (or everyone's).
        List<PatientCase> shown = new ArrayList<>();
        for (PatientCase c : pending) {
            if (filterResidentId == ALL || c.getResidentId() == filterResidentId) shown.add(c);
        }
        adapter.setCases(shown);
        waitingTv.setText(getResources().getQuantityString(R.plurals.review_waiting_fmt, shown.size(), shown.size()));

        // 2. Empty state: "All caught up".
        boolean empty = shown.isEmpty();
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        casesRv.setVisibility(empty ? View.GONE : View.VISIBLE);
        AttUi.bindEmpty(emptyState, R.drawable.ic_check_circle, R.string.review_empty_title,
                filterResidentId == ALL ? R.string.review_empty_message : R.string.review_empty_filtered_message);
    }

    private void buildChips() {
        // Count pending cases per resident, in the order of their oldest case.
        Map<Long, Integer> perResident = new LinkedHashMap<>();
        for (PatientCase c : pending) {
            perResident.put(c.getResidentId(), perResident.getOrDefault(c.getResidentId(), 0) + 1);
        }
        if (filterResidentId != ALL && !perResident.containsKey(filterResidentId)) filterResidentId = ALL;

        residentCg.setOnCheckedStateChangeListener(null);
        residentCg.removeAllViews();
        // A filter only helps when more than one resident has cases waiting.
        filterScroll.setVisibility(perResident.size() > 1 ? View.VISIBLE : View.GONE);
        if (perResident.size() <= 1) {
            filterResidentId = ALL;
            return;
        }
        addChip(getString(R.string.review_filter_all) + " (" + pending.size() + ")", ALL);
        for (Map.Entry<Long, Integer> e : perResident.entrySet()) {
            addChip(surnameOf(e.getKey()) + " (" + e.getValue() + ")", e.getKey());
        }
        residentCg.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            Chip chip = group.findViewById(checkedIds.get(0));
            if (chip == null) return;
            filterResidentId = (Long) chip.getTag();
            applyFilter();
        });
    }

    private void addChip(String text, long residentId) {
        Chip chip = (Chip) LayoutInflater.from(requireContext())
                .inflate(R.layout.item_att_filter_chip, residentCg, false);
        chip.setId(View.generateViewId());
        chip.setText(text);
        chip.setTag(residentId);
        chip.setChecked(residentId == filterResidentId);
        residentCg.addView(chip);
    }

    private String surnameOf(long residentId) {
        for (User u : residents) if (u.getId() == residentId) return u.getLastName();
        return "—";
    }

    private void openReview(PatientCase c) {
        Intent intent = new Intent(requireContext(), CaseReviewActivity.class);
        intent.putExtra(CaseReviewActivity.EXTRA_CASE_NUMBER, c.getCaseNumber());
        startActivity(intent);
    }
}
