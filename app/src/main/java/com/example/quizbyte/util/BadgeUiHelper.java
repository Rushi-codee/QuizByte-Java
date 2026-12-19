package com.example.quizbyte.util;

import android.content.Context;

import com.example.quizbyte.R;

public final class BadgeUiHelper {

    private BadgeUiHelper() {
    }

    public static String getDisplayName(Context context, String badgeType) {
        if (badgeType == null) {
            return "";
        }
        switch (badgeType) {
            case BadgeRules.FIRST_QUIZ:
                return context.getString(R.string.badge_FIRST_QUIZ_name);
            case BadgeRules.FIVE_QUIZZES:
                return context.getString(R.string.badge_FIVE_QUIZZES_name);
            case BadgeRules.PERFECT_SCORE:
                return context.getString(R.string.badge_PERFECT_SCORE_name);
            case BadgeRules.HIGH_SCORER:
                return context.getString(R.string.badge_HIGH_SCORER_name);
            case BadgeRules.SUBJECT_EXPLORER:
                return context.getString(R.string.badge_SUBJECT_EXPLORER_name);
            case BadgeRules.STREAK_3:
                return context.getString(R.string.badge_STREAK_3_name);
            default:
                return badgeType;
        }
    }

    public static String getDescription(Context context, String badgeType) {
        if (badgeType == null) {
            return "";
        }
        switch (badgeType) {
            case BadgeRules.FIRST_QUIZ:
                return context.getString(R.string.badge_FIRST_QUIZ_desc);
            case BadgeRules.FIVE_QUIZZES:
                return context.getString(R.string.badge_FIVE_QUIZZES_desc);
            case BadgeRules.PERFECT_SCORE:
                return context.getString(R.string.badge_PERFECT_SCORE_desc);
            case BadgeRules.HIGH_SCORER:
                return context.getString(R.string.badge_HIGH_SCORER_desc);
            case BadgeRules.SUBJECT_EXPLORER:
                return context.getString(R.string.badge_SUBJECT_EXPLORER_desc);
            case BadgeRules.STREAK_3:
                return context.getString(R.string.badge_STREAK_3_desc);
            default:
                return "";
        }
    }
}
