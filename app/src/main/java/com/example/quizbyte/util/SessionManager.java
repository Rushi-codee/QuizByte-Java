package com.example.quizbyte.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SessionManager {

    private static final String PREF_NAME = "quizbyte_session";
    private static final String KEY_UID = "user_uid";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveUid(String uid) {
        if (uid == null || uid.trim().isEmpty()) {
            clear();
        } else {
            prefs.edit().putString(KEY_UID, uid.trim()).apply();
        }
    }

    public String getUid() {
        String stored = prefs.getString(KEY_UID, null);
        if (stored != null && !stored.trim().isEmpty()) {
            return stored;
        }
        try {
            FirebaseUser current = FirebaseAuth.getInstance().getCurrentUser();
            if (current != null && !current.getUid().isEmpty()) {
                saveUid(current.getUid());
                return current.getUid();
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public boolean isLoggedIn() {
        String uid = getUid();
        return uid != null && !uid.isEmpty();
    }

    public void clear() {
        prefs.edit().remove(KEY_UID).apply();
    }
}
