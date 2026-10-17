package com.itismob.s01.dumpit.theodore.mco2.util;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ExportRangeTest {

    private static final String TODAY = "2026-10-17";

    @Test
    public void presetsEndTodayAndStartOnTheFirstOfTheMonth() {
        assertArrayEquals(new String[]{"2026-10-01", TODAY}, ExportRange.preset(ExportRange.THIS_MONTH, TODAY));
        assertArrayEquals(new String[]{"2026-08-01", TODAY}, ExportRange.preset(ExportRange.LAST_3_MONTHS, TODAY));
        assertArrayEquals(new String[]{"2026-05-01", TODAY}, ExportRange.preset(ExportRange.LAST_6_MONTHS, TODAY));
        assertArrayEquals(new String[]{"2026-01-01", TODAY}, ExportRange.preset(ExportRange.THIS_YEAR, TODAY));
        assertArrayEquals(new String[]{"", ""}, ExportRange.preset(ExportRange.ALL_TIME, TODAY));
    }

    @Test
    public void labelReadsLikeASentence() {
        assertEquals("Oct 1, 2026 – Oct 17, 2026", ExportRange.label("2026-10-01", "2026-10-17"));
        assertEquals("All dates", ExportRange.label("", ""));
        assertEquals("Until Oct 17, 2026", ExportRange.label("", "2026-10-17"));
    }

    @Test
    public void fileNameIsSafeAndDescriptive() {
        assertEquals("MedVault_Summary_Dr_Elara_De_Guzman_2026-10-01_to_2026-10-17.pdf",
                ExportRange.fileName("Dr. Elara De Guzman", "2026-10-01", "2026-10-17", "pdf"));
        assertEquals("MedVault_Summary_All_my_residents_all_dates.csv",
                ExportRange.fileName("All my residents", "", "", "csv"));
    }
}
