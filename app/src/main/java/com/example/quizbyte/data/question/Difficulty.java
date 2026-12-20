package com.example.quizbyte.data.question;

import android.content.Context;

import com.example.quizbyte.R;

import java.util.Locale;

public enum Difficulty {
    EASY(R.string.difficulty_easy, 15),
    MEDIUM(R.string.difficulty_medium, 10),
    HARD(R.string.difficulty_hard, 50);

    private final int labelResId;
    private final int timerSeconds;

    Difficulty(int labelResId, int timerSeconds) {
        this.labelResId = labelResId;
        this.timerSeconds = timerSeconds;
    }

    public String getDisplayName(Context context) {
        return context.getString(labelResId);
    }

    public int getTimerSeconds() {
        return timerSeconds;
    }

    public String getFileSuffix() {
        return name().toLowerCase(Locale.US);
    }
}
