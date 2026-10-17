package com.itismob.s01.dumpit.theodore.mco2.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class ProgressSummaryTest {

    private static List<CaseStats.Progress> progress(int... doneMin) {
        java.util.ArrayList<CaseStats.Progress> out = new java.util.ArrayList<>();
        for (int i = 0; i < doneMin.length; i += 2) out.add(new CaseStats.Progress("P" + i, doneMin[i], doneMin[i + 1]));
        return out;
    }

    @Test
    public void allMetWhenEveryRequirementIsReached() {
        assertTrue(ProgressSummary.allMet(progress(10, 10, 12, 5)));
    }

    @Test
    public void notMetWhenOneIsShort() {
        assertFalse(ProgressSummary.allMet(progress(10, 10, 4, 5)));
    }

    @Test
    public void noRequirementsIsNotAccomplished() {
        assertFalse(ProgressSummary.allMet(Collections.<CaseStats.Progress>emptyList()));
    }

    @Test
    public void countsMetRequirements() {
        assertEquals(2, ProgressSummary.metCount(progress(10, 10, 4, 5, 9, 3)));
    }

    @Test
    public void overallPercentIsCappedPerRequirement() {
        // 20/10 counts as 10/10, 0/10 counts as 0 -> 50%
        assertEquals(50, ProgressSummary.overallPercent(progress(20, 10, 0, 10)));
        assertEquals(0, ProgressSummary.overallPercent(Arrays.<CaseStats.Progress>asList()));
    }
}
