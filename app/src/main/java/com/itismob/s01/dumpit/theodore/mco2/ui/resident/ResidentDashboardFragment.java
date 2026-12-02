package com.itismob.s01.dumpit.theodore.mco2.ui.resident;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.github.mikephil.charting.charts.HorizontalBarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.itismob.s01.dumpit.theodore.mco2.MainActivity;
import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.data.CaseRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.ReferenceRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.SessionManager;
import com.itismob.s01.dumpit.theodore.mco2.data.UserRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.ui.cases.CaseDetailActivity;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.CaseAdapter;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.Refreshable;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;
import com.itismob.s01.dumpit.theodore.mco2.util.CaseStats;
import com.itismob.s01.dumpit.theodore.mco2.util.DateUtils;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Resident Dashboard (owner: Dumpit). One scrolling column of cards: greeting and totals,
 * countdown to the next evaluation, progress toward the year's minimum requirements,
 * charts of accomplished (approved) cases, the monthly trend, and short lists of cases
 * awaiting review and cases for revision.
 * Also reused by the attending's Resident Detail screen, so it only touches
 * {@link MainActivity} when it is really hosted there.
 */
public class ResidentDashboardFragment extends Fragment implements Refreshable {

    public static final String ARG_RESIDENT_ID = "residentId";

    private static final int TOP_PROCEDURES = 6;
    private static final int TREND_MONTHS = 6;
    private static final int LIST_PREVIEW = 3;

    private long residentId;
    private boolean firstLoad = true;

    private UserRepository users;
    private CaseRepository cases;
    private ReferenceRepository refs;

    private TextView greetingTv, subtitleTv, totalTv, approvedTv;
    private TextView evalDaysTv, evalCaptionTv;
    private TextView reqSubtitleTv, reqEmptyTv;
    private LinearLayout reqContainer;
    private View accEmpty, accContent;
    private TextView procSubtitleTv, routineTv, complexTv;
    private HorizontalBarChart procedureChart;
    private PieChart roleChart;
    private LineChart trendChart;
    private TextView trendEmptyTv;
    private TextView pendingTitleTv, revisionTitleTv;
    private MaterialButton pendingSeeAllBtn, revisionSeeAllBtn;
    private RecyclerView pendingRv, revisionRv;
    private View pendingEmpty, revisionEmpty;

    public static ResidentDashboardFragment newInstance(long residentId) {
        ResidentDashboardFragment f = new ResidentDashboardFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_RESIDENT_ID, residentId);
        f.setArguments(args);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_resident_dashboard, container, false);
        Context ctx = requireContext();
        residentId = getArguments() == null ? 0 : getArguments().getLong(ARG_RESIDENT_ID);
        users = new UserRepository(ctx);
        cases = new CaseRepository(ctx);
        refs = new ReferenceRepository(ctx);

        // 1. Find the views.
        greetingTv = view.findViewById(R.id.dashGreetingTv);
        subtitleTv = view.findViewById(R.id.dashSubtitleTv);
        totalTv = view.findViewById(R.id.dashTotalTv);
        approvedTv = view.findViewById(R.id.dashApprovedTv);
        evalDaysTv = view.findViewById(R.id.dashEvalDaysTv);
        evalCaptionTv = view.findViewById(R.id.dashEvalCaptionTv);
        reqSubtitleTv = view.findViewById(R.id.dashReqSubtitleTv);
        reqEmptyTv = view.findViewById(R.id.dashReqEmptyTv);
        reqContainer = view.findViewById(R.id.dashReqContainer);
        accEmpty = view.findViewById(R.id.dashAccEmpty);
        accContent = view.findViewById(R.id.dashAccContent);
        procSubtitleTv = view.findViewById(R.id.dashProcSubtitleTv);
        routineTv = view.findViewById(R.id.dashRoutineTv);
        complexTv = view.findViewById(R.id.dashComplexTv);
        procedureChart = view.findViewById(R.id.dashProcedureChart);
        roleChart = view.findViewById(R.id.dashRoleChart);
        trendChart = view.findViewById(R.id.dashTrendChart);
        trendEmptyTv = view.findViewById(R.id.dashTrendEmptyTv);
        pendingTitleTv = view.findViewById(R.id.dashPendingTitleTv);
        revisionTitleTv = view.findViewById(R.id.dashRevisionTitleTv);
        pendingSeeAllBtn = view.findViewById(R.id.dashPendingSeeAllBtn);
        revisionSeeAllBtn = view.findViewById(R.id.dashRevisionSeeAllBtn);
        pendingRv = view.findViewById(R.id.dashPendingRv);
        revisionRv = view.findViewById(R.id.dashRevisionRv);
        pendingEmpty = view.findViewById(R.id.dashPendingEmpty);
        revisionEmpty = view.findViewById(R.id.dashRevisionEmpty);

        // 2. Empty-state messages and the lists inside the scrolling page.
        setupEmptyState(accEmpty, R.string.dash_acc_empty, R.drawable.ic_bar_chart);
        setupEmptyState(pendingEmpty, R.string.dash_pending_empty, R.drawable.ic_review);
        setupEmptyState(revisionEmpty, R.string.dash_revision_empty, R.drawable.ic_flag);
        for (RecyclerView rv : new RecyclerView[]{pendingRv, revisionRv}) {
            rv.setLayoutManager(new LinearLayoutManager(ctx));
            rv.setNestedScrollingEnabled(false);
        }

        // 3. "See all" jumps to the My Cases tab (only when hosted in the home screen).
        View.OnClickListener seeAll = v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).showTab(R.id.nav_my_cases);
            }
        };
        pendingSeeAllBtn.setOnClickListener(seeAll);
        revisionSeeAllBtn.setOnClickListener(seeAll);
        boolean inHome = getActivity() instanceof MainActivity;
        pendingSeeAllBtn.setVisibility(inHome ? View.VISIBLE : View.GONE);
        revisionSeeAllBtn.setVisibility(inHome ? View.VISIBLE : View.GONE);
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

    // ---- loading -------------------------------------------------------------------------

    /** Reads the resident's cases and fills every card. */
    private void load() {
        User resident = users.getUser(residentId);
        if (resident == null) return;

        // 1. Counting: everything is derived from the resident's cases via CaseStats.
        List<PatientCase> all = cases.getCasesForResident(residentId);
        List<PatientCase> approved = CaseStats.approvedOnly(all);
        List<PatientCase> pending = new ArrayList<>();
        List<PatientCase> revision = new ArrayList<>();
        for (PatientCase c : all) {
            if (c.isPending()) pending.add(c);
            else if (c.isFlagged()) revision.add(c);
        }

        // 2. Fill each card.
        showHeader(resident, all.size(), approved.size());
        showEvaluation();
        showRequirements(resident.getYearLevel(), approved);
        showAccomplished(approved);
        showTrend(all);
        showCaseList(pendingTitleTv, pendingSeeAllBtn, pendingRv, pendingEmpty,
                R.string.dash_pending_title, pending);
        showCaseList(revisionTitleTv, revisionSeeAllBtn, revisionRv, revisionEmpty,
                R.string.dash_revision_title, revision);
        firstLoad = false;
    }

    private void showHeader(User resident, int total, int approved) {
        Context ctx = requireContext();
        boolean isMe = new SessionManager(ctx).getUserId() == resident.getId();
        if (isMe) {
            int hour = LocalTime.now().getHour();
            int fmt = hour < 12 ? R.string.dash_greeting_morning_fmt
                    : hour < 18 ? R.string.dash_greeting_afternoon_fmt : R.string.dash_greeting_evening_fmt;
            greetingTv.setText(getString(fmt, resident.getFirstName()));
        } else {
            greetingTv.setText(resident.getDisplayName());      // an attending looking at a resident
        }
        String rotation = resident.getRotation();
        subtitleTv.setText(rotation == null || rotation.isEmpty()
                ? getString(R.string.dash_subtitle_no_rotation_fmt, resident.getYearLevel())
                : getString(R.string.dash_subtitle_fmt, resident.getYearLevel(), rotation));
        totalTv.setText(String.valueOf(total));
        approvedTv.setText(String.valueOf(approved));
    }

    private void showEvaluation() {
        String today = DateUtils.today();
        String next = CaseStats.nextEvaluation(refs.getEvaluationDates(), today);
        if (next.isEmpty()) {
            evalDaysTv.setText("—");
            evalCaptionTv.setText(R.string.dash_eval_none_caption);
            return;
        }
        int days = (int) DateUtils.daysBetween(today, next);
        String date = DateUtils.display(next);
        if (days == 0) {
            evalDaysTv.setText(R.string.dash_eval_today);
            evalCaptionTv.setText(getString(R.string.dash_eval_today_caption, date));
        } else {
            evalDaysTv.setText(String.valueOf(days));
            evalCaptionTv.setText(getResources().getQuantityString(R.plurals.dash_eval_caption, days, date));
        }
    }

    private void showRequirements(int yearLevel, List<PatientCase> approved) {
        reqContainer.removeAllViews();
        reqSubtitleTv.setText(getString(R.string.dash_req_subtitle_fmt, yearLevel));
        List<CaseStats.Progress> progress =
                CaseStats.requirementProgress(approved, refs.getRequirements(yearLevel));
        if (progress.isEmpty()) {
            reqEmptyTv.setVisibility(View.VISIBLE);
            reqEmptyTv.setText(getString(R.string.dash_req_empty_fmt, yearLevel));
            return;
        }
        reqEmptyTv.setVisibility(View.GONE);
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (CaseStats.Progress p : progress) {
            View row = inflater.inflate(R.layout.item_dash_requirement, reqContainer, false);
            ((TextView) row.findViewById(R.id.reqNameTv)).setText(p.getProcedure());
            ((TextView) row.findViewById(R.id.reqCountTv)).setText(
                    getString(R.string.dash_req_count_fmt, p.getDone(), p.getMinimum()));
            LinearProgressIndicator bar = row.findViewById(R.id.reqProgress);
            bar.setIndicatorColor(ContextCompat.getColor(requireContext(),
                    p.isMet() ? R.color.status_approved : R.color.mv_primary));
            bar.setProgressCompat(p.getPercent(), !firstLoad);
            row.findViewById(R.id.reqDoneIv).setVisibility(p.isMet() ? View.VISIBLE : View.GONE);
            reqContainer.addView(row);
        }
    }

    // ---- accomplished cases (approved only) -----------------------------------------------

    private void showAccomplished(List<PatientCase> approved) {
        boolean empty = approved.isEmpty();
        accEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        accContent.setVisibility(empty ? View.GONE : View.VISIBLE);
        if (empty) return;

        Map<String, Integer> byProcedure = CaseStats.countBy(approved, PatientCase::getProcedure);
        Map<String, Integer> byRole = CaseStats.countBy(approved, PatientCase::getResidentRole);
        Map<String, Integer> byComplexity = CaseStats.countBy(approved, PatientCase::getComplexity);

        procSubtitleTv.setText(getString(R.string.dash_proc_subtitle_fmt,
                Math.min(TOP_PROCEDURES, byProcedure.size())));
        routineTv.setText(String.valueOf(byComplexity.getOrDefault(PatientCase.COMPLEXITY_ROUTINE, 0)));
        complexTv.setText(String.valueOf(byComplexity.getOrDefault(PatientCase.COMPLEXITY_COMPLEX, 0)));
        showProcedureChart(byProcedure);
        showRoleChart(byRole, approved.size());
    }

    private void showProcedureChart(Map<String, Integer> byProcedure) {
        List<String> names = new ArrayList<>();
        List<Integer> values = new ArrayList<>();
        for (Map.Entry<String, Integer> e : byProcedure.entrySet()) {
            if (names.size() == TOP_PROCEDURES) break;
            names.add(shorten(e.getKey()));
            values.add(e.getValue());
        }
        // A horizontal chart draws index 0 at the bottom; flip so the biggest bar is on top.
        int n = names.size();
        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        int max = 1;
        for (int i = 0; i < n; i++) {
            int v = values.get(n - 1 - i);
            entries.add(new BarEntry(i, v));
            labels.add(names.get(n - 1 - i));
            max = Math.max(max, v);
        }

        BarDataSet set = new BarDataSet(entries, "");
        set.setColor(color(R.color.chart_1));
        set.setValueTextSize(12f);
        set.setValueTextColor(color(R.color.mv_text));
        set.setValueFormatter(wholeNumbers());
        BarData data = new BarData(set);
        data.setBarWidth(0.6f);

        HorizontalBarChart chart = procedureChart;
        styleBasicChart(chart);
        chart.setExtraLeftOffset(10f);                   // MPAndroidChart measures the labels a few px short; stops "Normal…" losing its first letter
        chart.getLegend().setEnabled(false);
        XAxis x = chart.getXAxis();
        x.setPosition(XAxis.XAxisPosition.BOTTOM);       // the left edge on a horizontal chart
        x.setDrawGridLines(false);
        x.setDrawAxisLine(false);
        x.setGranularity(1f);
        x.setLabelCount(n);
        x.setTextSize(11f);
        x.setTextColor(color(R.color.mv_text));
        x.setValueFormatter(new IndexAxisValueFormatter(labels));
        YAxis value = chart.getAxisLeft();               // the value scale, hidden: bars carry their own numbers
        value.setAxisMinimum(0f);
        value.setAxisMaximum(max * 1.25f);
        value.setDrawGridLines(false);
        value.setDrawLabels(false);
        value.setDrawAxisLine(false);
        chart.getAxisRight().setEnabled(false);
        chart.setData(data);
        chart.setFitBars(true);
        if (firstLoad) chart.animateY(600);
        chart.invalidate();
    }

    private void showRoleChart(Map<String, Integer> byRole, int total) {
        List<PieEntry> entries = new ArrayList<>();
        for (Map.Entry<String, Integer> e : byRole.entrySet()) {
            entries.add(new PieEntry(e.getValue(), e.getKey()));
        }
        PieDataSet set = new PieDataSet(entries, "");
        set.setColors(chartColors());
        set.setSliceSpace(2f);
        set.setValueTextSize(13f);
        set.setValueTextColor(Color.WHITE);
        set.setValueFormatter(wholeNumbers());

        PieChart chart = roleChart;
        chart.getDescription().setEnabled(false);
        chart.setTouchEnabled(false);
        chart.setDrawEntryLabels(false);
        chart.setDrawHoleEnabled(true);
        chart.setHoleRadius(55f);
        chart.setTransparentCircleRadius(0f);
        chart.setHoleColor(Color.TRANSPARENT);
        chart.setCenterText(getString(R.string.dash_role_center_fmt, total));
        chart.setCenterTextSize(16f);
        chart.setCenterTextColor(color(R.color.mv_text));
        chart.setExtraOffsets(0f, 0f, 0f, 4f);
        Legend legend = chart.getLegend();
        legend.setEnabled(true);
        legend.setForm(Legend.LegendForm.CIRCLE);
        legend.setTextSize(12f);
        legend.setTextColor(color(R.color.mv_text));
        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
        legend.setOrientation(Legend.LegendOrientation.HORIZONTAL);
        legend.setWordWrapEnabled(true);
        chart.setData(new PieData(set));
        if (firstLoad) chart.animateY(600);
        chart.invalidate();
    }

    // ---- monthly trend (all logged cases) -------------------------------------------------

    private void showTrend(List<PatientCase> all) {
        Map<String, Integer> trend = CaseStats.monthlyTrend(all, DateUtils.today(), TREND_MONTHS);
        int total = 0, max = 1;
        List<Entry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        int i = 0;
        for (Map.Entry<String, Integer> e : trend.entrySet()) {
            entries.add(new Entry(i++, e.getValue()));
            labels.add(DateUtils.monthLabel(e.getKey() + "-01").substring(0, 3));
            total += e.getValue();
            max = Math.max(max, e.getValue());
        }
        trendEmptyTv.setVisibility(total == 0 ? View.VISIBLE : View.GONE);
        trendChart.setVisibility(total == 0 ? View.GONE : View.VISIBLE);
        if (total == 0) return;

        LineDataSet set = new LineDataSet(entries, "");
        set.setColor(color(R.color.chart_1));
        set.setLineWidth(2.5f);
        set.setCircleColor(color(R.color.chart_1));
        set.setCircleRadius(4f);
        set.setCircleHoleColor(Color.WHITE);
        set.setMode(LineDataSet.Mode.LINEAR);   // straight lines: curves overshoot real counts
        set.setDrawFilled(true);
        set.setFillColor(color(R.color.chart_1));
        set.setFillAlpha(40);
        set.setValueTextSize(11f);
        set.setValueTextColor(color(R.color.mv_text));
        set.setValueFormatter(wholeNumbers());

        LineChart chart = trendChart;
        styleBasicChart(chart);
        chart.getLegend().setEnabled(false);
        XAxis x = chart.getXAxis();
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setDrawGridLines(false);
        x.setGranularity(1f);
        x.setLabelCount(labels.size());
        x.setTextSize(11f);
        x.setTextColor(color(R.color.mv_text_muted));
        x.setValueFormatter(new IndexAxisValueFormatter(labels));
        YAxis left = chart.getAxisLeft();
        left.setAxisMinimum(0f);
        left.setAxisMaximum(max * 1.3f);
        left.setGranularity(1f);
        left.setTextColor(color(R.color.mv_text_muted));
        left.setGridColor(color(R.color.mv_surface_variant));
        left.setDrawAxisLine(false);
        chart.getAxisRight().setEnabled(false);
        chart.setData(new LineData(set));
        if (firstLoad) chart.animateX(600);
        chart.invalidate();
    }

    // ---- pending / for-revision lists -----------------------------------------------------

    private void showCaseList(TextView titleTv, MaterialButton seeAllBtn, RecyclerView rv, View emptyView,
                              int titleRes, List<PatientCase> list) {
        titleTv.setText(getString(R.string.dash_section_count_fmt, getString(titleRes), list.size()));
        boolean empty = list.isEmpty();
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        rv.setVisibility(empty ? View.GONE : View.VISIBLE);
        if (empty) {
            seeAllBtn.setVisibility(View.GONE);
            return;
        }
        seeAllBtn.setVisibility(getActivity() instanceof MainActivity ? View.VISIBLE : View.GONE);
        Map<Long, String> names = UiUtils.nameMap(users.getAllUsers());
        CaseAdapter adapter = new CaseAdapter(names, false, this::openCase);
        adapter.setCases(new ArrayList<>(list.subList(0, Math.min(LIST_PREVIEW, list.size()))));
        rv.setAdapter(adapter);
    }

    private void openCase(PatientCase c) {
        Intent intent = new Intent(requireContext(), CaseDetailActivity.class);
        intent.putExtra(CaseDetailActivity.EXTRA_CASE_NUMBER, c.getCaseNumber());
        startActivity(intent);
    }

    // ---- small helpers --------------------------------------------------------------------

    private void setupEmptyState(View emptyView, int messageRes, int iconRes) {
        ((TextView) emptyView.findViewById(R.id.emptyMessageTv)).setText(messageRes);
        ((ImageView) emptyView.findViewById(R.id.emptyIconIv)).setImageResource(iconRes);
    }

    /** Settings every chart on this page shares. */
    private void styleBasicChart(com.github.mikephil.charting.charts.BarLineChartBase<?> chart) {
        chart.getDescription().setEnabled(false);
        chart.setTouchEnabled(false);
        chart.setDrawGridBackground(false);
        chart.setNoDataText("");
        chart.setExtraBottomOffset(4f);
    }

    /** Long names do not fit beside a bar; keep the start and add an ellipsis. */
    private static String shorten(String name) {
        return name.length() <= 22 ? name : name.substring(0, 21).trim() + "…";
    }

    private int color(int colorRes) { return ContextCompat.getColor(requireContext(), colorRes); }

    private List<Integer> chartColors() {
        int[] res = {R.color.chart_1, R.color.chart_2, R.color.chart_3, R.color.chart_4, R.color.chart_5, R.color.chart_6};
        List<Integer> colors = new ArrayList<>();
        for (int r : res) colors.add(color(r));
        return colors;
    }

    private static ValueFormatter wholeNumbers() {
        return new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) { return String.valueOf((int) value); }
        };
    }
}
