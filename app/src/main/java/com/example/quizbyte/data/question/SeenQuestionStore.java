package com.example.quizbyte.data.question;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

public class SeenQuestionStore {

    private static final String PREF_NAME = "quizbyte_seen";

    private final SharedPreferences prefs;

    public SeenQuestionStore(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public Set<String> getSeenIds(String uid, String subjectId, Difficulty difficulty) {
        Set<String> stored = prefs.getStringSet(buildKey(uid, subjectId, difficulty), null);
        return stored != null ? new HashSet<>(stored) : new HashSet<>();
    }

    public void saveSeenIds(String uid, String subjectId, Difficulty difficulty, Set<String> ids) {
        String key = buildKey(uid, subjectId, difficulty);
        if (ids == null || ids.isEmpty()) {
            prefs.edit().remove(key).apply();
        } else {
            prefs.edit().putStringSet(key, new HashSet<>(ids)).apply();
        }
    }

    public void clearForUser(String uid) {
        if (uid == null || uid.trim().isEmpty()) {
            return;
        }
        String prefix = uid.trim() + "_";
        SharedPreferences.Editor editor = prefs.edit();
        for (String key : prefs.getAll().keySet()) {
            if (key != null && key.startsWith(prefix)) {
                editor.remove(key);
            }
        }
        editor.apply();
    }

    static String buildKey(String uid, String subjectId, Difficulty difficulty) {
        String safeUid = uid != null ? uid.trim() : "";
        String safeSubject = subjectId != null ? subjectId : "";
        String safeDiff = difficulty != null ? difficulty.getFileSuffix() : "medium";
        return safeUid + "_" + safeSubject + "_" + safeDiff;
    }
}
