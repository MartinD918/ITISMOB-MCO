package com.itismob.s01.dumpit.theodore.mco2.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

import com.itismob.s01.dumpit.theodore.mco2.model.AppNotification;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Notifications (owner: Sanson): the in-app Notifications page, plus the "posted to phone"
 * flag used by ui/notifications/PhoneNotifier.
 */
public class NotificationRepository {

    private final DbHelper db;

    public NotificationRepository(Context context) {
        this.db = DbHelper.getInstance(context);
        SampleData.ensureSeeded(context);
    }

    /** Newest first. */
    public List<AppNotification> getForUser(long userId) {
        List<AppNotification> out = new ArrayList<>();
        try (Cursor c = db.getReadableDatabase().query(DbHelper.T_NOTIFS, null, "user_id=?",
                new String[]{String.valueOf(userId)}, null, null, "created_at DESC, id DESC")) {
            while (c.moveToNext()) out.add(fromCursor(c));
        }
        return out;
    }

    public int getUnreadCount(long userId) {
        try (Cursor c = db.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + DbHelper.T_NOTIFS + " WHERE user_id=? AND is_read=0",
                new String[]{String.valueOf(userId)})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    /** Every dedup key this user already has, so a reminder is never added twice. */
    public Set<String> getDedupKeys(long userId) {
        Set<String> keys = new HashSet<>();
        try (Cursor c = db.getReadableDatabase().query(DbHelper.T_NOTIFS, new String[]{"dedup_key"},
                "user_id=? AND dedup_key<>''", new String[]{String.valueOf(userId)}, null, null, null)) {
            while (c.moveToNext()) keys.add(c.getString(0));
        }
        return keys;
    }

    /** Adds the notification unless one with the same non-empty dedup key exists for that user. */
    public boolean add(AppNotification n) {
        if (!n.getDedupKey().isEmpty() && getDedupKeys(n.getUserId()).contains(n.getDedupKey())) {
            return false;
        }
        ContentValues cv = new ContentValues();
        cv.put("user_id", n.getUserId());
        cv.put("type", n.getType());
        cv.put("title", n.getTitle());
        cv.put("message", n.getMessage());
        cv.put("case_number", n.getCaseNumber());
        cv.put("dedup_key", n.getDedupKey());
        cv.put("created_at", n.getCreatedAt());
        cv.put("is_read", n.isRead() ? 1 : 0);
        cv.put("is_pushed", n.isPushed() ? 1 : 0);
        n.setId(db.getWritableDatabase().insert(DbHelper.T_NOTIFS, null, cv));
        return true;
    }

    public void markRead(long notificationId) {
        ContentValues cv = new ContentValues();
        cv.put("is_read", 1);
        db.getWritableDatabase().update(DbHelper.T_NOTIFS, cv, "id=?", new String[]{String.valueOf(notificationId)});
    }

    /** Records that these notifications are now in the phone's notification shade. */
    public void markPushed(List<AppNotification> posted) {
        ContentValues cv = new ContentValues();
        cv.put("is_pushed", 1);
        for (AppNotification n : posted) {
            db.getWritableDatabase().update(DbHelper.T_NOTIFS, cv, "id=?", new String[]{String.valueOf(n.getId())});
            n.setPushed(true);
        }
    }

    public void markAllRead(long userId) {
        ContentValues cv = new ContentValues();
        cv.put("is_read", 1);
        db.getWritableDatabase().update(DbHelper.T_NOTIFS, cv, "user_id=?", new String[]{String.valueOf(userId)});
    }

    private static AppNotification fromCursor(Cursor c) {
        AppNotification n = new AppNotification();
        n.setId(c.getLong(c.getColumnIndexOrThrow("id")));
        n.setUserId(c.getLong(c.getColumnIndexOrThrow("user_id")));
        n.setType(UserRepository.str(c, "type"));
        n.setTitle(UserRepository.str(c, "title"));
        n.setMessage(UserRepository.str(c, "message"));
        n.setCaseNumber(UserRepository.str(c, "case_number"));
        n.setDedupKey(UserRepository.str(c, "dedup_key"));
        n.setCreatedAt(c.getLong(c.getColumnIndexOrThrow("created_at")));
        n.setRead(c.getInt(c.getColumnIndexOrThrow("is_read")) == 1);
        n.setPushed(c.getInt(c.getColumnIndexOrThrow("is_pushed")) == 1);
        return n;
    }
}
