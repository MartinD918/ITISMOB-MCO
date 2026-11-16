package com.itismob.s01.dumpit.theodore.mco2.util;

import com.itismob.s01.dumpit.theodore.mco2.model.AppNotification;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

/**
 * Notifications & Reminders (owner: Sanson) — which in-app notifications go to the phone's
 * notification shade, and when the daily reminder check runs. Plain Java (unit-tested);
 * {@code ui/notifications/PhoneNotifier} posts the results.
 */
public final class PushRules {

    /** Most phone notifications posted at once; the rest are folded into one summary line. */
    public static final int MAX_POSTED = 3;
    /** Hour of the day (24h) the daily reminder check runs. */
    public static final int DAILY_HOUR = 8;

    private PushRules() { }

    /** Unread notifications not yet on the phone, newest first, at most {@code max}. */
    public static List<AppNotification> toPost(List<AppNotification> all, int max) {
        List<AppNotification> waiting = waiting(all);
        return new ArrayList<>(waiting.subList(0, Math.min(max, waiting.size())));
    }

    /** How many waiting notifications did not fit in {@link #toPost}. */
    public static int overflow(List<AppNotification> all, int max) {
        return Math.max(0, waiting(all).size() - max);
    }

    /** The next time (millis) the clock shows {@code hour}:00, strictly after {@code now}. */
    public static long nextDailyTrigger(long now, int hour, TimeZone zone) {
        Calendar c = Calendar.getInstance(zone);
        c.setTimeInMillis(now);
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        if (c.getTimeInMillis() <= now) c.add(Calendar.DAY_OF_MONTH, 1);
        return c.getTimeInMillis();
    }

    private static List<AppNotification> waiting(List<AppNotification> all) {
        List<AppNotification> out = new ArrayList<>();
        for (AppNotification n : all) {
            if (!n.isRead() && !n.isPushed()) out.add(n);
        }
        out.sort((a, b) -> a.getCreatedAt() != b.getCreatedAt()
                ? Long.compare(b.getCreatedAt(), a.getCreatedAt())
                : Long.compare(b.getId(), a.getId()));
        return out;
    }
}
