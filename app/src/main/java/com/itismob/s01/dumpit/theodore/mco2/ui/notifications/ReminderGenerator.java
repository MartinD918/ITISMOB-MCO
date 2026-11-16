package com.itismob.s01.dumpit.theodore.mco2.ui.notifications;

import android.content.Context;

import com.itismob.s01.dumpit.theodore.mco2.data.CaseRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.NotificationRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.ReferenceRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.AppNotification;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.util.DateUtils;
import com.itismob.s01.dumpit.theodore.mco2.util.NotificationRules;

import java.util.List;

/**
 * Notifications & Reminders (owner: Sanson). Saves the reminders NotificationRules decides a
 * resident should get (incomplete logs, upcoming evaluation). Runs when the app opens and
 * whenever the Notifications page is shown; duplicates are skipped by dedup key.
 * PhoneNotifier then posts anything new to the phone; ReminderAlarm runs this daily.
 */
public final class ReminderGenerator {

    private ReminderGenerator() { }

    /** @return how many new reminders were added */
    public static int run(Context context, User user) {
        if (user == null || !user.isResident()) return 0;
        NotificationRepository notifications = new NotificationRepository(context);
        List<AppNotification> reminders = NotificationRules.reminders(
                user.getId(),
                new CaseRepository(context).getCasesForResident(user.getId()),
                notifications.getDedupKeys(user.getId()),
                new ReferenceRepository(context).getEvaluationDates(),
                DateUtils.today(),
                System.currentTimeMillis());
        int added = 0;
        for (AppNotification n : reminders) {
            if (notifications.add(n)) added++;
        }
        return added;
    }
}
