package com.itismob.s01.dumpit.theodore.mco2.ui.attending;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.transition.TransitionManager;
import androidx.viewpager2.widget.ViewPager2;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.itismob.s01.dumpit.theodore.mco2.MainActivity;
import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.data.CaseRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.ReferenceRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.SessionManager;
import com.itismob.s01.dumpit.theodore.mco2.data.UserRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.Refreshable;
import com.itismob.s01.dumpit.theodore.mco2.util.CaseStats;
import com.itismob.s01.dumpit.theodore.mco2.util.ChartBuckets;
import com.itismob.s01.dumpit.theodore.mco2.util.ProgressSummary;
import com.itismob.s01.dumpit.theodore.mco2.util.WorkloadStats;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Attending Dashboard (owner: Estrella). For the logged-in attending's residents: review
 * totals, cases per resident (bar graph), a pie-chart slideshow of case types per resident,
 * a resident progress table with per-procedure drop-downs, and workload distribution.
 */
public class AttendingDashboardFragment extends Fragment implements Refreshable {

    private View contentLl, emptyState;
    private TextView welcomeTv, overviewTv, workloadNoteTv;
    private View reviewedTile, approvedTile, flaggedTile, pendingTile;
    private BarChart casesBar;
    private ViewPager2 piePager;
    private LinearLayout pieDotsLl, progressTableLl, workloadLl;
    private PieAdapter pieAdapter;

    private CaseRepository cases;
    private UserRepository users;
    private ReferenceRepository reference;
    private long attendingId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_attending_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        cases = new CaseRepository(requireContext());
        users = new UserRepository(requireContext());
        reference = new ReferenceRepository(requireContext());
        attendingId = new SessionManager(requireContext()).getUserId();

        contentLl = view.findViewById(R.id.contentLl);
        emptyState = view.findViewById(R.id.emptyState);
        welcomeTv = view.findViewById(R.id.welcomeTv);
        overviewTv = view.findViewById(R.id.overviewTv);
        workloadNoteTv = view.findViewById(R.id.workloadNoteTv);
        reviewedTile = view.findViewById(R.id.reviewedTile);
        approvedTile = view.findViewById(R.id.approvedTile);
        flaggedTile = view.findViewById(R.id.flaggedTile);
        pendingTile = view.findViewById(R.id.pendingTile);
        casesBar = view.findViewById(R.id.casesBar);
        piePager = view.findViewById(R.id.piePager);
        pieDotsLl = view.findViewById(R.id.pieDotsLl);
        progressTableLl = view.findViewById(R.id.progressTableLl);
        workloadLl = view.findViewById(R.id.workloadLl);

        AttUi.bindEmpty(emptyState, R.drawable.ic_group, R.string.att_dash_empty_title, R.string.att_dash_empty_message);

        // The slideshow adapter is created once; its slides are replaced on every reload.
        pieAdapter = new PieAdapter();
        piePager.setAdapter(pieAdapter);
        piePager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                highlightDot(position);
            }
        });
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

    /** Reads everything again so the numbers are fresh after a review. */
    private void load() {
        // 1. My residents and all of their cases.
        User me = users.getUser(attendingId);
        List<User> residents = users.getResidentsOf(attendingId);
        List<PatientCase> myCases = cases.getCasesForAttending(attendingId);
        Map<Long, List<PatientCase>> byResident = new HashMap<>();
        for (PatientCase c : myCases) {
            byResident.computeIfAbsent(c.getResidentId(), k -> new ArrayList<>()).add(c);
        }

        welcomeTv.setText(getString(R.string.att_dash_welcome_fmt, me == null ? "" : me.getDisplayName()));
        overviewTv.setText(getResources().getQuantityString(R.plurals.att_dash_overview_fmt, residents.size(), residents.size()));
        boolean none = residents.isEmpty();
        emptyState.setVisibility(none ? View.VISIBLE : View.GONE);
        contentLl.setVisibility(none ? View.GONE : View.VISIBLE);
        if (none) return;

        // 2. Build each section.
        bindTiles(myCases);
        bindBar(residents, byResident);
        bindPies(residents, byResident);
        bindProgress(residents, byResident);
        bindWorkload(residents);
    }

    // ---- 1. tiles -----------------------------------------------------------------------

    private void bindTiles(List<PatientCase> myCases) {
        int approved = 0, flagged = 0, pending = 0;
        for (PatientCase c : myCases) {
            if (c.isApproved()) approved++;
            else if (c.isFlagged()) flagged++;
            else pending++;
        }
        AttUi.bindTile(reviewedTile, R.drawable.ic_done_all, approved + flagged, R.string.att_tile_reviewed, R.color.mv_secondary);
        AttUi.bindTile(approvedTile, R.drawable.ic_check_circle, approved, R.string.att_tile_approved, R.color.status_approved);
        AttUi.bindTile(flaggedTile, R.drawable.ic_flag, flagged, R.string.att_tile_flagged, R.color.status_flagged);
        AttUi.bindTile(pendingTile, R.drawable.ic_review, pending, R.string.att_tile_pending, R.color.status_pending);

        // Pending is the one to act on: tap → the Review tab of the task bar.
        AttUi.makeTileClickable(pendingTile, v -> {
            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).showTab(R.id.nav_review);
            }
        });
    }

    // ---- 2. bar graph -------------------------------------------------------------------

    private void bindBar(List<User> residents, Map<Long, List<PatientCase>> byResident) {
        List<String> labels = new ArrayList<>();
        List<Integer> values = new ArrayList<>();
        boolean any = false;
        for (User r : residents) {
            int n = byResident.containsKey(r.getId()) ? byResident.get(r.getId()).size() : 0;
            labels.add(r.getLastName());      // surname keeps the axis readable
            values.add(n);
            any |= n > 0;
        }
        ChartStyle.styleBar(casesBar, labels, any ? values : new ArrayList<>(), getString(R.string.att_chart_no_data));
    }

    // ---- 3. pie slideshow ---------------------------------------------------------------

    private void bindPies(List<User> residents, Map<Long, List<PatientCase>> byResident) {
        // 1. One slide per resident: their procedures, top 5 plus "Other".
        List<PieAdapter.Slide> slides = new ArrayList<>();
        String other = getString(R.string.att_pie_other);
        for (User r : residents) {
            List<PatientCase> list = byResident.containsKey(r.getId()) ? byResident.get(r.getId()) : new ArrayList<>();
            Map<String, Integer> top = ChartBuckets.topWithOther(
                    CaseStats.countBy(list, PatientCase::getProcedure), 5, other);
            slides.add(new PieAdapter.Slide(
                    getString(R.string.att_pie_page_fmt, r.getDisplayName(), r.getYearLevel()),
                    getResources().getQuantityString(R.plurals.att_pie_total_fmt, list.size(), list.size()),
                    list.isEmpty() ? new HashMap<>() : top));
        }
        pieAdapter.setSlides(slides);

        // 2. Page indicator dots.
        pieDotsLl.removeAllViews();
        pieDotsLl.setVisibility(slides.size() > 1 ? View.VISIBLE : View.GONE);
        for (int i = 0; i < slides.size(); i++) {
            View dot = new View(requireContext());
            int size = AttUi.dp(requireContext(), 8);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMargins(size / 2, 0, size / 2, 0);
            dot.setLayoutParams(lp);
            pieDotsLl.addView(dot);
        }
        highlightDot(Math.min(piePager.getCurrentItem(), Math.max(0, slides.size() - 1)));
    }

    private void highlightDot(int selected) {
        for (int i = 0; i < pieDotsLl.getChildCount(); i++) {
            pieDotsLl.getChildAt(i).setBackgroundResource(i == selected
                    ? R.drawable.att_dot_selected : R.drawable.att_dot_default);
        }
    }

    /** Slides of the slideshow: a title and one pie chart each. */
    private static class PieAdapter extends RecyclerView.Adapter<PieAdapter.Holder> {

        static class Slide {
            final String title, subtitle;
            final Map<String, Integer> counts;

            Slide(String title, String subtitle, Map<String, Integer> counts) {
                this.title = title;
                this.subtitle = subtitle;
                this.counts = counts;
            }
        }

        private final List<Slide> slides = new ArrayList<>();

        void setSlides(List<Slide> newSlides) {
            slides.clear();
            slides.addAll(newSlides);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_att_pie_page, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            Slide s = slides.get(position);
            h.titleTv.setText(s.title);
            h.subtitleTv.setText(s.subtitle);
            ChartStyle.stylePie(h.pie, s.counts, s.subtitle,
                    h.itemView.getContext().getString(R.string.att_pie_other),
                    h.itemView.getContext().getString(R.string.att_chart_no_data));
        }

        @Override
        public int getItemCount() { return slides.size(); }

        static class Holder extends RecyclerView.ViewHolder {
            final TextView titleTv, subtitleTv;
            final PieChart pie;

            Holder(@NonNull View itemView) {
                super(itemView);
                titleTv = itemView.findViewById(R.id.pieTitleTv);
                subtitleTv = itemView.findViewById(R.id.pieSubtitleTv);
                pie = itemView.findViewById(R.id.residentPie);
            }
        }
    }

    // ---- 4. progress table --------------------------------------------------------------

    private void bindProgress(List<User> residents, Map<Long, List<PatientCase>> byResident) {
        progressTableLl.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (User r : residents) {
            // 1. Only approved cases count toward the board minimums.
            List<PatientCase> mine = byResident.containsKey(r.getId()) ? byResident.get(r.getId()) : new ArrayList<>();
            List<CaseStats.Progress> progress = CaseStats.requirementProgress(
                    CaseStats.approvedOnly(mine), reference.getRequirements(r.getYearLevel()));
            boolean accomplished = ProgressSummary.allMet(progress);

            // 2. The visible row: name, year level, yes / not yet.
            View row = inflater.inflate(R.layout.item_att_progress_row, progressTableLl, false);
            ((TextView) row.findViewById(R.id.progressNameTv)).setText(r.getDisplayName());
            ((TextView) row.findViewById(R.id.progressYearTv)).setText(String.valueOf(r.getYearLevel()));
            TextView badge = row.findViewById(R.id.progressBadgeTv);
            if (accomplished) AttUi.paintGood(badge, getString(R.string.att_progress_yes));
            else AttUi.paintWarn(badge, getString(R.string.att_progress_no));

            // 3. The drop-down: procedure, accomplished, needed.
            fillRequirementDetails(row, progress, inflater);
            View header = row.findViewById(R.id.progressHeaderLl);
            View detail = row.findViewById(R.id.progressDetailLl);
            ImageView chevron = row.findViewById(R.id.progressChevronIv);
            header.setOnClickListener(v -> {
                boolean open = detail.getVisibility() != View.VISIBLE;
                TransitionManager.beginDelayedTransition(progressTableLl);
                detail.setVisibility(open ? View.VISIBLE : View.GONE);
                chevron.animate().rotation(open ? 270 : 90).setDuration(150).start();
            });
            progressTableLl.addView(row);
        }
    }

    private void fillRequirementDetails(View row, List<CaseStats.Progress> progress, LayoutInflater inflater) {
        TextView summary = row.findViewById(R.id.progressSummaryTv);
        LinearProgressIndicator bar = row.findViewById(R.id.progressBar);
        LinearLayout reqs = row.findViewById(R.id.progressReqsLl);
        if (progress.isEmpty()) {
            summary.setText(R.string.att_progress_none);
            bar.setVisibility(View.GONE);
            return;
        }
        int overall = ProgressSummary.overallPercent(progress);
        summary.setText(getString(R.string.att_progress_met_fmt, ProgressSummary.metCount(progress), progress.size(), overall));
        bar.setProgress(overall);
        for (CaseStats.Progress p : progress) {
            View line = inflater.inflate(R.layout.item_att_req_row, reqs, false);
            ((TextView) line.findViewById(R.id.reqProcedureTv)).setText(p.getProcedure());
            TextView done = line.findViewById(R.id.reqDoneTv);
            done.setText(String.valueOf(p.getDone()));
            done.setTextColor(ContextCompat.getColor(requireContext(), p.isMet() ? R.color.status_approved : R.color.status_pending));
            ((TextView) line.findViewById(R.id.reqNeededTv)).setText(String.valueOf(p.getMinimum()));
            reqs.addView(line);
        }
    }

    // ---- 5. workload distribution -------------------------------------------------------

    private void bindWorkload(List<User> myResidents) {
        // 1. Compare against everyone in the department, so a lone Year 3 still has a benchmark.
        List<User> everyone = users.getResidents();
        Map<Long, Integer> counts = new HashMap<>();
        for (PatientCase c : cases.getAllCases()) counts.put(c.getResidentId(), counts.getOrDefault(c.getResidentId(), 0) + 1);
        List<WorkloadStats.Resident> input = new ArrayList<>();
        for (User r : everyone) input.add(new WorkloadStats.Resident(r.getId(), r.getYearLevel(), counts.getOrDefault(r.getId(), 0)));
        List<WorkloadStats.Row> rows = WorkloadStats.compute(input, WorkloadStats.DEFAULT_TOLERANCE);

        // 2. Show only my residents, lowest year level first.
        Map<Long, User> mine = new HashMap<>();
        for (User r : myResidents) mine.put(r.getId(), r);
        List<WorkloadStats.Row> shown = new ArrayList<>();
        for (WorkloadStats.Row row : rows) if (mine.containsKey(row.getResidentId())) shown.add(row);
        shown.sort(Comparator.comparingInt(WorkloadStats.Row::getYearLevel));

        workloadLl.removeAllViews();
        boolean anyOver = false, anyUnder = false;
        for (WorkloadStats.Row row : shown) {
            AttUi.addWorkloadRow(workloadLl, mine.get(row.getResidentId()).getDisplayName(), row);
            anyOver |= row.getLevel() == WorkloadStats.Level.OVER;
            anyUnder |= row.getLevel() == WorkloadStats.Level.UNDER;
        }
        StringBuilder note = new StringBuilder();
        if (anyOver) note.append(getString(R.string.att_workload_legend_over));
        if (anyOver && anyUnder) note.append('\n');
        if (anyUnder) note.append(getString(R.string.att_workload_legend_under));
        workloadNoteTv.setText(note);
        workloadNoteTv.setVisibility(note.length() == 0 ? View.GONE : View.VISIBLE);
    }
}
