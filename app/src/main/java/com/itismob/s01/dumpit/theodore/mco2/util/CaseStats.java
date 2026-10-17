package com.itismob.s01.dumpit.theodore.mco2.util;

import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;
import com.itismob.s01.dumpit.theodore.mco2.model.Requirement;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Counting shared by the dashboards and Export Case Summary. Plain Java so it is unit-tested.
 */
public final class CaseStats {

    private CaseStats() { }

    /** Count per key, most first (ties by name). Example: {@code countBy(cases, PatientCase::getProcedure)}. */
    public static Map<String, Integer> countBy(List<PatientCase> cases, Function<PatientCase, String> key) {
        Map<String, Integer> counts = new HashMap<>();
        for (PatientCase c : cases) {
            String k = key.apply(c);
            if (k == null || k.isEmpty()) k = "—";
            counts.put(k, counts.getOrDefault(k, 0) + 1);
        }
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(counts.entrySet());
        entries.sort((a, b) -> !a.getValue().equals(b.getValue())
                ? b.getValue() - a.getValue() : a.getKey().compareToIgnoreCase(b.getKey()));
        Map<String, Integer> sorted = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> e : entries) sorted.put(e.getKey(), e.getValue());
        return sorted;
    }

    /** "Accomplished" cases = approved by an attending. */
    public static List<PatientCase> approvedOnly(List<PatientCase> cases) {
        List<PatientCase> out = new ArrayList<>();
        for (PatientCase c : cases) if (c.isApproved()) out.add(c);
        return out;
    }

    /** Cases per month ("2026-10" → n) for the {@code months} months ending at {@code todayIso}, oldest first. */
    public static Map<String, Integer> monthlyTrend(List<PatientCase> cases, String todayIso, int months) {
        Map<String, Integer> trend = new LinkedHashMap<>();
        YearMonth end = YearMonth.from(LocalDate.parse(todayIso));
        for (int i = months - 1; i >= 0; i--) trend.put(end.minusMonths(i).toString(), 0);
        for (PatientCase c : cases) {
            String key = DateUtils.monthKey(c.getProcedureDate());
            if (trend.containsKey(key)) trend.put(key, trend.get(key) + 1);
        }
        return trend;
    }

    /** One entry per requirement: how many of that procedure are in {@code cases} vs the minimum. */
    public static List<Progress> requirementProgress(List<PatientCase> cases, List<Requirement> requirements) {
        Map<String, Integer> counts = countBy(cases, PatientCase::getProcedure);
        List<Progress> out = new ArrayList<>();
        for (Requirement r : requirements) {
            out.add(new Progress(r.getProcedure(), counts.getOrDefault(r.getProcedure(), 0), r.getMinimum()));
        }
        return out;
    }

    /** First evaluation date on or after today, or "" if none is scheduled. */
    public static String nextEvaluation(List<String> evaluationDates, String todayIso) {
        String next = "";
        for (String d : evaluationDates) {
            if (d.compareTo(todayIso) >= 0 && (next.isEmpty() || d.compareTo(next) < 0)) next = d;
        }
        return next;
    }

    /** Progress toward one board minimum. */
    public static class Progress {
        private final String procedure;
        private final int done;
        private final int minimum;

        public Progress(String procedure, int done, int minimum) {
            this.procedure = procedure;
            this.done = done;
            this.minimum = minimum;
        }

        public String getProcedure() { return procedure; }
        public int getDone() { return done; }
        public int getMinimum() { return minimum; }
        /** 0–100; a requirement with minimum 0 counts as met. */
        public int getPercent() {
            if (minimum <= 0) return 100;
            return Math.min(100, done * 100 / minimum);
        }

        public boolean isMet() { return done >= minimum; }
    }
}
