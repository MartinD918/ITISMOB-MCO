package com.itismob.s01.dumpit.theodore.mco2.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.itismob.s01.dumpit.theodore.mco2.model.AppNotification;
import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class NotificationRulesTest {

    private static final long RESIDENT = 7L;
    private static final long NOW = 1_000_000L;

    private static PatientCase c(String number, String status, String discharged, String outcome) {
        PatientCase p = new PatientCase();
        p.setCaseNumber(number);
        p.setResidentId(RESIDENT);
        p.setProcedure("Myomectomy");
        p.setStatus(status);
        p.setDateDischarged(discharged);
        p.setOutcome(outcome);
        return p;
    }

    @Test
    public void missingFieldsNamesWhatIsEmpty() {
        assertEquals(Arrays.asList("discharge date", "histopathology / outcome"),
                NotificationRules.missingFields(c("A", PatientCase.STATUS_PENDING, "", "")));
        assertTrue(NotificationRules.missingFields(c("A", PatientCase.STATUS_PENDING, "2026-10-01", "Benign")).isEmpty());
    }

    @Test
    public void remindsAboutIncompleteEditableCasesOnce() {
        List<PatientCase> cases = Arrays.asList(
                c("A", PatientCase.STATUS_PENDING, "", "Benign"),          // incomplete → remind
                c("B", PatientCase.STATUS_APPROVED, "", ""),               // approved: no longer editable
                c("C", PatientCase.STATUS_FLAGGED, "2026-10-01", ""),      // incomplete → remind
                c("D", PatientCase.STATUS_PENDING, "2026-10-01", "Benign"));
        Set<String> existing = new HashSet<>(Collections.singletonList("INCOMPLETE:C"));

        List<AppNotification> out = NotificationRules.reminders(RESIDENT, cases, existing,
                Collections.emptyList(), "2026-10-17", NOW);

        assertEquals(1, out.size());
        AppNotification n = out.get(0);
        assertEquals(AppNotification.TYPE_INCOMPLETE, n.getType());
        assertEquals("A", n.getCaseNumber());
        assertEquals("INCOMPLETE:A", n.getDedupKey());
        assertEquals(RESIDENT, n.getUserId());
        assertEquals(NOW, n.getCreatedAt());
        assertTrue(n.getMessage().contains("discharge date"));
    }

    @Test
    public void remindsAboutEvaluationWithinThirtyDaysOnlyOncePerDate() {
        List<String> dates = Arrays.asList("2026-09-14", "2026-10-30", "2027-01-18");
        List<PatientCase> cases = Collections.singletonList(c("A", PatientCase.STATUS_PENDING, "", ""));

        List<AppNotification> out = NotificationRules.reminders(RESIDENT, cases, new HashSet<>(), dates,
                "2026-10-17", NOW);
        AppNotification eval = null;
        for (AppNotification n : out) if (AppNotification.TYPE_EVALUATION.equals(n.getType())) eval = n;
        assertEquals("EVALUATION:2026-10-30", eval.getDedupKey());
        assertTrue(eval.getMessage().contains("13 days"));
        assertTrue(eval.getMessage().contains("1 incomplete"));

        Set<String> existing = new HashSet<>(Arrays.asList("EVALUATION:2026-10-30", "INCOMPLETE:A"));
        assertTrue(NotificationRules.reminders(RESIDENT, cases, existing, dates, "2026-10-17", NOW).isEmpty());
    }

    @Test
    public void noEvaluationReminderWhenNextIsFarAway() {
        List<AppNotification> out = NotificationRules.reminders(RESIDENT, Collections.emptyList(), new HashSet<>(),
                Collections.singletonList("2026-12-31"), "2026-10-17", NOW);
        assertTrue(out.isEmpty());
    }
}
