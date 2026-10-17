package com.itismob.s01.dumpit.theodore.mco2.util;

import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The search criteria of Case Search &amp; Filter (owners: Dumpit, Estrella, Navato) and the
 * logic that applies them. Every criterion that is set must match (AND); an empty or
 * "any" criterion is ignored. Plain Java so it is unit-tested; the patient name is never
 * searched, so attending views cannot find a case by it.
 */
public class CaseFilter {

    /** Patient age groups offered to attendings. */
    public enum AgeBracket {
        ANY(0, Integer.MAX_VALUE),
        UNDER_20(0, 19),
        AGE_20_34(20, 34),
        AGE_35_49(35, 49),
        AGE_50_PLUS(50, Integer.MAX_VALUE);

        private final int min;
        private final int max;

        AgeBracket(int min, int max) {
            this.min = min;
            this.max = max;
        }

        public boolean contains(int age) { return age >= min && age <= max; }
    }

    private String query = "";
    private String dateFrom = "";
    private String dateTo = "";
    private String rotation = "";
    private String role = "";
    private String complexity = "";
    private String category = "";
    private String status = "";
    private long residentId;                 // 0 = any resident
    private AgeBracket ageBracket = AgeBracket.ANY;

    // ---- criteria ------------------------------------------------------------------------

    public String getQuery() { return query; }
    public void setQuery(String query) { this.query = clean(query); }
    public String getDateFrom() { return dateFrom; }
    public void setDateFrom(String dateFrom) { this.dateFrom = clean(dateFrom); }
    public String getDateTo() { return dateTo; }
    public void setDateTo(String dateTo) { this.dateTo = clean(dateTo); }
    public String getRotation() { return rotation; }
    public void setRotation(String rotation) { this.rotation = clean(rotation); }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = clean(role); }
    public String getComplexity() { return complexity; }
    public void setComplexity(String complexity) { this.complexity = clean(complexity); }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = clean(category); }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = clean(status); }
    public long getResidentId() { return residentId; }
    public void setResidentId(long residentId) { this.residentId = residentId; }
    public AgeBracket getAgeBracket() { return ageBracket; }
    public void setAgeBracket(AgeBracket ageBracket) {
        this.ageBracket = ageBracket == null ? AgeBracket.ANY : ageBracket;
    }

    public boolean hasDateRange() { return !dateFrom.isEmpty() || !dateTo.isEmpty(); }

    /** True if anything at all (including the search text) narrows the results. */
    public boolean isActive() { return !query.isEmpty() || activeCount() > 0; }

    /** Number of filters set, not counting the search text; a date range counts once. */
    public int activeCount() {
        int n = 0;
        if (hasDateRange()) n++;
        if (!rotation.isEmpty()) n++;
        if (!role.isEmpty()) n++;
        if (!complexity.isEmpty()) n++;
        if (!category.isEmpty()) n++;
        if (!status.isEmpty()) n++;
        if (residentId != 0) n++;
        if (ageBracket != AgeBracket.ANY) n++;
        return n;
    }

    /** Resets every criterion. */
    public void clear() {
        query = "";
        dateFrom = "";
        dateTo = "";
        rotation = "";
        role = "";
        complexity = "";
        category = "";
        status = "";
        residentId = 0;
        ageBracket = AgeBracket.ANY;
    }

    // ---- matching ------------------------------------------------------------------------

    /** The cases that match every criterion, in the same order. The input list is not changed. */
    public List<PatientCase> apply(List<PatientCase> cases) {
        List<PatientCase> out = new ArrayList<>();
        for (PatientCase c : cases) if (matches(c)) out.add(c);
        return out;
    }

    public boolean matches(PatientCase c) {
        // 1. Free text: case number, diagnosis or procedure (never the patient name).
        if (!query.isEmpty()) {
            String q = query.toLowerCase(Locale.ROOT);
            if (!contains(c.getCaseNumber(), q) && !contains(c.getDiagnosis(), q)
                    && !contains(c.getProcedure(), q)) return false;
        }
        // 2. Date of procedure.
        if (hasDateRange() && !DateUtils.inRange(c.getProcedureDate(), dateFrom, dateTo)) return false;
        // 3. Exact-match dropdowns and chips.
        if (!rotation.isEmpty() && !rotation.equals(c.getRotation())) return false;
        if (!role.isEmpty() && !role.equals(c.getResidentRole())) return false;
        if (!complexity.isEmpty() && !complexity.equals(c.getComplexity())) return false;
        if (!category.isEmpty() && !category.equals(c.getCategory())) return false;
        if (!status.isEmpty() && !status.equals(c.getStatus())) return false;
        // 4. Attending / admin filters.
        if (residentId != 0 && residentId != c.getResidentId()) return false;
        return ageBracket.contains(c.getPatientAge());
    }

    private static boolean contains(String text, String lowerQuery) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(lowerQuery);
    }

    private static String clean(String s) { return s == null ? "" : s.trim(); }
}
