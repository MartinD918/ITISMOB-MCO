package com.itismob.s01.dumpit.theodore.mco2.util;

import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Export Case Summary (owner: Sanson) — the numbers behind the preview, PDF and CSV:
 * case counts by procedure, role per procedure, and complexity per procedure.
 * Contains counts only; patient names never pass through here.
 */
public class CaseSummary {

    /** Standard roles, in the order columns are shown. Unknown roles are appended after these. */
    public static final List<String> STANDARD_ROLES =
            Arrays.asList("Primary Surgeon", "First Assist", "Second Assist", "Observer");

    private final List<ProcedureRow> procedures = new ArrayList<>();
    private final List<String> roles = new ArrayList<>(STANDARD_ROLES);
    private int total;

    private CaseSummary() { }

    /** Cases whose procedure date is in [fromIso, toIso] (empty = open-ended), optionally approved only. */
    public static List<PatientCase> filter(List<PatientCase> cases, String fromIso, String toIso, boolean approvedOnly) {
        List<PatientCase> out = new ArrayList<>();
        for (PatientCase c : cases) {
            if (approvedOnly && !c.isApproved()) continue;
            if (!DateUtils.inRange(c.getProcedureDate(), fromIso, toIso)) continue;
            out.add(c);
        }
        return out;
    }

    public static CaseSummary of(List<PatientCase> cases) {
        CaseSummary s = new CaseSummary();
        Map<String, ProcedureRow> byProcedure = new HashMap<>();
        for (PatientCase c : cases) {
            // 1. One row per procedure.
            ProcedureRow row = byProcedure.get(c.getProcedure());
            if (row == null) {
                row = new ProcedureRow(c.getProcedure());
                byProcedure.put(c.getProcedure(), row);
                s.procedures.add(row);
            }
            // 2. Count role and complexity inside that row.
            String role = c.getResidentRole() == null || c.getResidentRole().isEmpty() ? "—" : c.getResidentRole();
            if (!s.roles.contains(role)) s.roles.add(role);
            row.add(role, c.getComplexity());
            s.total++;
        }
        // 3. Most-logged procedure first, ties alphabetical.
        s.procedures.sort((a, b) -> a.total != b.total ? b.total - a.total
                : a.procedure.compareToIgnoreCase(b.procedure));
        return s;
    }

    public int getTotal() { return total; }
    public List<ProcedureRow> getProcedures() { return procedures; }
    public List<String> getRoles() { return roles; }

    public int getRoleTotal(String role) {
        int n = 0;
        for (ProcedureRow r : procedures) n += r.getRoleCount(role);
        return n;
    }

    public int getRoutineTotal() {
        int n = 0;
        for (ProcedureRow r : procedures) n += r.routine;
        return n;
    }

    public int getComplexTotal() {
        int n = 0;
        for (ProcedureRow r : procedures) n += r.complex;
        return n;
    }

    public int getUntaggedTotal() {
        int n = 0;
        for (ProcedureRow r : procedures) n += r.untagged;
        return n;
    }

    /** Counts for one procedure. */
    public static class ProcedureRow {
        private final String procedure;
        private final Map<String, Integer> roleCounts = new LinkedHashMap<>();
        private int total, routine, complex, untagged;

        ProcedureRow(String procedure) { this.procedure = procedure; }

        void add(String role, String complexity) {
            total++;
            roleCounts.put(role, getRoleCount(role) + 1);
            if (PatientCase.COMPLEXITY_ROUTINE.equals(complexity)) routine++;
            else if (PatientCase.COMPLEXITY_COMPLEX.equals(complexity)) complex++;
            else untagged++;
        }

        public String getProcedure() { return procedure; }
        public int getTotal() { return total; }
        public int getRoleCount(String role) { return roleCounts.getOrDefault(role, 0); }
        public int getRoutine() { return routine; }
        public int getComplex() { return complex; }
        public int getUntagged() { return untagged; }
    }
}
