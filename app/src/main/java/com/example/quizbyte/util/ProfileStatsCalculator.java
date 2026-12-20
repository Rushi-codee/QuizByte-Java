package com.example.quizbyte.util;

import com.example.quizbyte.data.entity.Badge;
import com.example.quizbyte.data.entity.Score;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Pure Java calculator for derived profile statistics.
 *
 * Level formula:
 * Level N (N >= 1) requires 25 * N * (N - 1) / 2 total correct answers:
 *   Level 1: 0, Level 2: 25, Level 3: 75, Level 4: 150, Level 5: 250, Level 6: 375, ...
 */
public final class ProfileStatsCalculator {

    public static final class ProfileStats {
        public final int totalQuizzes;
        public final double averagePercentage;
        public final double bestPercentage;
        public final String bestSubject;
        public final int totalCorrectAnswers;
        public final String strongestSubject;
        public final int currentStreakDays;
        public final int bestStreakDays;
        public final int level;
        public final String levelTitle;
        public final int nextLevelThreshold;
        public final double levelProgressFraction;
        public final int badgesEarnedCount;
        public final int totalBadgeTypes;

        public ProfileStats(int totalQuizzes,
                            double averagePercentage,
                            double bestPercentage,
                            String bestSubject,
                            int totalCorrectAnswers,
                            String strongestSubject,
                            int currentStreakDays,
                            int bestStreakDays,
                            int level,
                            String levelTitle,
                            int nextLevelThreshold,
                            double levelProgressFraction,
                            int badgesEarnedCount,
                            int totalBadgeTypes) {
            this.totalQuizzes = totalQuizzes;
            this.averagePercentage = averagePercentage;
            this.bestPercentage = bestPercentage;
            this.bestSubject = bestSubject;
            this.totalCorrectAnswers = totalCorrectAnswers;
            this.strongestSubject = strongestSubject;
            this.currentStreakDays = currentStreakDays;
            this.bestStreakDays = bestStreakDays;
            this.level = level;
            this.levelTitle = levelTitle;
            this.nextLevelThreshold = nextLevelThreshold;
            this.levelProgressFraction = levelProgressFraction;
            this.badgesEarnedCount = badgesEarnedCount;
            this.totalBadgeTypes = totalBadgeTypes;
        }
    }

    private static final int MIN_QUIZZES_FOR_STRONGEST = 2;

    private ProfileStatsCalculator() {
    }

    public static ProfileStats calculate(List<Score> scores, List<Badge> badges) {
        return calculate(scores, badges, Clock.systemDefaultZone(), ZoneId.systemDefault());
    }

    public static ProfileStats calculate(List<Score> scores,
                                         List<Badge> badges,
                                         Clock clock,
                                         ZoneId zoneId) {
        int totalQuizzes = scores != null ? scores.size() : 0;
        double sumPercentage = 0.0;
        double bestPercentage = 0.0;
        String bestSubject = null;
        int totalCorrect = 0;

        Map<String, List<Double>> subjectPercentages = new HashMap<>();
        TreeSet<LocalDate> activeDays = new TreeSet<>();

        if (scores != null) {
            for (Score s : scores) {
                sumPercentage += s.getPercentage();
                totalCorrect += Math.max(0, s.getCorrectAnswers());
                if (bestSubject == null || s.getPercentage() > bestPercentage) {
                    bestPercentage = s.getPercentage();
                    bestSubject = s.getSubject();
                }
                if (s.getSubject() != null && !s.getSubject().trim().isEmpty()) {
                    subjectPercentages
                            .computeIfAbsent(s.getSubject(), k -> new ArrayList<>())
                            .add(s.getPercentage());
                }
                if (s.getTakenAt() > 0) {
                    LocalDate day = Instant.ofEpochMilli(s.getTakenAt())
                            .atZone(zoneId)
                            .toLocalDate();
                    activeDays.add(day);
                }
            }
        }

        double averagePercentage = totalQuizzes > 0 ? sumPercentage / totalQuizzes : 0.0;
        String strongestSubject = findStrongestSubject(subjectPercentages);
        int bestStreak = computeBestStreak(activeDays);
        LocalDate today = LocalDate.now(clock.withZone(zoneId));
        int currentStreak = computeCurrentStreak(activeDays, today);

        int level = computeLevel(totalCorrect);
        int currentThreshold = thresholdForLevel(level);
        int nextThreshold = thresholdForLevel(level + 1);
        int span = Math.max(1, nextThreshold - currentThreshold);
        double progress = (double) (totalCorrect - currentThreshold) / span;
        progress = Math.max(0.0, Math.min(1.0, progress));

        Set<String> earnedTypes = new HashSet<>();
        if (badges != null) {
            for (Badge b : badges) {
                if (b.getBadgeType() != null) {
                    earnedTypes.add(b.getBadgeType());
                }
            }
        }

        return new ProfileStats(
                totalQuizzes,
                averagePercentage,
                bestPercentage,
                bestSubject,
                totalCorrect,
                strongestSubject,
                currentStreak,
                bestStreak,
                level,
                getTitleForLevel(level),
                nextThreshold,
                progress,
                earnedTypes.size(),
                BadgeRules.ALL_BADGE_TYPES.size()
        );
    }

    public static int thresholdForLevel(int level) {
        if (level <= 1) {
            return 0;
        }
        return 25 * level * (level - 1) / 2;
    }

    public static int computeLevel(int totalCorrectAnswers) {
        int safeCorrect = Math.max(0, totalCorrectAnswers);
        int level = 1;
        while (safeCorrect >= thresholdForLevel(level + 1)) {
            level++;
        }
        return level;
    }

    public static String getTitleForLevel(int level) {
        if (level <= 1) {
            return "Beginner";
        } else if (level == 2) {
            return "Learner";
        } else if (level == 3) {
            return "Coder";
        } else if (level == 4) {
            return "Pro";
        } else if (level == 5) {
            return "Expert";
        } else {
            return "Master";
        }
    }

    private static String findStrongestSubject(Map<String, List<Double>> subjectPercentages) {
        String strongest = null;
        double highestAvg = -1.0;
        for (Map.Entry<String, List<Double>> entry : subjectPercentages.entrySet()) {
            List<Double> values = entry.getValue();
            if (values.size() < MIN_QUIZZES_FOR_STRONGEST) {
                continue;
            }
            double sum = 0.0;
            for (double v : values) {
                sum += v;
            }
            double avg = sum / values.size();
            if (strongest == null || avg > highestAvg) {
                highestAvg = avg;
                strongest = entry.getKey();
            }
        }
        return strongest;
    }

    private static int computeBestStreak(TreeSet<LocalDate> activeDays) {
        if (activeDays.isEmpty()) {
            return 0;
        }
        int best = 0;
        int run = 0;
        LocalDate prev = null;
        for (LocalDate day : activeDays) {
            if (prev != null && prev.plusDays(1).equals(day)) {
                run++;
            } else {
                run = 1;
            }
            if (run > best) {
                best = run;
            }
            prev = day;
        }
        return best;
    }

    private static int computeCurrentStreak(TreeSet<LocalDate> activeDays, LocalDate today) {
        if (activeDays.isEmpty()) {
            return 0;
        }
        LocalDate cursor;
        if (activeDays.contains(today)) {
            cursor = today;
        } else if (activeDays.contains(today.minusDays(1))) {
            cursor = today.minusDays(1);
        } else {
            return 0;
        }
        int streak = 0;
        while (activeDays.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }
}
