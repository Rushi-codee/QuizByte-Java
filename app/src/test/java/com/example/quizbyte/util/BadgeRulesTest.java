package com.example.quizbyte.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.quizbyte.data.entity.Score;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class BadgeRulesTest {

    private static Score score(String subject, double percentage, long takenAt) {
        int correct = (int) Math.round(percentage / 10.0);
        return new Score(1, subject, correct, 10, percentage, takenAt);
    }

    @Test
    public void emptyScoresEarnsNoBadges() {
        List<String> badges = BadgeRules.evaluateEarnedBadges(Collections.emptyList());
        assertTrue(badges.isEmpty());
    }

    @Test
    public void firstQuizEarnedOnSingleAttempt() {
        List<String> badges = BadgeRules.evaluateEarnedBadges(
                Collections.singletonList(score("Java", 40.0, 1000L)));
        assertTrue(badges.contains(BadgeRules.FIRST_QUIZ));
        assertFalse(badges.contains(BadgeRules.FIVE_QUIZZES));
        assertFalse(badges.contains(BadgeRules.HIGH_SCORER));
        assertFalse(badges.contains(BadgeRules.PERFECT_SCORE));
    }

    @Test
    public void fiveQuizzesThreshold() {
        List<Score> four = Arrays.asList(
                score("Java", 50.0, 4L),
                score("Java", 50.0, 3L),
                score("Java", 50.0, 2L),
                score("Java", 50.0, 1L)
        );
        assertFalse(BadgeRules.evaluateEarnedBadges(four).contains(BadgeRules.FIVE_QUIZZES));

        List<Score> five = Arrays.asList(
                score("Java", 50.0, 5L),
                score("Java", 50.0, 4L),
                score("Java", 50.0, 3L),
                score("Java", 50.0, 2L),
                score("Java", 50.0, 1L)
        );
        assertTrue(BadgeRules.evaluateEarnedBadges(five).contains(BadgeRules.FIVE_QUIZZES));
    }

    @Test
    public void highScorerAndPerfectScoreThresholds() {
        List<String> below80 = BadgeRules.evaluateEarnedBadges(
                Collections.singletonList(score("C", 79.9, 1L)));
        assertFalse(below80.contains(BadgeRules.HIGH_SCORER));
        assertFalse(below80.contains(BadgeRules.PERFECT_SCORE));

        List<String> at80 = BadgeRules.evaluateEarnedBadges(
                Collections.singletonList(score("C", 80.0, 1L)));
        assertTrue(at80.contains(BadgeRules.HIGH_SCORER));
        assertFalse(at80.contains(BadgeRules.PERFECT_SCORE));

        List<String> at100 = BadgeRules.evaluateEarnedBadges(
                Collections.singletonList(score("C", 100.0, 1L)));
        assertTrue(at100.contains(BadgeRules.HIGH_SCORER));
        assertTrue(at100.contains(BadgeRules.PERFECT_SCORE));
    }

    @Test
    public void subjectExplorerRequiresFiveDistinctSubjects() {
        List<Score> fourSubjects = Arrays.asList(
                score("C", 70.0, 5L),
                score("C++", 70.0, 4L),
                score("Java", 70.0, 3L),
                score("Python", 70.0, 2L),
                score("Java", 70.0, 1L)
        );
        assertFalse(BadgeRules.evaluateEarnedBadges(fourSubjects)
                .contains(BadgeRules.SUBJECT_EXPLORER));

        List<Score> fiveSubjects = Arrays.asList(
                score("C", 70.0, 5L),
                score("C++", 70.0, 4L),
                score("Java", 70.0, 3L),
                score("Python", 70.0, 2L),
                score("Go", 70.0, 1L)
        );
        assertTrue(BadgeRules.evaluateEarnedBadges(fiveSubjects)
                .contains(BadgeRules.SUBJECT_EXPLORER));
    }

    @Test
    public void streak3RequiresThreeConsecutivePassingQuizzes() {
        List<Score> brokenStreak = Arrays.asList(
                score("Java", 70.0, 5L),
                score("Java", 60.0, 4L),
                score("Java", 59.0, 3L),
                score("Java", 80.0, 2L),
                score("Java", 90.0, 1L)
        );
        assertFalse(BadgeRules.evaluateEarnedBadges(brokenStreak).contains(BadgeRules.STREAK_3));

        List<Score> validStreak = Arrays.asList(
                score("Java", 50.0, 4L),
                score("Java", 60.0, 3L),
                score("Java", 75.0, 2L),
                score("Java", 80.0, 1L)
        );
        assertTrue(BadgeRules.evaluateEarnedBadges(validStreak).contains(BadgeRules.STREAK_3));
    }
}
