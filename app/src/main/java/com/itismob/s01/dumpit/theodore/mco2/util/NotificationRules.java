package com.itismob.s01.dumpit.theodore.mco2.util;

import com.itismob.s01.dumpit.theodore.mco2.model.AppNotification;
import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Notifications & Reminders (owner: Sanson) — which reminders a resident should get.
 * Plain Java (unit-tested); {@code ui/notifications/ReminderGenerator} saves the results.
 *
 * <ul>
 *   <li>Incomplete log: a case the resident can still edit (pending / for revision) with no
 *       discharge date or no histopathology / outcome. Once per case.</li>
 *   <li>Evaluation: the next evaluation date is within {@link #EVALUATION_WINDOW_DAYS} days.
 *       Once per evaluation date.</li>
 * </ul>
 * Approved / flagged notices are created when the attending reviews (CaseRepository.reviewCase).
 */
public final class NotificationRules {

    public static final int EVALUATION_WINDOW_DAYS = 30;

    private NotificationRules() { }

    /** Human-readable names of the empty fields that make a log incomplete. */
    public static List<String> missingFields(PatientCase c) {
        List<String> missing = new ArrayList<>();
        if (isBlank(c.getDateDischarged())) missing.add("discharge date");
        if (isBlank(c.getOutcome())) missing.add("histopathology / outcome");
        return missing;
    }

    public static boolean isIncomplete(PatientCase c) {
        return c.isEditable() && !missingFields(c).isEmpty();
    }

    /**
     * New reminders for one resident, skipping any whose dedup key is already in
     * {@code existingKeys}.
     */
    public static List<AppNotification> reminders(long residentId, List<PatientCase> cases, Set<String> existingKeys,
                                                  List<String> evaluationDates, String todayIso, long now) {
        List<AppNotification> out = new ArrayList<>();

        // 1. Incomplete logs.
        int incomplete = 0, pending = 0;
        for (PatientCase c : cases) {
            if (c.isPending()) pending++;
            if (!isIncomplete(c)) continue;
            incomplete++;
            String key = AppNotification.TYPE_INCOMPLETE + ":" + c.getCaseNumber();
            if (existingKeys.contains(key)) continue;
            out.add(new AppNotification(residentId, AppNotification.TYPE_INCOMPLETE,
                    "Incomplete case log",
                    "Case " + c.getCaseNumber() + " (" + c.getProcedure() + ") is missing the "
                            + String.join(" and ", missingFields(c)) + ". Complete it before your evaluation.",
                    c.getCaseNumber(), key, now));
        }

        // 2. Upcoming evaluation.
        String next = CaseStats.nextEvaluation(evaluationDates, todayIso);
        if (!next.isEmpty()) {
            long days = DateUtils.daysBetween(todayIso, next);
            String key = AppNotification.TYPE_EVALUATION + ":" + next;
            if (days <= EVALUATION_WINDOW_DAYS && !existingKeys.contains(key)) {
                String when = days == 0 ? "today" : "in " + days + (days == 1 ? " day" : " days");
                out.add(new AppNotification(residentId, AppNotification.TYPE_EVALUATION,
                        "Evaluation period coming up",
                        "Your evaluation is " + when + " (" + DateUtils.display(next) + "). You have "
                                + incomplete + " incomplete and " + pending + " pending case logs.",
                        "", key, now));
            }
        }
        return out;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
