package com.itismob.s01.dumpit.theodore.mco2.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.time.LocalDateTime;
import java.time.ZoneId;

public class RelativeTimeTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Manila");

    private static long at(int month, int day, int hour, int minute) {
        return LocalDateTime.of(2026, month, day, hour, minute).atZone(ZONE).toInstant().toEpochMilli();
    }

    private static final long NOW = at(10, 17, 15, 0);

    @Test
    public void underAMinuteIsJustNow() {
        assertEquals("Just now", RelativeTime.format(NOW - 30_000, NOW, ZONE));
    }

    @Test
    public void minutesAndHoursWithinTheDay() {
        assertEquals("5 min ago", RelativeTime.format(at(10, 17, 14, 55), NOW, ZONE));
        assertEquals("1 hr ago", RelativeTime.format(at(10, 17, 14, 0), NOW, ZONE));
        assertEquals("3 hrs ago", RelativeTime.format(at(10, 17, 12, 0), NOW, ZONE));
    }

    @Test
    public void previousCalendarDayIsYesterdayWithTime() {
        assertEquals("Yesterday at 9:05 PM", RelativeTime.format(at(10, 16, 21, 5), NOW, ZONE));
    }

    @Test
    public void olderIsTheDate() {
        assertEquals("Oct 3 at 8:00 AM", RelativeTime.format(at(10, 3, 8, 0), NOW, ZONE));
    }
}
