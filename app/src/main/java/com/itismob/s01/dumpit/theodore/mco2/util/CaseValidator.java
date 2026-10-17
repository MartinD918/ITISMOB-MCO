package com.itismob.s01.dumpit.theodore.mco2.util;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Rules for the Patient Case Log form (owner: Estrella), kept out of the Activity so they
 * can be unit-tested. The form passes what the user typed as an {@link Input}; the result
 * lists one {@link Error} per bad field (keys are the field constants below, in form
 * order) plus soft {@link Warning}s that do not block saving.
 */
public final class CaseValidator {

    // Field keys, in the order they appear on the form.
    public static final String CASE_NUMBER = "caseNumber";
    public static final String CATEGORY = "category";
    public static final String ROTATION = "rotation";
    public static final String PATIENT_NAME = "patientName";
    public static final String AGE = "age";
    public static final String GRAVIDITY = "gravidity";
    public static final String PARITY = "parity";
    public static final String TPAL = "tpal";
    public static final String DATE_ADMITTED = "dateAdmitted";
    public static final String DATE_DISCHARGED = "dateDischarged";
    public static final String DIAGNOSIS = "diagnosis";
    public static final String INDICATION = "indication";
    public static final String PROCEDURE = "procedure";
    public static final String PROCEDURE_DATE = "procedureDate";
    public static final String ANESTHESIA = "anesthesia";
    public static final String ROLE = "role";

    public static final int MIN_AGE = 10;
    public static final int MAX_AGE = 70;
    public static final int MAX_COUNT = 20;      // gravidity, parity and each TPAL number

    /** Why a field was rejected. The form turns these into messages. */
    public enum Error {
        REQUIRED, NOT_A_NUMBER, OUT_OF_RANGE, PARITY_ABOVE_GRAVIDITY, BAD_FORMAT, FUTURE_DATE,
        DISCHARGE_BEFORE_ADMISSION, PROCEDURE_BEFORE_ADMISSION, PROCEDURE_AFTER_DISCHARGE
    }

    /** Something worth a second look that still allows saving. */
    public enum Warning { TPAL_MISMATCH }

    /** Everything typed on the form, as text. Dropdown fields already hold the final value ("Others" resolved). */
    public static class Input {
        public String caseNumber = "", patientName = "", age = "", gravidity = "", parity = "";
        public String t = "", p = "", a = "", l = "";
        public String dateAdmitted = "", dateDischarged = "", category = "";
        public String diagnosis = "", indication = "", procedure = "", procedureDate = "";
        public String anesthesia = "", outcome = "", role = "", rotation = "";
    }

    /** Errors keyed by field, plus warnings. */
    public static class Result {
        private final Map<String, Error> errors = new LinkedHashMap<>();
        private final List<Warning> warnings = new ArrayList<>();

        public boolean isValid() { return errors.isEmpty(); }
        public Error getError(String field) { return errors.get(field); }
        public Map<String, Error> getErrors() { return errors; }
        public List<Warning> getWarnings() { return warnings; }
        /** The first bad field in form order, or null — the form scrolls to it. */
        public String getFirstErrorField() {
            return errors.isEmpty() ? null : errors.keySet().iterator().next();
        }
    }

    private CaseValidator() { }

    public static Result validate(Input in, String todayIso) {
        Result r = new Result();
        Map<String, Error> e = r.errors;

        // 1. Required text fields (in form order, so the first error is the topmost field).
        if (blank(in.caseNumber)) e.put(CASE_NUMBER, Error.REQUIRED);
        else if (!in.caseNumber.trim().matches("[A-Za-z0-9/-]{1,30}")) e.put(CASE_NUMBER, Error.BAD_FORMAT);
        if (blank(in.category)) e.put(CATEGORY, Error.REQUIRED);
        if (blank(in.rotation)) e.put(ROTATION, Error.REQUIRED);
        if (blank(in.patientName)) e.put(PATIENT_NAME, Error.REQUIRED);

        // 2. Numbers.
        int age = number(in.age);
        if (blank(in.age)) e.put(AGE, Error.REQUIRED);
        else if (age < 0) e.put(AGE, Error.NOT_A_NUMBER);
        else if (age < MIN_AGE || age > MAX_AGE) e.put(AGE, Error.OUT_OF_RANGE);

        int gravidity = checkCount(e, GRAVIDITY, in.gravidity);
        int parity = checkCount(e, PARITY, in.parity);
        if (gravidity >= 0 && parity >= 0 && parity > gravidity) e.put(PARITY, Error.PARITY_ABOVE_GRAVIDITY);

        // 3. TPAL: four numbers; whether they add up is only a warning.
        int t = number(in.t), p = number(in.p), a = number(in.a), l = number(in.l);
        if (blank(in.t) || blank(in.p) || blank(in.a) || blank(in.l)) e.put(TPAL, Error.REQUIRED);
        else if (t < 0 || p < 0 || a < 0 || l < 0) e.put(TPAL, Error.NOT_A_NUMBER);
        else if (t > MAX_COUNT || p > MAX_COUNT || a > MAX_COUNT || l > MAX_COUNT) e.put(TPAL, Error.OUT_OF_RANGE);
        // Gravidity may also count the current pregnancy (patient admitted pregnant), so
        // T + P + A can equal G or G - 1.
        else if (gravidity >= 0 && parity >= 0
                && (t + p != parity || (t + p + a != gravidity && t + p + a != gravidity - 1))) {
            r.warnings.add(Warning.TPAL_MISMATCH);
        }

        // 4. Dates.
        LocalDate admitted = checkDate(e, DATE_ADMITTED, in.dateAdmitted, true, todayIso);
        LocalDate discharged = checkDate(e, DATE_DISCHARGED, in.dateDischarged, false, todayIso);
        if (admitted != null && discharged != null && discharged.isBefore(admitted)) {
            e.put(DATE_DISCHARGED, Error.DISCHARGE_BEFORE_ADMISSION);
            discharged = null;      // do not also blame the procedure date
        }

        // 5. Clinical fields.
        if (blank(in.diagnosis)) e.put(DIAGNOSIS, Error.REQUIRED);
        if (blank(in.indication)) e.put(INDICATION, Error.REQUIRED);
        if (blank(in.procedure)) e.put(PROCEDURE, Error.REQUIRED);
        LocalDate procedureDate = checkDate(e, PROCEDURE_DATE, in.procedureDate, true, todayIso);
        if (procedureDate != null) {
            if (admitted != null && procedureDate.isBefore(admitted)) {
                e.put(PROCEDURE_DATE, Error.PROCEDURE_BEFORE_ADMISSION);
            } else if (discharged != null && procedureDate.isAfter(discharged)) {
                e.put(PROCEDURE_DATE, Error.PROCEDURE_AFTER_DISCHARGE);
            }
        }
        if (blank(in.anesthesia)) e.put(ANESTHESIA, Error.REQUIRED);
        if (blank(in.role)) e.put(ROLE, Error.REQUIRED);

        // The outcome is never an error: an empty one means "histopathology pending".
        return sortByFormOrder(r);
    }

    /** True when the log is missing its histopathology / outcome (empty or "Histopathology Pending"). */
    public static boolean isIncomplete(String outcome) {
        return blank(outcome) || "Histopathology Pending".equalsIgnoreCase(outcome.trim());
    }

    /** "1", "0", "2", "1" → "1-0-2-1". */
    public static String joinTpal(String t, String p, String a, String l) {
        return t.trim() + "-" + p.trim() + "-" + a.trim() + "-" + l.trim();
    }

    /** "1-0-2-1" → {"1","0","2","1"}; anything that is not four numbers gives four empty strings. */
    public static String[] splitTpal(String tpal) {
        String[] empty = {"", "", "", ""};
        if (tpal == null) return empty;
        String[] parts = tpal.trim().split("-");
        if (parts.length != 4) return empty;
        for (String part : parts) if (number(part) < 0) return empty;
        return parts;
    }

    // ---- helpers -------------------------------------------------------------------------

    private static boolean blank(String s) { return s == null || s.trim().isEmpty(); }

    /** The whole number in {@code s}, or -1 if it is not made of digits only. */
    private static int number(String s) {
        if (s == null) return -1;
        String t = s.trim();
        if (!t.matches("\\d{1,4}")) return -1;
        return Integer.parseInt(t);
    }

    /** Checks a gravidity / parity style count; returns its value, or -1 if invalid. */
    private static int checkCount(Map<String, Error> errors, String field, String text) {
        if (blank(text)) {
            errors.put(field, Error.REQUIRED);
            return -1;
        }
        int n = number(text);
        if (n < 0) {
            errors.put(field, Error.NOT_A_NUMBER);
            return -1;
        }
        if (n > MAX_COUNT) {
            errors.put(field, Error.OUT_OF_RANGE);
            return -1;
        }
        return n;
    }

    /** Parses a date field; records an error and returns null if it is missing (when required), malformed or in the future. */
    private static LocalDate checkDate(Map<String, Error> errors, String field, String iso,
                                       boolean required, String todayIso) {
        if (blank(iso)) {
            if (required) errors.put(field, Error.REQUIRED);
            return null;
        }
        LocalDate d = DateUtils.parse(iso.trim());
        if (d == null) {
            errors.put(field, Error.BAD_FORMAT);
            return null;
        }
        if (d.isAfter(LocalDate.parse(todayIso))) {
            errors.put(field, Error.FUTURE_DATE);
            return null;
        }
        return d;
    }

    /** Errors were added in check order, which is not exactly form order; rebuild the map in form order. */
    private static Result sortByFormOrder(Result r) {
        String[] order = {CASE_NUMBER, CATEGORY, ROTATION, PATIENT_NAME, AGE, GRAVIDITY, PARITY, TPAL,
                DATE_ADMITTED, DATE_DISCHARGED, DIAGNOSIS, INDICATION, PROCEDURE, PROCEDURE_DATE,
                ANESTHESIA, ROLE};
        Map<String, Error> sorted = new LinkedHashMap<>();
        for (String field : order) if (r.errors.containsKey(field)) sorted.put(field, r.errors.get(field));
        r.errors.clear();
        r.errors.putAll(sorted);
        return r;
    }
}
