package com.example.quizbyte.data.question;

import android.content.Context;

import com.example.quizbyte.R;

import java.util.Locale;

public enum Difficulty {
    EASY(R.string.difficulty_easy, 15, 5),
    MEDIUM(R.string.difficulty_medium, 10, 5),
    HARD(R.string.difficulty_hard, 5, 2);

    private final int labelResId;
    private final int timerSeconds;
    private final int warningThresholdSeconds;

    Difficulty(int labelResId, int timerSeconds, int warningThresholdSeconds) {
        this.labelResId = labelResId;
        this.timerSeconds = timerSeconds;
        this.warningThresholdSeconds = warningThresholdSeconds;
    }

    public String getDisplayName(Context context) {
        return context.getString(labelResId);
    }

    public int getTimerSeconds() {
        return timerSeconds;
    }

    public int getWarningThresholdSeconds() {
        return warningThresholdSeconds;
    }

    public String getFileSuffix() {
        return name().toLowerCase(Locale.US);
    }
}
