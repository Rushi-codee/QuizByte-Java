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

    public Set<String> getSeenIds(int userId, String subjectId, Difficulty difficulty) {
        Set<String> stored = prefs.getStringSet(buildKey(userId, subjectId, difficulty), null);
        return stored != null ? new HashSet<>(stored) : new HashSet<>();
    }

    public void saveSeenIds(int userId, String subjectId, Difficulty difficulty, Set<String> ids) {
        String key = buildKey(userId, subjectId, difficulty);
        if (ids == null || ids.isEmpty()) {
            prefs.edit().remove(key).apply();
        } else {
            prefs.edit().putStringSet(key, new HashSet<>(ids)).apply();
        }
    }

    public void clearForUser(int userId) {
        String prefix = userId + "_";
        SharedPreferences.Editor editor = prefs.edit();
        for (String key : prefs.getAll().keySet()) {
            if (key != null && key.startsWith(prefix)) {
                editor.remove(key);
            }
        }
        editor.apply();
    }

    static String buildKey(int userId, String subjectId, Difficulty difficulty) {
        String safeSubject = subjectId != null ? subjectId : "";
        String safeDiff = difficulty != null ? difficulty.getFileSuffix() : "medium";
        return userId + "_" + safeSubject + "_" + safeDiff;
    }
}
