package com.itismob.s01.dumpit.theodore.mco2.util;

import static org.junit.Assert.assertEquals;

import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;
import com.itismob.s01.dumpit.theodore.mco2.model.Requirement;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class CaseStatsTest {

    private static PatientCase c(String procedure, String role, String status, String date) {
        PatientCase p = new PatientCase();
        p.setProcedure(procedure);
        p.setResidentRole(role);
        p.setStatus(status);
        p.setProcedureDate(date);
        return p;
    }

    private static List<PatientCase> sample() {
        return new ArrayList<>(Arrays.asList(
                c("CS", "Primary Surgeon", PatientCase.STATUS_APPROVED, "2026-10-02"),
                c("CS", "First Assist", PatientCase.STATUS_APPROVED, "2026-09-15"),
                c("NSD", "Primary Surgeon", PatientCase.STATUS_PENDING, "2026-10-10"),
                c("CS", "Primary Surgeon", PatientCase.STATUS_FLAGGED, "2026-08-01"),
                c("D&C", "Observer", PatientCase.STATUS_APPROVED, "2026-05-20")));
    }

    @Test
    public void countByProcedureIsSortedMostFirstThenByName() {
        Map<String, Integer> counts = CaseStats.countBy(sample(), PatientCase::getProcedure);
        assertEquals(Arrays.asList("CS", "D&C", "NSD"), new ArrayList<>(counts.keySet()));
        assertEquals(Integer.valueOf(3), counts.get("CS"));
    }

    @Test
    public void approvedOnlyKeepsAccomplishedCases() {
        assertEquals(3, CaseStats.approvedOnly(sample()).size());
    }

    @Test
    public void monthlyTrendCoversEveryMonthIncludingEmptyOnes() {
        Map<String, Integer> trend = CaseStats.monthlyTrend(sample(), "2026-10-17", 4);
        assertEquals(Arrays.asList("2026-07", "2026-08", "2026-09", "2026-10"), new ArrayList<>(trend.keySet()));
        assertEquals(Integer.valueOf(0), trend.get("2026-07"));
        assertEquals(Integer.valueOf(2), trend.get("2026-10"));
    }

    @Test
    public void requirementProgressCountsMatchingProceduresAgainstMinimum() {
        List<Requirement> reqs = Arrays.asList(new Requirement(2, "CS", 4), new Requirement(2, "Myomectomy", 2));
        List<CaseStats.Progress> progress = CaseStats.requirementProgress(sample(), reqs);
        assertEquals("CS", progress.get(0).getProcedure());
        assertEquals(3, progress.get(0).getDone());
        assertEquals(4, progress.get(0).getMinimum());
        assertEquals(75, progress.get(0).getPercent());
        assertEquals(0, progress.get(1).getDone());
    }

    @Test
    public void progressPercentIsCappedAt100() {
        assertEquals(100, new CaseStats.Progress("CS", 9, 4).getPercent());
        assertEquals(100, new CaseStats.Progress("CS", 0, 0).getPercent());
    }

    @Test
    public void nextEvaluationIsFirstDateOnOrAfterToday() {
        List<String> dates = Arrays.asList("2026-09-14", "2026-11-16", "2027-01-18");
        assertEquals("2026-11-16", CaseStats.nextEvaluation(dates, "2026-10-17"));
        assertEquals("2026-11-16", CaseStats.nextEvaluation(dates, "2026-11-16"));
        assertEquals("", CaseStats.nextEvaluation(dates, "2027-02-01"));
    }
}
