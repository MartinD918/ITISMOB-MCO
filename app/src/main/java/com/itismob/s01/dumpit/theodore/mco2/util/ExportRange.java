package com.itismob.s01.dumpit.theodore.mco2.util;

import java.time.LocalDate;

/**
 * Export Case Summary (owner: Sanson) — date range presets, their labels, and export file names.
 * Ranges are [from, to] as ISO dates; "" means open-ended.
 */
public final class ExportRange {

    public static final String THIS_MONTH = "this_month";
    public static final String LAST_3_MONTHS = "last_3";
    public static final String LAST_6_MONTHS = "last_6";
    public static final String THIS_YEAR = "this_year";
    public static final String ALL_TIME = "all";

    private ExportRange() { }

    /** {from, to} for a preset. "Last 3 months" = this month and the two before it. */
    public static String[] preset(String key, String todayIso) {
        LocalDate today = LocalDate.parse(todayIso);
        LocalDate firstOfMonth = today.withDayOfMonth(1);
        switch (key) {
            case THIS_MONTH: return new String[]{firstOfMonth.toString(), todayIso};
            case LAST_3_MONTHS: return new String[]{firstOfMonth.minusMonths(2).toString(), todayIso};
            case LAST_6_MONTHS: return new String[]{firstOfMonth.minusMonths(5).toString(), todayIso};
            case THIS_YEAR: return new String[]{today.withDayOfYear(1).toString(), todayIso};
            default: return new String[]{"", ""};
        }
    }

    /** "Oct 1, 2026 – Oct 17, 2026", "All dates", "Since …", "Until …". */
    public static String label(String fromIso, String toIso) {
        boolean hasFrom = fromIso != null && !fromIso.isEmpty();
        boolean hasTo = toIso != null && !toIso.isEmpty();
        if (hasFrom && hasTo) return DateUtils.display(fromIso) + " – " + DateUtils.display(toIso);
        if (hasFrom) return "Since " + DateUtils.display(fromIso);
        if (hasTo) return "Until " + DateUtils.display(toIso);
        return "All dates";
    }

    /** "MedVault_Summary_Dr_Elara_De_Guzman_2026-10-01_to_2026-10-17.pdf" — letters, digits, _ and - only. */
    public static String fileName(String subject, String fromIso, String toIso, String extension) {
        String who = subject.replaceAll("[^A-Za-z0-9]+", "_").replaceAll("^_+|_+$", "");
        boolean hasRange = fromIso != null && !fromIso.isEmpty() && toIso != null && !toIso.isEmpty();
        String range = hasRange ? fromIso + "_to_" + toIso : "all_dates";
        return "MedVault_Summary_" + who + "_" + range + "." + extension;
    }
}
