package com.itismob.s01.dumpit.theodore.mco2.util;

import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Export Case Summary (owner: Sanson) — builds the CSV file (opens in Excel / Google Sheets).
 * Never writes patient names: the optional case list has case number, date, procedure,
 * resident, role, complexity and status only.
 */
public final class CsvExporter {

    private CsvExporter() { }

    /** Quotes a value only if it contains a comma, quote or line break (RFC 4180). */
    public static String escape(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    /**
     * @param subject     who the summary is for, e.g. "Dr. Elara De Guzman" or "All my residents"
     * @param range       date range label
     * @param statusLabel "All statuses" or "Approved only"
     * @param caseList    cases to list under the summary, or null to leave the list out
     * @param names       user id → display name, used for the case list's Resident column
     */
    public static String build(CaseSummary s, String subject, String range, String statusLabel,
                               List<PatientCase> caseList, Map<Long, String> names) {
        StringBuilder sb = new StringBuilder();

        // 1. Header block.
        line(sb, "MedVault Case Summary");
        line(sb, "For", subject);
        line(sb, "Date range", range);
        line(sb, "Cases included", statusLabel);
        line(sb, "Total cases", String.valueOf(s.getTotal()));
        sb.append('\n');

        // 2. Summary table: one row per procedure, role and complexity columns.
        List<String> header = new ArrayList<>();
        header.add("Procedure");
        header.add("Total");
        header.addAll(s.getRoles());
        header.add("Routine");
        header.add("Complex");
        header.add("Not yet tagged");
        line(sb, header.toArray(new String[0]));
        for (CaseSummary.ProcedureRow r : s.getProcedures()) {
            List<String> row = new ArrayList<>();
            row.add(r.getProcedure());
            row.add(String.valueOf(r.getTotal()));
            for (String role : s.getRoles()) row.add(String.valueOf(r.getRoleCount(role)));
            row.add(String.valueOf(r.getRoutine()));
            row.add(String.valueOf(r.getComplex()));
            row.add(String.valueOf(r.getUntagged()));
            line(sb, row.toArray(new String[0]));
        }
        List<String> totals = new ArrayList<>();
        totals.add("All procedures");
        totals.add(String.valueOf(s.getTotal()));
        for (String role : s.getRoles()) totals.add(String.valueOf(s.getRoleTotal(role)));
        totals.add(String.valueOf(s.getRoutineTotal()));
        totals.add(String.valueOf(s.getComplexTotal()));
        totals.add(String.valueOf(s.getUntaggedTotal()));
        line(sb, totals.toArray(new String[0]));

        // 3. Optional case list.
        if (caseList != null) {
            sb.append('\n');
            line(sb, "Case Number", "Procedure Date", "Procedure", "Resident", "Role", "Complexity", "Status");
            for (PatientCase c : caseList) {
                String resident = names == null ? null : names.get(c.getResidentId());
                line(sb, c.getCaseNumber(), c.getProcedureDate(), c.getProcedure(),
                        resident == null ? "" : resident, c.getResidentRole(),
                        complexityLabel(c.getComplexity()), statusLabel(c.getStatus()));
            }
        }
        return sb.toString();
    }

    static String complexityLabel(String complexity) {
        if (PatientCase.COMPLEXITY_ROUTINE.equals(complexity)) return "Routine";
        if (PatientCase.COMPLEXITY_COMPLEX.equals(complexity)) return "Complex";
        return "Not yet tagged";
    }

    static String statusLabel(String status) {
        if (PatientCase.STATUS_APPROVED.equals(status)) return "Approved";
        if (PatientCase.STATUS_FLAGGED.equals(status)) return "For Revision";
        return "Pending";
    }

    private static void line(StringBuilder sb, String... values) {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(escape(values[i]));
        }
        sb.append('\n');
    }
}
