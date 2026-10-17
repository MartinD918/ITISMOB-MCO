package com.itismob.s01.dumpit.theodore.mco2.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.itismob.s01.dumpit.theodore.mco2.MainActivity;
import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.data.CaseRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.UserRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.ui.attending.AttUi;
import com.itismob.s01.dumpit.theodore.mco2.ui.attending.ChartStyle;
import com.itismob.s01.dumpit.theodore.mco2.util.CaseStats;
import com.itismob.s01.dumpit.theodore.mco2.util.WorkloadStats;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Admin – Department Overview. Department-wide totals, cases per year level, workload
 * distribution per year level (over- and under-exposed residents), and OB vs GYN.
 */
public class AdminDashboardFragment extends Fragment {

    private View root;
    private UserRepository users;
    private CaseRepository cases;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_admin_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;
        users = new UserRepository(requireContext());
        cases = new CaseRepository(requireContext());
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        // 1. Read everything once.
        List<User> residents = users.getResidents();
        List<User> attendings = users.getAttendings();
        List<User> allUsers = users.getAllUsers();
        List<PatientCase> all = cases.getAllCases();

        bindTiles(residents.size(), attendings.size(), all);
        bindYearBar(allUsers, all);
        bindWorkload(residents, all);
        bindCategoryPie(all);
    }

    // ---- totals -------------------------------------------------------------------------

    private void bindTiles(int residents, int attendings, List<PatientCase> all) {
        int pending = 0, approved = 0, flagged = 0;
        for (PatientCase c : all) {
            if (c.isApproved()) approved++;
            else if (c.isFlagged()) flagged++;
            else pending++;
        }
        View residentsTile = root.findViewById(R.id.residentsTile);
        View attendingsTile = root.findViewById(R.id.attendingsTile);
        AttUi.bindTile(residentsTile, R.drawable.ic_group, residents, R.string.admin_tile_residents, R.color.mv_primary);
        AttUi.bindTile(attendingsTile, R.drawable.ic_school, attendings, R.string.admin_tile_attendings, R.color.mv_secondary);
        AttUi.bindTile(root.findViewById(R.id.casesTile), R.drawable.ic_list, all.size(), R.string.admin_tile_cases, R.color.mv_text);
        AttUi.bindTile(root.findViewById(R.id.pendingTile), R.drawable.ic_review, pending, R.string.admin_tile_pending, R.color.status_pending);
        AttUi.bindTile(root.findViewById(R.id.approvedTile), R.drawable.ic_check_circle, approved, R.string.admin_tile_approved, R.color.status_approved);
        AttUi.bindTile(root.findViewById(R.id.flaggedTile), R.drawable.ic_flag, flagged, R.string.admin_tile_flagged, R.color.status_flagged);

        // The two people tiles jump to the Users tab.
        View.OnClickListener toUsers = v -> {
            if (requireActivity() instanceof MainActivity) ((MainActivity) requireActivity()).showTab(R.id.nav_users);
        };
        AttUi.makeTileClickable(residentsTile, toUsers);
        AttUi.makeTileClickable(attendingsTile, toUsers);
    }

    // ---- cases per year level -----------------------------------------------------------

    private void bindYearBar(List<User> allUsers, List<PatientCase> all) {
        Map<Long, Integer> yearOf = new HashMap<>();
        for (User u : allUsers) if (u.isResident()) yearOf.put(u.getId(), u.getYearLevel());
        int[] perYear = new int[5];
        for (PatientCase c : all) {
            Integer y = yearOf.get(c.getResidentId());
            if (y != null && y >= 1 && y <= 4) perYear[y]++;
        }
        List<String> labels = new ArrayList<>();
        List<Integer> values = new ArrayList<>();
        for (int y = 1; y <= 4; y++) {
            labels.add(getString(R.string.admin_year_label_fmt, y));
            values.add(perYear[y]);
        }
        ChartStyle.styleBar((BarChart) root.findViewById(R.id.yearBar), labels,
                all.isEmpty() ? new ArrayList<>() : values, getString(R.string.admin_no_data));
    }

    // ---- workload distribution ----------------------------------------------------------

    private void bindWorkload(List<User> residents, List<PatientCase> all) {
        // 1. Count cases and compare each resident with their year-level average (+/- 25%).
        Map<Long, Integer> counts = new HashMap<>();
        for (PatientCase c : all) counts.put(c.getResidentId(), counts.getOrDefault(c.getResidentId(), 0) + 1);
        List<WorkloadStats.Resident> input = new ArrayList<>();
        for (User r : residents) input.add(new WorkloadStats.Resident(r.getId(), r.getYearLevel(), counts.getOrDefault(r.getId(), 0)));
        List<WorkloadStats.Row> rows = WorkloadStats.compute(input, WorkloadStats.DEFAULT_TOLERANCE);
        Map<Long, User> byId = new HashMap<>();
        for (User r : residents) byId.put(r.getId(), r);

        // 2. One block per year level.
        LinearLayout box = root.findViewById(R.id.workloadLl);
        box.removeAllViews();
        int over = 0, under = 0;
        for (int year = 1; year <= 4; year++) {
            List<WorkloadStats.Row> yearRows = new ArrayList<>();
            for (WorkloadStats.Row row : rows) if (row.getYearLevel() == year) yearRows.add(row);

            TextView heading = new TextView(requireContext());
            heading.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleSmall);
            heading.setTextColor(requireContext().getColor(R.color.mv_secondary));
            heading.setPadding(0, AttUi.dp(requireContext(), year == 1 ? 12 : 16), 0, AttUi.dp(requireContext(), 2));
            heading.setText(yearRows.isEmpty()
                    ? getString(R.string.admin_workload_year_empty_fmt, year)
                    : getString(R.string.admin_workload_year_fmt, year,
                            String.format(Locale.US, "%.1f", yearRows.get(0).getYearAverage())));
            box.addView(heading);

            for (WorkloadStats.Row row : yearRows) {
                AttUi.addWorkloadRow(box, byId.get(row.getResidentId()).getDisplayName(), row);
                if (row.getLevel() == WorkloadStats.Level.OVER) over++;
                if (row.getLevel() == WorkloadStats.Level.UNDER) under++;
            }
        }
        TextView summary = root.findViewById(R.id.workloadSummaryTv);
        summary.setText(over + under == 0 ? getString(R.string.admin_workload_balanced)
                : getString(R.string.admin_workload_summary_fmt, over, under));
    }

    // ---- OB vs GYN ----------------------------------------------------------------------

    private void bindCategoryPie(List<PatientCase> all) {
        Map<String, Integer> byCategory = CaseStats.countBy(all, PatientCase::getCategory);
        Map<String, Integer> labelled = new LinkedHashMap<>();
        // Fixed order (OB first) so the colours do not swap between visits.
        if (byCategory.containsKey(PatientCase.CATEGORY_OB)) {
            labelled.put(getString(R.string.admin_category_ob), byCategory.get(PatientCase.CATEGORY_OB));
        }
        if (byCategory.containsKey(PatientCase.CATEGORY_GYN)) {
            labelled.put(getString(R.string.admin_category_gyn), byCategory.get(PatientCase.CATEGORY_GYN));
        }
        ChartStyle.stylePie((PieChart) root.findViewById(R.id.categoryPie), labelled,
                getResources().getQuantityString(R.plurals.att_pie_total_fmt, all.size(), all.size()),
                "", getString(R.string.admin_no_data));
    }
}
