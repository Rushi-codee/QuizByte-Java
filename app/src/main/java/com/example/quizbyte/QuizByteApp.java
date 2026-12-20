package com.example.quizbyte;

import android.app.Application;

import com.example.quizbyte.util.ThemePreference;

public class QuizByteApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        ThemePreference.applySavedTheme(this);
    }
}
