package com.itismob.s01.dumpit.theodore.mco2.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.itismob.s01.dumpit.theodore.mco2.model.AppNotification;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

public class PushRulesTest {

    private static final TimeZone MANILA = TimeZone.getTimeZone("Asia/Manila");

    private static AppNotification n(long id, long createdAt, boolean read, boolean pushed) {
        AppNotification a = new AppNotification(1L, AppNotification.TYPE_APPROVED, "t" + id, "m", "", "", createdAt);
        a.setId(id);
        a.setRead(read);
        a.setPushed(pushed);
        return a;
    }

    private static long at(int year, int month, int day, int hour, int minute) {
        Calendar c = Calendar.getInstance(MANILA);
        c.clear();
        c.set(year, month - 1, day, hour, minute, 0);
        return c.getTimeInMillis();
    }

    @Test
    public void postsOnlyUnreadNotYetPosted() {
        List<AppNotification> all = Arrays.asList(
                n(1, 100, false, false),   // new → post
                n(2, 200, true, false),    // already read in the app → skip
                n(3, 300, false, true));   // already on the phone → skip
        List<AppNotification> out = PushRules.toPost(all, 5);
        assertEquals(1, out.size());
        assertEquals(1, out.get(0).getId());
    }

    @Test
    public void newestFirstAndCappedAtMax() {
        List<AppNotification> all = new ArrayList<>();
        for (int i = 1; i <= 6; i++) all.add(n(i, i * 10L, false, false));
        List<AppNotification> out = PushRules.toPost(all, 3);
        assertEquals(3, out.size());
        assertEquals(6, out.get(0).getId());
        assertEquals(5, out.get(1).getId());
        assertEquals(4, out.get(2).getId());
        assertEquals(3, PushRules.overflow(all, 3));
    }

    @Test
    public void overflowIsZeroWhenEverythingFits() {
        assertEquals(0, PushRules.overflow(Arrays.asList(n(1, 1, false, false)), 3));
        assertEquals(0, PushRules.overflow(new ArrayList<>(), 3));
    }

    @Test
    public void nothingToPostWhenListEmpty() {
        assertTrue(PushRules.toPost(new ArrayList<>(), 3).isEmpty());
    }

    @Test
    public void nextDailyTriggerIsLaterToday() {
        long now = at(2026, 11, 16, 6, 30);
        assertEquals(at(2026, 11, 16, 8, 0), PushRules.nextDailyTrigger(now, 8, MANILA));
    }

    @Test
    public void nextDailyTriggerRollsToTomorrowOnceTimeHasPassed() {
        assertEquals(at(2026, 11, 17, 8, 0), PushRules.nextDailyTrigger(at(2026, 11, 16, 8, 0), 8, MANILA));
        assertEquals(at(2026, 12, 1, 8, 0), PushRules.nextDailyTrigger(at(2026, 11, 30, 21, 15), 8, MANILA));
    }
}
