package com.example.quizbyte.util;

import com.example.quizbyte.data.entity.Score;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class BadgeRules {

    public static final String FIRST_QUIZ = "FIRST_QUIZ";
    public static final String FIVE_QUIZZES = "FIVE_QUIZZES";
    public static final String PERFECT_SCORE = "PERFECT_SCORE";
    public static final String HIGH_SCORER = "HIGH_SCORER";
    public static final String SUBJECT_EXPLORER = "SUBJECT_EXPLORER";
    public static final String STREAK_3 = "STREAK_3";

    public static final List<String> ALL_BADGE_TYPES = Collections.unmodifiableList(Arrays.asList(
            FIRST_QUIZ,
            FIVE_QUIZZES,
            PERFECT_SCORE,
            HIGH_SCORER,
            SUBJECT_EXPLORER,
            STREAK_3
    ));

    private BadgeRules() {
    }

    public static List<String> evaluateEarnedBadges(List<Score> scores) {
        if (scores == null || scores.isEmpty()) {
            return Collections.emptyList();
        }

        boolean hasPerfect = false;
        boolean hasHighScore = false;
        Set<String> distinctSubjects = new HashSet<>();
        int consecutivePassing = 0;
        boolean hasStreak3 = false;

        for (Score score : scores) {
            if (score == null) {
                continue;
            }
            double pct = score.getPercentage();
            if (pct >= 100.0) {
                hasPerfect = true;
            }
            if (pct >= 80.0) {
                hasHighScore = true;
            }
            if (score.getSubject() != null && !score.getSubject().trim().isEmpty()) {
                distinctSubjects.add(score.getSubject().trim());
            }
            if (pct >= 60.0) {
                consecutivePassing++;
                if (consecutivePassing >= 3) {
                    hasStreak3 = true;
                }
            } else {
                consecutivePassing = 0;
            }
        }

        List<String> earned = new ArrayList<>();
        if (scores.size() >= 1) {
            earned.add(FIRST_QUIZ);
        }
        if (scores.size() >= 5) {
            earned.add(FIVE_QUIZZES);
        }
        if (hasPerfect) {
            earned.add(PERFECT_SCORE);
        }
        if (hasHighScore) {
            earned.add(HIGH_SCORER);
        }
        if (distinctSubjects.size() >= 5) {
            earned.add(SUBJECT_EXPLORER);
        }
        if (hasStreak3) {
            earned.add(STREAK_3);
        }
        return earned;
    }
}
