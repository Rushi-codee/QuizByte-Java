package com.example.quizbyte.data.question;

import android.content.Context;

import com.example.quizbyte.R;

public enum Difficulty {
    EASY(R.string.difficulty_easy),
    MEDIUM(R.string.difficulty_medium),
    HARD(R.string.difficulty_hard);

    private final int labelResId;

    Difficulty(int labelResId) {
        this.labelResId = labelResId;
    }

    public String getDisplayName(Context context) {
        return context.getString(labelResId);
    }
}
