package com.itismob.s01.dumpit.theodore.mco2.util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Workload Distribution Monitoring: compares each resident's case volume with the average of
 * the residents in the same year level and flags who is over- or under-exposed.
 */
public final class WorkloadStats {

    /** Default band around the year-level average (+/- 25%). */
    public static final double DEFAULT_TOLERANCE = 0.25;

    public enum Level { UNDER, NORMAL, OVER }

    private WorkloadStats() { }

    /** Input: one resident and how many cases they have logged. */
    public static class Resident {
        private final long id;
        private final int yearLevel;
        private final int cases;

        public Resident(long id, int yearLevel, int cases) {
            this.id = id;
            this.yearLevel = yearLevel;
            this.cases = cases;
        }
    }

    /** Output: the resident's count, the average of their year level and the verdict. */
    public static class Row {
        private final long residentId;
        private final int yearLevel;
        private final int cases;
        private final double yearAverage;
        private final int peerCount;
        private final Level level;

        Row(long residentId, int yearLevel, int cases, double yearAverage, int peerCount, Level level) {
            this.residentId = residentId;
            this.yearLevel = yearLevel;
            this.cases = cases;
            this.yearAverage = yearAverage;
            this.peerCount = peerCount;
            this.level = level;
        }

        public long getResidentId() { return residentId; }
        public int getYearLevel() { return yearLevel; }
        public int getCases() { return cases; }
        public double getYearAverage() { return yearAverage; }
        /** Residents in this year level, including this one. A lone resident has nobody to compare with. */
        public int getPeerCount() { return peerCount; }
        public Level getLevel() { return level; }
    }

    /** One row per input resident, in input order. */
    public static List<Row> compute(List<Resident> residents, double tolerance) {
        // 1. Total and head-count per year level.
        Map<Integer, Integer> totals = new HashMap<>();
        Map<Integer, Integer> heads = new HashMap<>();
        for (Resident r : residents) {
            totals.put(r.yearLevel, totals.getOrDefault(r.yearLevel, 0) + r.cases);
            heads.put(r.yearLevel, heads.getOrDefault(r.yearLevel, 0) + 1);
        }
        // 2. Compare each resident with their year-level average.
        List<Row> rows = new ArrayList<>();
        for (Resident r : residents) {
            int peers = heads.get(r.yearLevel);
            double avg = (double) totals.get(r.yearLevel) / peers;
            Level level = Level.NORMAL;
            if (peers > 1 && avg > 0) {
                if (r.cases > avg * (1 + tolerance)) level = Level.OVER;
                else if (r.cases < avg * (1 - tolerance)) level = Level.UNDER;
            }
            rows.add(new Row(r.id, r.yearLevel, r.cases, avg, peers, level));
        }
        return rows;
    }
}
