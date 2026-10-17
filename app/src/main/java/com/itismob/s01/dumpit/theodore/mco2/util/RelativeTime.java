package com.itismob.s01.dumpit.theodore.mco2.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Facebook-style time labels for the Notifications page (owner: Sanson):
 * "Just now", "5 min ago", "3 hrs ago", "Yesterday at 9:05 PM", "Oct 3 at 8:00 AM".
 */
public final class RelativeTime {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.US);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MMM d", Locale.US);

    private RelativeTime() { }

    public static String format(long thenMillis, long nowMillis) {
        return format(thenMillis, nowMillis, ZoneId.systemDefault());
    }

    public static String format(long thenMillis, long nowMillis, ZoneId zone) {
        long minutes = (nowMillis - thenMillis) / 60_000;
        ZonedDateTime then = Instant.ofEpochMilli(thenMillis).atZone(zone);
        LocalDate today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate();

        if (minutes < 1) return "Just now";
        if (then.toLocalDate().equals(today)) {
            if (minutes < 60) return minutes + " min ago";
            long hours = minutes / 60;
            return hours + (hours == 1 ? " hr ago" : " hrs ago");
        }
        if (then.toLocalDate().equals(today.minusDays(1))) return "Yesterday at " + then.format(TIME);
        return then.format(DAY) + " at " + then.format(TIME);
    }
}
