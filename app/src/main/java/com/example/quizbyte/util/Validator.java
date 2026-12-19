package com.example.quizbyte.util;

import android.content.Context;
import android.util.Patterns;

import com.example.quizbyte.R;

import java.util.Locale;
import java.util.regex.Pattern;

public final class Validator {

    private static final int MIN_NAME_LENGTH = 2;
    private static final int MAX_NAME_LENGTH = 50;
    private static final int MIN_PASSWORD_LENGTH = 8;

    // Used only when running on a pure JVM where android.util.Patterns.EMAIL_ADDRESS is null.
    private static final Pattern FALLBACK_EMAIL_PATTERN = Pattern.compile(
            "[a-zA-Z0-9\\+\\.\\_\\%\\-\\+]{1,256}" +
                    "\\@" +
                    "[a-zA-Z0-9][a-zA-Z0-9\\-]{0,64}" +
                    "(" +
                    "\\." +
                    "[a-zA-Z0-9][a-zA-Z0-9\\-]{0,25}" +
                    ")+"
    );

    private Validator() {
    }

    public static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.US);
    }

    public static String validateName(Context context, String name) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty()) {
            return getString(context, R.string.error_name_required, "Name is required");
        }
        if (trimmed.length() < MIN_NAME_LENGTH || trimmed.length() > MAX_NAME_LENGTH) {
            return getString(context, R.string.error_name_length,
                    "Name must be between 2 and 50 characters");
        }
        return null;
    }

    public static String validateEmail(Context context, String email) {
        String normalized = normalizeEmail(email);
        if (normalized.isEmpty()) {
            return getString(context, R.string.error_email_required, "Email is required");
        }
        Pattern pattern = Patterns.EMAIL_ADDRESS != null
                ? Patterns.EMAIL_ADDRESS
                : FALLBACK_EMAIL_PATTERN;
        if (!pattern.matcher(normalized).matches()) {
            return getString(context, R.string.error_email_invalid, "Enter a valid email address");
        }
        return null;
    }

    public static String validatePassword(Context context, String password) {
        if (password == null || password.isEmpty()) {
            return getString(context, R.string.error_password_required, "Password is required");
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            return getString(context, R.string.error_password_length,
                    "Password must be at least 8 characters");
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (int i = 0; i < password.length(); i++) {
            char ch = password.charAt(i);
            if (Character.isLetter(ch)) {
                hasLetter = true;
            } else if (Character.isDigit(ch)) {
                hasDigit = true;
            }
        }
        if (!hasLetter || !hasDigit) {
            return getString(context, R.string.error_password_complexity,
                    "Password must include at least one letter and one digit");
        }
        return null;
    }

    public static String passwordsMatch(Context context, String password, String confirmPassword) {
        if (confirmPassword == null || confirmPassword.isEmpty()) {
            return getString(context, R.string.error_confirm_password_required,
                    "Please confirm your password");
        }
        if (!confirmPassword.equals(password)) {
            return getString(context, R.string.error_passwords_mismatch, "Passwords do not match");
        }
        return null;
    }

    private static String getString(Context context, int resId, String fallback) {
        return context != null ? context.getString(resId) : fallback;
    }
}
