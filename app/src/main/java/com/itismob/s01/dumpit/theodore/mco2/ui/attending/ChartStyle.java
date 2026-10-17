package com.itismob.s01.dumpit.theodore.mco2.ui.attending;

import android.content.Context;
import android.graphics.Color;

import androidx.core.content.ContextCompat;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.itismob.s01.dumpit.theodore.mco2.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** One look for every MPAndroidChart chart on the attending and admin dashboards. */
public final class ChartStyle {

    private static final int[] SERIES = {R.color.chart_1, R.color.chart_2, R.color.chart_3, R.color.chart_4, R.color.chart_5};

    private ChartStyle() { }

    /** Whole numbers only on axes and above bars. */
    private static class IntFormatter extends ValueFormatter {
        @Override
        public String getFormattedValue(float value) {
            return String.valueOf(Math.round(value));
        }
    }

    /** Vertical bars, one per label; {@code values} are the bar heights. */
    public static void styleBar(BarChart chart, List<String> labels, List<Integer> values, String noDataText) {
        Context ctx = chart.getContext();
        int muted = ContextCompat.getColor(ctx, R.color.mv_text_muted);

        // 1. Chart chrome.
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setScaleEnabled(false);
        chart.setPinchZoom(false);
        chart.setDoubleTapToZoomEnabled(false);
        chart.setNoDataText(noDataText);
        chart.setNoDataTextColor(muted);
        chart.setExtraBottomOffset(6f);
        chart.setFitBars(true);

        // 2. Axes: labels along the bottom, whole-number counts on the left.
        XAxis x = chart.getXAxis();
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setValueFormatter(new IndexAxisValueFormatter(labels));
        x.setGranularity(1f);
        x.setLabelCount(Math.max(1, labels.size()));
        x.setDrawGridLines(false);
        x.setTextColor(muted);
        x.setTextSize(11f);
        x.setLabelRotationAngle(labels.size() > 4 ? -35f : 0f);
        YAxis left = chart.getAxisLeft();
        left.setAxisMinimum(0f);
        left.setGranularity(1f);
        left.setTextColor(muted);
        left.setGridColor(ContextCompat.getColor(ctx, R.color.mv_surface_variant));
        left.setValueFormatter(new IntFormatter());
        chart.getAxisRight().setEnabled(false);

        // 3. Data.
        if (values.isEmpty()) {
            chart.clear();
            chart.invalidate();
            return;
        }
        List<BarEntry> entries = new ArrayList<>();
        for (int i = 0; i < values.size(); i++) entries.add(new BarEntry(i, values.get(i)));
        BarDataSet set = new BarDataSet(entries, "");
        set.setColor(ContextCompat.getColor(ctx, R.color.chart_1));
        set.setValueTextColor(ContextCompat.getColor(ctx, R.color.mv_text));
        set.setValueTextSize(12f);
        set.setValueFormatter(new IntFormatter());
        BarData data = new BarData(set);
        data.setBarWidth(0.6f);
        chart.setData(data);
        chart.animateY(500);
        chart.invalidate();
    }

    /**
     * Donut chart of {@code counts} (label → count, largest first). A slice named
     * {@code otherLabel} gets the grey series colour.
     */
    public static void stylePie(PieChart chart, Map<String, Integer> counts, String centerText,
                                String otherLabel, String noDataText) {
        Context ctx = chart.getContext();
        int muted = ContextCompat.getColor(ctx, R.color.mv_text_muted);

        // 1. Chart chrome.
        chart.getDescription().setEnabled(false);
        chart.setDrawEntryLabels(false);
        chart.setUsePercentValues(false);
        chart.setDrawHoleEnabled(true);
        chart.setHoleRadius(46f);
        chart.setTransparentCircleRadius(50f);
        chart.setHoleColor(ContextCompat.getColor(ctx, R.color.mv_surface));
        chart.setCenterText(centerText);
        chart.setCenterTextSize(14f);
        chart.setCenterTextColor(ContextCompat.getColor(ctx, R.color.mv_text));
        chart.setNoDataText(noDataText);
        chart.setNoDataTextColor(muted);
        chart.setRotationEnabled(false);
        Legend legend = chart.getLegend();
        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
        legend.setOrientation(Legend.LegendOrientation.HORIZONTAL);
        legend.setDrawInside(false);
        legend.setWordWrapEnabled(true);
        legend.setTextSize(11f);
        legend.setTextColor(ContextCompat.getColor(ctx, R.color.mv_text));
        legend.setEnabled(true);

        // 2. Data.
        if (counts.isEmpty()) {
            chart.clear();
            chart.invalidate();
            return;
        }
        List<PieEntry> entries = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        int i = 0;
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            entries.add(new PieEntry(e.getValue(), e.getKey()));
            colors.add(e.getKey().equals(otherLabel)
                    ? ContextCompat.getColor(ctx, R.color.chart_6)
                    : ContextCompat.getColor(ctx, SERIES[i % SERIES.length]));
            i++;
        }
        PieDataSet set = new PieDataSet(entries, "");
        set.setColors(colors);
        set.setSliceSpace(2f);
        set.setValueTextSize(12f);
        set.setValueTextColor(Color.WHITE);
        set.setValueFormatter(new IntFormatter());
        chart.setData(new PieData(set));
        chart.animateY(500);
        chart.invalidate();
    }
}
