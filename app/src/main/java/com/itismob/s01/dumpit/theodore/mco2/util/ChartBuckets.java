package com.itismob.s01.dumpit.theodore.mco2.util;

import java.util.LinkedHashMap;
import java.util.Map;

/** Shapes counts for charts, e.g. a pie with the top 5 procedures and one "Other" slice. */
public final class ChartBuckets {

    private ChartBuckets() { }

    /**
     * Keeps the first {@code top} entries (the input must already be sorted most-first, as
     * {@link CaseStats#countBy} returns it) and adds the rest up under {@code otherLabel}.
     */
    public static Map<String, Integer> topWithOther(Map<String, Integer> sorted, int top, String otherLabel) {
        Map<String, Integer> out = new LinkedHashMap<>();
        int other = 0;
        int i = 0;
        for (Map.Entry<String, Integer> e : sorted.entrySet()) {
            if (i++ < top) out.put(e.getKey(), e.getValue());
            else other += e.getValue();
        }
        if (other > 0) out.put(otherLabel, other);
        return out;
    }
}
