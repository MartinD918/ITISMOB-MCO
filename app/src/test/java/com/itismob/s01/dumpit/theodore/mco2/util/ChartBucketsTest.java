package com.itismob.s01.dumpit.theodore.mco2.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

public class ChartBucketsTest {

    private static Map<String, Integer> counts(Object... kv) {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], (Integer) kv[i + 1]);
        return m;
    }

    @Test
    public void keepsEverythingWhenWithinLimit() {
        Map<String, Integer> out = ChartBuckets.topWithOther(counts("A", 5, "B", 3), 5, "Other");
        assertEquals(counts("A", 5, "B", 3), out);
    }

    @Test
    public void groupsTheRestIntoOther() {
        Map<String, Integer> in = counts("A", 9, "B", 8, "C", 7, "D", 6, "E", 5, "F", 4, "G", 3);
        Map<String, Integer> out = ChartBuckets.topWithOther(in, 5, "Other");
        assertEquals(6, out.size());
        assertEquals(Integer.valueOf(7), out.get("Other"));
        assertEquals("Other", new ArrayList<>(out.keySet()).get(5));
    }

    @Test
    public void exactlyTopCountHasNoOther() {
        Map<String, Integer> in = counts("A", 5, "B", 4, "C", 3);
        assertEquals(3, ChartBuckets.topWithOther(in, 3, "Other").size());
    }

    @Test
    public void emptyStaysEmpty() {
        assertEquals(0, ChartBuckets.topWithOther(counts(), 5, "Other").size());
    }
}
