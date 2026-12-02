package com.itismob.s01.dumpit.theodore.mco2.ui.cases;

import android.content.Context;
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

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.data.CaseRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.SessionManager;
import com.itismob.s01.dumpit.theodore.mco2.data.UserRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.CaseAdapter;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.Refreshable;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * My Cases / List of Patient Case Log (owner: Dumpit). Every case a resident has logged,
 * newest first, with chips to narrow the list by review status (each chip shows its count).
 * Tapping a row opens the case details. Also usable for another resident's id (attending view).
 */
public class CaseListFragment extends Fragment implements Refreshable {

    public static final String ARG_RESIDENT_ID = "residentId";

    private long residentId;
    private CaseRepository cases;
    private UserRepository users;

    private ChipGroup filterCg;
    private Chip allChip, pendingChip, approvedChip, flaggedChip;
    private RecyclerView casesRv;
    private View emptyView;

    public static CaseListFragment newInstance(long residentId) {
        CaseListFragment f = new CaseListFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_RESIDENT_ID, residentId);
        f.setArguments(args);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_case_list, container, false);
        Context ctx = requireContext();
        residentId = getArguments() == null ? 0 : getArguments().getLong(ARG_RESIDENT_ID);
        cases = new CaseRepository(ctx);
        users = new UserRepository(ctx);

        filterCg = view.findViewById(R.id.casesFilterCg);
        allChip = view.findViewById(R.id.casesChipAll);
        pendingChip = view.findViewById(R.id.casesChipPending);
        approvedChip = view.findViewById(R.id.casesChipApproved);
        flaggedChip = view.findViewById(R.id.casesChipFlagged);
        casesRv = view.findViewById(R.id.casesRv);
        emptyView = view.findViewById(R.id.casesEmpty);

        casesRv.setLayoutManager(new LinearLayoutManager(ctx));
        filterCg.setOnCheckedStateChangeListener((group, checkedIds) -> load());
        return view;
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

    /** Reads the cases, updates the chip counts and shows the ones that match the chosen chip. */
    private void load() {
        // 1. All of the resident's cases and how many fall under each status.
        List<PatientCase> all = cases.getCasesForResident(residentId);
        int pending = 0, approved = 0, flagged = 0;
        for (PatientCase c : all) {
            if (c.isPending()) pending++;
            else if (c.isApproved()) approved++;
            else if (c.isFlagged()) flagged++;
        }
        allChip.setText(getString(R.string.cases_chip_fmt, getString(R.string.cases_filter_all), all.size()));
        pendingChip.setText(getString(R.string.cases_chip_fmt, getString(R.string.status_pending), pending));
        approvedChip.setText(getString(R.string.cases_chip_fmt, getString(R.string.status_approved), approved));
        flaggedChip.setText(getString(R.string.cases_chip_fmt, getString(R.string.status_flagged), flagged));

        // 2. Keep only the cases of the chosen status (the chip group remembers the choice).
        int checked = filterCg.getCheckedChipId();
        String status = checked == R.id.casesChipPending ? PatientCase.STATUS_PENDING
                : checked == R.id.casesChipApproved ? PatientCase.STATUS_APPROVED
                : checked == R.id.casesChipFlagged ? PatientCase.STATUS_FLAGGED : "";
        List<PatientCase> shown = new ArrayList<>();
        for (PatientCase c : all) if (status.isEmpty() || status.equals(c.getStatus())) shown.add(c);

        // 3. List or empty state.
        CaseAdapter adapter = new CaseAdapter(UiUtils.nameMap(users.getAllUsers()), false, this::openCase);
        adapter.setCases(shown);
        casesRv.setAdapter(adapter);
        showEmptyState(shown.isEmpty(), all.isEmpty(), checked);
    }

    private void showEmptyState(boolean empty, boolean noCasesAtAll, int checkedChipId) {
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        casesRv.setVisibility(empty ? View.GONE : View.VISIBLE);
        if (!empty) return;

        boolean mine = new SessionManager(requireContext()).getUserId() == residentId;
        TextView message = emptyView.findViewById(R.id.emptyMessageTv);
        MaterialButton action = emptyView.findViewById(R.id.emptyActionBtn);
        if (noCasesAtAll) {
            message.setText(mine ? R.string.cases_empty_none : R.string.cases_empty_other);
            action.setText(R.string.cases_log_first);
            action.setOnClickListener(v -> startActivity(new Intent(requireContext(), CaseFormActivity.class)));
            action.setVisibility(mine ? View.VISIBLE : View.GONE);
        } else {
            Chip checked = filterCg.findViewById(checkedChipId);
            String label = checked == null ? "" : getString(
                    checkedChipId == R.id.casesChipPending ? R.string.status_pending
                    : checkedChipId == R.id.casesChipApproved ? R.string.status_approved : R.string.status_flagged);
            message.setText(getString(R.string.cases_empty_filtered_fmt, label));
            action.setVisibility(View.GONE);
        }
    }

    private void openCase(PatientCase c) {
        Intent intent = new Intent(requireContext(), CaseDetailActivity.class);
        intent.putExtra(CaseDetailActivity.EXTRA_CASE_NUMBER, c.getCaseNumber());
        startActivity(intent);
    }
}
