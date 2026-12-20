package com.example.quizbyte.util;

import android.content.Context;
import android.util.Patterns;

import com.example.quizbyte.R;

import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class Validator {

    private static final int MIN_NAME_LENGTH = 2;
    private static final int MAX_NAME_LENGTH = 50;
    private static final int MIN_PASSWORD_LENGTH = 8;
    public static final int MAX_COLLEGE_LENGTH = 100;
    public static final int MAX_BRANCH_LENGTH = 60;
    public static final int MAX_INTERESTS_COUNT = 5;
    public static final int MAX_INTEREST_LENGTH = 20;
    public static final int MAX_BIO_LENGTH = 200;
    public static final int MAX_URL_LENGTH = 100;

    public static final List<String> YEAR_OF_STUDY_OPTIONS = Collections.unmodifiableList(Arrays.asList(
            "1st year",
            "2nd year",
            "3rd year",
            "4th year",
            "Postgraduate",
            "Working professional",
            "Other"
    ));

    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+?\\d{7,15}$");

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

    public static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static List<String> getCountryNames() {
        String[] isoCountries = Locale.getISOCountries();
        Set<String> unique = new HashSet<>();
        for (String code : isoCountries) {
            String display = new Locale("", code).getDisplayCountry(Locale.ENGLISH);
            if (display != null && !display.trim().isEmpty()) {
                unique.add(display.trim());
            }
        }
        List<String> sorted = new ArrayList<>(unique);
        Collections.sort(sorted);
        return Collections.unmodifiableList(sorted);
    }

    public static String validateCollege(Context context, String college) {
        String trimmed = trimToNull(college);
        if (trimmed != null && trimmed.length() > MAX_COLLEGE_LENGTH) {
            return getString(context, R.string.error_college_length,
                    "College or organization must be at most 100 characters");
        }
        return null;
    }

    public static String validateBranch(Context context, String branch) {
        String trimmed = trimToNull(branch);
        if (trimmed != null && trimmed.length() > MAX_BRANCH_LENGTH) {
            return getString(context, R.string.error_branch_length,
                    "Branch must be at most 60 characters");
        }
        return null;
    }

    public static String validateYearOfStudy(Context context, String yearOfStudy) {
        String trimmed = trimToNull(yearOfStudy);
        if (trimmed == null) {
            return null;
        }
        for (String option : YEAR_OF_STUDY_OPTIONS) {
            if (option.equalsIgnoreCase(trimmed)) {
                return null;
            }
        }
        return getString(context, R.string.error_year_invalid, "Select a valid year of study");
    }

    public static String validateCountry(Context context, String country) {
        String trimmed = trimToNull(country);
        if (trimmed == null) {
            return null;
        }
        for (String valid : getCountryNames()) {
            if (valid.equalsIgnoreCase(trimmed)) {
                return null;
            }
        }
        return getString(context, R.string.error_country_invalid, "Select a valid country");
    }

    public static String validatePhone(Context context, String phone) {
        String trimmed = trimToNull(phone);
        if (trimmed == null) {
            return null;
        }
        if (!PHONE_PATTERN.matcher(trimmed).matches()) {
            return getString(context, R.string.error_phone_invalid,
                    "Enter 7 to 15 digits (optional leading +)");
        }
        return null;
    }

    public static List<String> parseInterests(String interests) {
        List<String> result = new ArrayList<>();
        if (interests == null || interests.trim().isEmpty()) {
            return result;
        }
        String[] parts = interests.split(",");
        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }

    public static String normalizeInterests(String interests) {
        List<String> items = parseInterests(interests);
        if (items.isEmpty()) {
            return null;
        }
        return String.join(", ", items);
    }

    public static String validateInterests(Context context, String interests) {
        List<String> items = parseInterests(interests);
        if (items.size() > MAX_INTERESTS_COUNT) {
            return getString(context, R.string.error_interests_count,
                    "Add at most 5 interests");
        }
        for (String item : items) {
            if (item.length() > MAX_INTEREST_LENGTH) {
                return getString(context, R.string.error_interest_length,
                        "Each interest must be at most 20 characters");
            }
        }
        return null;
    }

    public static String validateBio(Context context, String bio) {
        String trimmed = trimToNull(bio);
        if (trimmed != null && trimmed.length() > MAX_BIO_LENGTH) {
            return getString(context, R.string.error_bio_length,
                    "Bio must be at most 200 characters");
        }
        return null;
    }

    public static String validateGithubUrl(Context context, String url) {
        String trimmed = trimToNull(url);
        if (trimmed == null) {
            return null;
        }
        if (trimmed.length() > MAX_URL_LENGTH) {
            return getString(context, R.string.error_url_length,
                    "URL must be at most 100 characters");
        }
        if (!hasValidHttpsHost(trimmed, "github.com", "www.github.com")) {
            return getString(context, R.string.error_github_url_invalid,
                    "GitHub URL must start with https://github.com/ and be at most 100 characters");
        }
        return null;
    }

    public static String validateLinkedinUrl(Context context, String url) {
        String trimmed = trimToNull(url);
        if (trimmed == null) {
            return null;
        }
        if (trimmed.length() > MAX_URL_LENGTH) {
            return getString(context, R.string.error_url_length,
                    "URL must be at most 100 characters");
        }
        if (!hasValidHttpsHost(trimmed, "linkedin.com", "www.linkedin.com")) {
            return getString(context, R.string.error_linkedin_url_invalid,
                    "LinkedIn URL must start with https://linkedin.com/ or https://www.linkedin.com/ and be at most 100 characters");
        }
        return null;
    }

    private static boolean hasValidHttpsHost(String url, String... allowedHosts) {
        if (!url.toLowerCase(Locale.US).startsWith("https://")) {
            return false;
        }
        try {
            URI uri = URI.create(url);
            String host = uri.getHost();
            if (host == null) {
                return false;
            }
            String lowerHost = host.toLowerCase(Locale.US);
            for (String allowed : allowedHosts) {
                if (lowerHost.equals(allowed)) {
                    return true;
                }
            }
            return false;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static String getString(Context context, int resId, String fallback) {
        return context != null ? context.getString(resId) : fallback;
    }
}
