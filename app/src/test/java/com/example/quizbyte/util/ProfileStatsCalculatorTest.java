package com.example.quizbyte.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.example.quizbyte.data.entity.Badge;
import com.example.quizbyte.data.entity.Score;

import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class ProfileStatsCalculatorTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    private static long millisAt(int year, int month, int day, int hour, int minute) {
        return LocalDateTime.of(year, month, day, hour, minute)
                .atZone(ZONE)
                .toInstant()
                .toEpochMilli();
    }

    private static Clock clockAt(int year, int month, int day, int hour, int minute) {
        return Clock.fixed(Instant.ofEpochMilli(millisAt(year, month, day, hour, minute)), ZONE);
    }

    @Test
    public void emptyScores_returnsDefaultsAndLevelOne() {
        ProfileStatsCalculator.ProfileStats stats = ProfileStatsCalculator.calculate(
                Collections.emptyList(),
                Collections.emptyList(),
                clockAt(2026, 3, 15, 12, 0),
                ZONE
        );

        assertEquals(0, stats.totalQuizzes);
        assertEquals(0.0, stats.averagePercentage, 0.001);
        assertEquals(0.0, stats.bestPercentage, 0.001);
        assertNull(stats.bestSubject);
        assertEquals(0, stats.totalCorrectAnswers);
        assertNull(stats.strongestSubject);
        assertEquals(0, stats.currentStreakDays);
        assertEquals(0, stats.bestStreakDays);
        assertEquals(1, stats.level);
        assertEquals("Beginner", stats.levelTitle);
        assertEquals(25, stats.nextLevelThreshold);
        assertEquals(0.0, stats.levelProgressFraction, 0.001);
        assertEquals(0, stats.badgesEarnedCount);
        assertEquals(BadgeRules.ALL_BADGE_TYPES.size(), stats.totalBadgeTypes);
    }

    @Test
    public void strongestSubject_requiresMinimumTwoQuizzes() {
        List<Score> singlePerSubject = Arrays.asList(
                new Score(1, "Java", 10, 10, 100.0, millisAt(2026, 3, 15, 10, 0)),
                new Score(1, "Python", 8, 10, 80.0, millisAt(2026, 3, 15, 11, 0))
        );
        ProfileStatsCalculator.ProfileStats stats1 = ProfileStatsCalculator.calculate(
                singlePerSubject, Collections.emptyList(), clockAt(2026, 3, 15, 12, 0), ZONE);
        assertNull(stats1.strongestSubject);
        assertEquals("Java", stats1.bestSubject);
        assertEquals(100.0, stats1.bestPercentage, 0.001);

        List<Score> withTwoPython = Arrays.asList(
                new Score(1, "Java", 10, 10, 100.0, millisAt(2026, 3, 15, 10, 0)),
                new Score(1, "Python", 8, 10, 80.0, millisAt(2026, 3, 15, 11, 0)),
                new Score(1, "Python", 9, 10, 90.0, millisAt(2026, 3, 15, 11, 30))
        );
        ProfileStatsCalculator.ProfileStats stats2 = ProfileStatsCalculator.calculate(
                withTwoPython, Collections.emptyList(), clockAt(2026, 3, 15, 12, 0), ZONE);
        assertEquals("Python", stats2.strongestSubject);
        assertEquals(27, stats2.totalCorrectAnswers);
        assertEquals(90.0, stats2.averagePercentage, 0.001);
    }

    @Test
    public void streak_sameDayTwiceCountsAsOneDay() {
        List<Score> scores = Arrays.asList(
                new Score(1, "C", 5, 10, 50.0, millisAt(2026, 3, 15, 9, 0)),
                new Score(1, "C", 6, 10, 60.0, millisAt(2026, 3, 15, 21, 0))
        );
        ProfileStatsCalculator.ProfileStats stats = ProfileStatsCalculator.calculate(
                scores, Collections.emptyList(), clockAt(2026, 3, 15, 22, 0), ZONE);
        assertEquals(1, stats.currentStreakDays);
        assertEquals(1, stats.bestStreakDays);
    }

    @Test
    public void streak_crossingMidnightAndMonthEnd() {
        List<Score> scores = Arrays.asList(
                new Score(1, "Go", 7, 10, 70.0, millisAt(2026, 1, 30, 23, 50)),
                new Score(1, "Go", 7, 10, 70.0, millisAt(2026, 1, 31, 0, 5)),
                new Score(1, "Go", 7, 10, 70.0, millisAt(2026, 2, 1, 14, 0))
        );
        // On Feb 2 (yesterday was Feb 1), streak of 3 is still active
        ProfileStatsCalculator.ProfileStats statsYesterday = ProfileStatsCalculator.calculate(
                scores, Collections.emptyList(), clockAt(2026, 2, 2, 8, 0), ZONE);
        assertEquals(3, statsYesterday.currentStreakDays);
        assertEquals(3, statsYesterday.bestStreakDays);
    }

    @Test
    public void streak_gapOfOneDayResetsCurrentButPreservesBest() {
        List<Score> scores = Arrays.asList(
                new Score(1, "Rust", 8, 10, 80.0, millisAt(2026, 3, 10, 10, 0)),
                new Score(1, "Rust", 8, 10, 80.0, millisAt(2026, 3, 11, 10, 0)),
                new Score(1, "Rust", 8, 10, 80.0, millisAt(2026, 3, 12, 10, 0)),
                // Gap on March 13
                new Score(1, "Rust", 8, 10, 80.0, millisAt(2026, 3, 14, 10, 0))
        );
        // On March 16, March 14 is 2 days ago -> current streak is 0, best is 3
        ProfileStatsCalculator.ProfileStats stats = ProfileStatsCalculator.calculate(
                scores, Collections.emptyList(), clockAt(2026, 3, 16, 10, 0), ZONE);
        assertEquals(0, stats.currentStreakDays);
        assertEquals(3, stats.bestStreakDays);
    }

    @Test
    public void levelAndTitleProgression_matchesFormula() {
        assertEquals(1, ProfileStatsCalculator.computeLevel(0));
        assertEquals("Beginner", ProfileStatsCalculator.getTitleForLevel(1));
        assertEquals(1, ProfileStatsCalculator.computeLevel(24));
        assertEquals(2, ProfileStatsCalculator.computeLevel(25));
        assertEquals("Learner", ProfileStatsCalculator.getTitleForLevel(2));
        assertEquals(3, ProfileStatsCalculator.computeLevel(75));
        assertEquals("Coder", ProfileStatsCalculator.getTitleForLevel(3));
        assertEquals(4, ProfileStatsCalculator.computeLevel(150));
        assertEquals("Pro", ProfileStatsCalculator.getTitleForLevel(4));
        assertEquals(5, ProfileStatsCalculator.computeLevel(250));
        assertEquals("Expert", ProfileStatsCalculator.getTitleForLevel(5));
        assertEquals(6, ProfileStatsCalculator.computeLevel(375));
        assertEquals("Master", ProfileStatsCalculator.getTitleForLevel(6));

        // 100 correct -> Level 3 (threshold 75, next threshold 150 -> 25 / 75 = 1/3)
        List<Score> scores = Collections.nCopies(10,
                new Score(1, "SQL", 10, 10, 100.0, millisAt(2026, 3, 15, 10, 0)));
        List<Badge> badges = Arrays.asList(
                new Badge(1, BadgeRules.FIRST_QUIZ, 1L),
                new Badge(1, BadgeRules.PERFECT_SCORE, 2L)
        );
        ProfileStatsCalculator.ProfileStats stats = ProfileStatsCalculator.calculate(
                scores, badges, clockAt(2026, 3, 15, 12, 0), ZONE);
        assertEquals(3, stats.level);
        assertEquals("Coder", stats.levelTitle);
        assertEquals(150, stats.nextLevelThreshold);
        assertEquals(1.0 / 3.0, stats.levelProgressFraction, 0.001);
        assertEquals(2, stats.badgesEarnedCount);
    }
}
