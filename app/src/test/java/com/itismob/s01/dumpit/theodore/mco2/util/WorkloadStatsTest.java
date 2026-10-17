package com.itismob.s01.dumpit.theodore.mco2.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class WorkloadStatsTest {

    private static WorkloadStats.Row rowOf(List<WorkloadStats.Row> rows, long id) {
        for (WorkloadStats.Row r : rows) if (r.getResidentId() == id) return r;
        throw new AssertionError("no row for " + id);
    }

    @Test
    public void averageIsPerYearLevel() {
        List<WorkloadStats.Row> rows = WorkloadStats.compute(Arrays.asList(
                new WorkloadStats.Resident(1, 1, 10),
                new WorkloadStats.Resident(2, 1, 20),
                new WorkloadStats.Resident(3, 2, 50)), 0.25);
        assertEquals(15.0, rowOf(rows, 1).getYearAverage(), 0.001);
        assertEquals(15.0, rowOf(rows, 2).getYearAverage(), 0.001);
        assertEquals(50.0, rowOf(rows, 3).getYearAverage(), 0.001);
    }

    @Test
    public void flagsOverAndUnderBeyondTolerance() {
        List<WorkloadStats.Row> rows = WorkloadStats.compute(Arrays.asList(
                new WorkloadStats.Resident(1, 1, 5),     // avg is 20 -> well under
                new WorkloadStats.Resident(2, 1, 20),    // on average
                new WorkloadStats.Resident(3, 1, 35)), 0.25);   // well over
        assertEquals(WorkloadStats.Level.UNDER, rowOf(rows, 1).getLevel());
        assertEquals(WorkloadStats.Level.NORMAL, rowOf(rows, 2).getLevel());
        assertEquals(WorkloadStats.Level.OVER, rowOf(rows, 3).getLevel());
    }

    @Test
    public void exactlyOnTheToleranceEdgeIsNormal() {
        // avg 20, +25% = 25 exactly
        List<WorkloadStats.Row> rows = WorkloadStats.compute(Arrays.asList(
                new WorkloadStats.Resident(1, 2, 15),
                new WorkloadStats.Resident(2, 2, 25),
                new WorkloadStats.Resident(3, 2, 20)), 0.25);
        assertEquals(WorkloadStats.Level.NORMAL, rowOf(rows, 1).getLevel());
        assertEquals(WorkloadStats.Level.NORMAL, rowOf(rows, 2).getLevel());
    }

    @Test
    public void aloneInYearLevelIsNormalAndHasNoPeers() {
        List<WorkloadStats.Row> rows = WorkloadStats.compute(Arrays.asList(
                new WorkloadStats.Resident(1, 4, 99)), 0.25);
        assertEquals(WorkloadStats.Level.NORMAL, rows.get(0).getLevel());
        assertEquals(1, rows.get(0).getPeerCount());
    }

    @Test
    public void everyoneAtZeroIsNormal() {
        List<WorkloadStats.Row> rows = WorkloadStats.compute(Arrays.asList(
                new WorkloadStats.Resident(1, 3, 0),
                new WorkloadStats.Resident(2, 3, 0)), 0.25);
        for (WorkloadStats.Row r : rows) assertEquals(WorkloadStats.Level.NORMAL, r.getLevel());
    }

    @Test
    public void rowsKeepInputOrderAndCarryCounts() {
        List<WorkloadStats.Row> rows = WorkloadStats.compute(Arrays.asList(
                new WorkloadStats.Resident(9, 2, 7),
                new WorkloadStats.Resident(4, 1, 3)), 0.25);
        assertEquals(9, rows.get(0).getResidentId());
        assertEquals(7, rows.get(0).getCases());
        assertEquals(2, rows.get(0).getYearLevel());
        assertEquals(4, rows.get(1).getResidentId());
        assertTrue(rows.get(1).getYearAverage() > 0);
    }

    @Test
    public void emptyInputGivesEmptyOutput() {
        assertTrue(WorkloadStats.compute(Arrays.<WorkloadStats.Resident>asList(), 0.25).isEmpty());
    }
}
