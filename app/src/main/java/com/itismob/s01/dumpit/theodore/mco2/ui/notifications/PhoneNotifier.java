package com.itismob.s01.dumpit.theodore.mco2.ui.notifications;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.itismob.s01.dumpit.theodore.mco2.MainActivity;
import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.data.NotificationRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.AppNotification;
import com.itismob.s01.dumpit.theodore.mco2.util.PushRules;

import java.util.List;

/**
 * Notifications & Reminders (owner: Sanson). Posts the signed-in user's new in-app
 * notifications to the phone's notification shade. Which ones and how many is decided by
 * {@link PushRules}; tapping one opens MainActivity on the Notifications tab.
 * Notifications only ever say what the in-app list says — never a patient name.
 */
public final class PhoneNotifier {

    public static final String CHANNEL_ID = "medvault_reminders";
    private static final String GROUP = "medvault_group";
    private static final int SUMMARY_ID = 0;

    private PhoneNotifier() { }

    /** True when Android lets the app post notifications (Android 13+ asks the user). */
    public static boolean canPost(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    /** Creates the "Reminders" channel once (safe to call every time). */
    public static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                context.getString(R.string.notif_channel_name), NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription(context.getString(R.string.notif_channel_desc));
        context.getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }

    /**
     * Posts this user's unread, not-yet-posted notifications. If posting is not allowed,
     * nothing is marked, so they go out once the user allows notifications.
     * @return how many phone notifications were posted
     */
    @SuppressWarnings("MissingPermission")   // checked by canPost
    public static int deliver(Context context, long userId) {
        if (userId == 0 || !canPost(context)) return 0;
        createChannel(context);

        // 1. What is waiting?
        NotificationRepository repo = new NotificationRepository(context);
        List<AppNotification> all = repo.getForUser(userId);
        List<AppNotification> post = PushRules.toPost(all, PushRules.MAX_POSTED);
        int extra = PushRules.overflow(all, PushRules.MAX_POSTED);
        if (post.isEmpty()) return 0;

        // 2. One phone notification each (id = the in-app row id, so re-posting replaces).
        NotificationManagerCompat manager = NotificationManagerCompat.from(context);
        PendingIntent open = openNotificationsTab(context);
        for (AppNotification n : post) {
            manager.notify((int) n.getId(), new NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notifications)
                    .setContentTitle(n.getTitle())
                    .setContentText(n.getMessage())
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(n.getMessage()))
                    .setColor(ContextCompat.getColor(context, R.color.mv_primary))
                    .setWhen(n.getCreatedAt())
                    .setShowWhen(true)
                    .setGroup(GROUP)
                    .setContentIntent(open)
                    .setAutoCancel(true)
                    .build());
        }

        // 3. A group summary so several reminders stack neatly; mentions any that didn't fit.
        String summary = extra > 0
                ? context.getResources().getQuantityString(R.plurals.notif_more_fmt, extra, extra)
                : context.getString(R.string.notif_summary_title);
        manager.notify(SUMMARY_ID, new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notifications)
                .setContentTitle(context.getString(R.string.notif_summary_title))
                .setContentText(summary)
                .setColor(ContextCompat.getColor(context, R.color.mv_primary))
                .setGroup(GROUP)
                .setGroupSummary(true)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build());

        // 4. Everything waiting is now delivered (the overflow is covered by the summary).
        repo.markPushed(PushRules.toPost(all, Integer.MAX_VALUE));
        return post.size();
    }

    /** Clears this app's notifications from the shade (after "Mark all as read" or log-out). */
    public static void clearAll(Context context) {
        NotificationManagerCompat.from(context).cancelAll();
    }

    private static PendingIntent openNotificationsTab(Context context) {
        Intent intent = new Intent(context, MainActivity.class)
                .putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_NOTIFICATIONS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
