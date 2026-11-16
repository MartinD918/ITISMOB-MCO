package com.itismob.s01.dumpit.theodore.mco2.ui.notifications;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.itismob.s01.dumpit.theodore.mco2.data.SessionManager;
import com.itismob.s01.dumpit.theodore.mco2.data.UserRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.util.PushRules;

import java.util.TimeZone;

/**
 * Notifications & Reminders (owner: Sanson). A daily AlarmManager check at
 * {@link PushRules#DAILY_HOUR}:00: refreshes the signed-in resident's reminders (incomplete
 * logs, evaluation coming up) and posts anything new to the phone. Re-armed after a reboot.
 */
public class ReminderAlarm extends BroadcastReceiver {

    private static final String ACTION_DAILY = "com.itismob.s01.dumpit.theodore.mco2.DAILY_REMINDERS";

    /** Arms (or re-arms) the daily check. Inexact, so Android can batch it to save battery. */
    public static void schedule(Context context) {
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        if (alarms == null) return;
        long first = PushRules.nextDailyTrigger(System.currentTimeMillis(), PushRules.DAILY_HOUR, TimeZone.getDefault());
        alarms.setInexactRepeating(AlarmManager.RTC_WAKEUP, first, AlarmManager.INTERVAL_DAY, pending(context));
    }

    /** Stops the daily check (on log-out). */
    public static void cancel(Context context) {
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        if (alarms != null) alarms.cancel(pending(context));
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        // 1. After a reboot alarms are gone — arm it again.
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            if (new SessionManager(context).isLoggedIn()) schedule(context);
            return;
        }
        // 2. Daily check for whoever is signed in on this phone.
        SessionManager session = new SessionManager(context);
        if (!session.isLoggedIn()) return;
        User user = new UserRepository(context).getUser(session.getUserId());
        if (user == null || !user.isActive()) return;
        ReminderGenerator.run(context, user);
        PhoneNotifier.deliver(context, user.getId());
    }

    private static PendingIntent pending(Context context) {
        Intent intent = new Intent(context, ReminderAlarm.class).setAction(ACTION_DAILY);
        return PendingIntent.getBroadcast(context, 1, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
