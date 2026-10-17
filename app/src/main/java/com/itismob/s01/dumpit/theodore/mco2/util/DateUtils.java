package com.itismob.s01.dumpit.theodore.mco2.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/** Dates are stored as ISO text ("2026-10-17"); these helpers convert them for display. */
public final class DateUtils {

    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US);
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMM yyyy", Locale.US);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a", Locale.US);

    private DateUtils() { }

    public static String today() { return LocalDate.now().toString(); }

    /** "2026-10-17" → "Oct 17, 2026". Empty or bad input → "—". */
    public static String display(String iso) {
        LocalDate d = parse(iso);
        return d == null ? "—" : d.format(DISPLAY);
    }

    /** "2026-10-17" → "Oct 2026". */
    public static String monthLabel(String iso) {
        LocalDate d = parse(iso);
        return d == null ? "—" : d.format(MONTH);
    }

    /** "2026-10-17" → "2026-10" (sortable month key). */
    public static String monthKey(String iso) {
        return iso != null && iso.length() >= 7 ? iso.substring(0, 7) : "";
    }

    /** Epoch millis → "Oct 17, 2026 3:05 PM". */
    public static String displayDateTime(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(DATE_TIME);
    }

    /** Whole days from {@code fromIso} to {@code toIso} (negative if {@code toIso} is earlier). */
    public static long daysBetween(String fromIso, String toIso) {
        LocalDate a = parse(fromIso), b = parse(toIso);
        if (a == null || b == null) return 0;
        return ChronoUnit.DAYS.between(a, b);
    }

    /** True if {@code iso} lies within [fromIso, toIso]; an empty bound means "no limit". */
    public static boolean inRange(String iso, String fromIso, String toIso) {
        if (iso == null || iso.isEmpty()) return false;
        if (fromIso != null && !fromIso.isEmpty() && iso.compareTo(fromIso) < 0) return false;
        return toIso == null || toIso.isEmpty() || iso.compareTo(toIso) <= 0;
    }

    public static LocalDate parse(String iso) {
        if (iso == null || iso.isEmpty()) return null;
        try {
            return LocalDate.parse(iso);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
