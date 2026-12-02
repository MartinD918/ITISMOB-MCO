package com.itismob.s01.dumpit.theodore.mco2.util;

import java.util.Collection;
import java.util.Locale;

/** Helper to compute the next sequential case number for a given year. */
public class CaseNumberGenerator {

    /**
     * Given existing case numbers and a target year, finds the highest sequence
     * suffix for formatted case numbers like "YYYY-XXXXX" and returns "YYYY-XXXXX"
     * for the next sequential case.
     */
    public static String generateNext(Collection<String> existingCaseNumbers, int year) {
        String yearPrefix = year + "-";
        int maxSeq = 0;
        if (existingCaseNumbers != null) {
            for (String num : existingCaseNumbers) {
                if (num != null && num.startsWith(yearPrefix)) {
                    String seqPart = num.substring(yearPrefix.length());
                    try {
                        int seq = Integer.parseInt(seqPart);
                        if (seq > maxSeq) maxSeq = seq;
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        return String.format(Locale.US, "%d-%05d", year, maxSeq + 1);
    }
}
