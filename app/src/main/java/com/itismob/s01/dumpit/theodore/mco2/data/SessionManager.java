package com.itismob.s01.dumpit.theodore.mco2.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.firebase.auth.FirebaseAuth;
import com.itismob.s01.dumpit.theodore.mco2.model.User;

/**
 * Remembers who is logged in (SharedPreferences) until they log out.
 * Screens call {@code new SessionManager(this).getUserId()} to know the current user.
 */
public class SessionManager {

    private static final String PREFS = "medvault_session";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_ROLE = "role";
    private static final String KEY_LAST_EMAIL = "last_email";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void login(User user) {
        prefs.edit()
                .putLong(KEY_USER_ID, user.getId())
                .putString(KEY_ROLE, user.getRole())
                .putString(KEY_LAST_EMAIL, user.getEmail())
                .apply();
    }

    public void logout() {
        // 1. Sign out remotely; 2. keep the last email so the login form can pre-fill it.
        FirebaseAuth.getInstance().signOut();
        prefs.edit().remove(KEY_USER_ID).remove(KEY_ROLE).apply();
    }

    public boolean isLoggedIn() { return getUserId() != 0; }

    public long getUserId() { return prefs.getLong(KEY_USER_ID, 0); }

    public String getRole() { return prefs.getString(KEY_ROLE, ""); }

    public String getLastEmail() { return prefs.getString(KEY_LAST_EMAIL, ""); }
}
