package com.itismob.s01.dumpit.theodore.mco2.util;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class CaseNumberGeneratorTest {

    @Test
    public void testEmptyListStartsAtOne() {
        String next = CaseNumberGenerator.generateNext(Collections.emptyList(), 2026);
        assertEquals("2026-00001", next);
    }

    @Test
    public void testSequentialIncrement() {
        List<String> existing = Arrays.asList("2026-00001", "2026-00002", "2026-00042");
        String next = CaseNumberGenerator.generateNext(existing, 2026);
        assertEquals("2026-00043", next);
    }

    @Test
    public void testDifferentYearResetsSequence() {
        List<String> existing = Arrays.asList("2025-00100", "2025-00200");
        String next = CaseNumberGenerator.generateNext(existing, 2026);
        assertEquals("2026-00001", next);
    }

    @Test
    public void testIgnoresInvalidFormats() {
        List<String> existing = Arrays.asList("2026-00005", "INVALID", "2026-abc");
        String next = CaseNumberGenerator.generateNext(existing, 2026);
        assertEquals("2026-00006", next);
    }
}
