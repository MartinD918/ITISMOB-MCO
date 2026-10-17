package com.itismob.s01.dumpit.theodore.mco2.util;

import java.util.List;

/** Roll-ups of {@link CaseStats.Progress} lists: "has this resident met every board minimum?" */
public final class ProgressSummary {

    private ProgressSummary() { }

    /** True when there is at least one requirement and all are met. */
    public static boolean allMet(List<CaseStats.Progress> progress) {
        if (progress.isEmpty()) return false;
        for (CaseStats.Progress p : progress) if (!p.isMet()) return false;
        return true;
    }

    public static int metCount(List<CaseStats.Progress> progress) {
        int n = 0;
        for (CaseStats.Progress p : progress) if (p.isMet()) n++;
        return n;
    }

    /** Average of each requirement's percent (each capped at 100), 0 when there are none. */
    public static int overallPercent(List<CaseStats.Progress> progress) {
        if (progress.isEmpty()) return 0;
        int sum = 0;
        for (CaseStats.Progress p : progress) sum += p.getPercent();
        return sum / progress.size();
    }
}
