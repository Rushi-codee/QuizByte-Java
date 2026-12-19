package com.example.quizbyte.util;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {

    private static final String PREF_NAME = "quizbyte_session";
    private static final String KEY_USER_ID = "user_id";
    public static final int NO_USER_ID = -1;

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveUserId(int userId) {
        prefs.edit().putInt(KEY_USER_ID, userId).apply();
    }

    public int getUserId() {
        return prefs.getInt(KEY_USER_ID, NO_USER_ID);
    }

    public boolean isLoggedIn() {
        return getUserId() != NO_USER_ID;
    }

    public void clear() {
        prefs.edit().remove(KEY_USER_ID).apply();
    }
}
