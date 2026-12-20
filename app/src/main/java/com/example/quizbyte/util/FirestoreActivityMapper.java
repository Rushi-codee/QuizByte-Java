package com.example.quizbyte.util;

import com.example.quizbyte.data.entity.Badge;
import com.example.quizbyte.data.entity.Certificate;
import com.example.quizbyte.data.entity.Score;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.Map;

public final class FirestoreActivityMapper {

    public static final String FIELD_SUBJECT = "subject";
    public static final String FIELD_DIFFICULTY = "difficulty";
    public static final String FIELD_CORRECT_ANSWERS = "correctAnswers";
    public static final String FIELD_TOTAL_QUESTIONS = "totalQuestions";
    public static final String FIELD_PERCENTAGE = "percentage";
    public static final String FIELD_TAKEN_AT = "takenAt";

    public static final String FIELD_ISSUED_AT = "issuedAt";

    public static final String FIELD_BADGE_TYPE = "badgeType";
    public static final String FIELD_EARNED_AT = "earnedAt";

    private FirestoreActivityMapper() {
    }

    public static String normalizeDifficultyForCloud(String difficulty) {
        if (difficulty == null) {
            return "";
        }
        String trimmed = difficulty.trim();
        if ("EASY".equals(trimmed) || "MEDIUM".equals(trimmed) || "HARD".equals(trimmed)) {
            return trimmed;
        }
        return "";
    }

    public static String scoreDocId(Score score) {
        String subject = nonNull(score != null ? score.getSubject() : null);
        String diff = normalizeDifficultyForCloud(score != null ? score.getDifficulty() : null);
        long takenAt = score != null ? score.getTakenAt() : 0L;
        return "s" + takenAt + "_" + shortHash(subject + "|" + diff);
    }

    public static String certificateDocId(Certificate certificate) {
        String subject = nonNull(certificate != null ? certificate.getSubject() : null);
        long issuedAt = certificate != null ? certificate.getIssuedAt() : 0L;
        return "c" + issuedAt + "_" + shortHash(subject);
    }

    public static Map<String, Object> scoreToMap(Score score) {
        Map<String, Object> map = new HashMap<>();
        map.put(FIELD_SUBJECT, nonNull(score != null ? score.getSubject() : null));
        map.put(FIELD_DIFFICULTY,
                normalizeDifficultyForCloud(score != null ? score.getDifficulty() : null));
        map.put(FIELD_CORRECT_ANSWERS, score != null ? (long) score.getCorrectAnswers() : 0L);
        map.put(FIELD_TOTAL_QUESTIONS, score != null ? (long) score.getTotalQuestions() : 1L);
        map.put(FIELD_PERCENTAGE, score != null ? score.getPercentage() : 0.0);
        map.put(FIELD_TAKEN_AT, score != null ? score.getTakenAt() : 0L);
        return map;
    }

    public static Map<String, Object> certificateToMap(Certificate certificate) {
        Map<String, Object> map = new HashMap<>();
        map.put(FIELD_SUBJECT, nonNull(certificate != null ? certificate.getSubject() : null));
        map.put(FIELD_PERCENTAGE, certificate != null ? certificate.getPercentage() : 0.0);
        map.put(FIELD_ISSUED_AT, certificate != null ? certificate.getIssuedAt() : 0L);
        return map;
    }

    public static Map<String, Object> badgeToMap(Badge badge) {
        Map<String, Object> map = new HashMap<>();
        map.put(FIELD_BADGE_TYPE, nonNull(badge != null ? badge.getBadgeType() : null));
        map.put(FIELD_EARNED_AT, badge != null ? badge.getEarnedAt() : 0L);
        return map;
    }

    public static Score scoreFromMap(Map<String, Object> data) {
        if (data == null) {
            return null;
        }
        String subject = stringOrEmpty(data.get(FIELD_SUBJECT));
        String diffRaw = stringOrEmpty(data.get(FIELD_DIFFICULTY));
        String diff = diffRaw.isEmpty() ? null : diffRaw;
        int correct = (int) longOrZero(data.get(FIELD_CORRECT_ANSWERS));
        int total = (int) longOrZero(data.get(FIELD_TOTAL_QUESTIONS));
        double pct = doubleOrZero(data.get(FIELD_PERCENTAGE));
        long takenAt = longOrZero(data.get(FIELD_TAKEN_AT));
        Score score = new Score(subject, correct, total, pct, takenAt, diff);
        score.setId(scoreDocId(score));
        return score;
    }

    public static Certificate certificateFromMap(Map<String, Object> data) {
        if (data == null) {
            return null;
        }
        String subject = stringOrEmpty(data.get(FIELD_SUBJECT));
        double pct = doubleOrZero(data.get(FIELD_PERCENTAGE));
        long issuedAt = longOrZero(data.get(FIELD_ISSUED_AT));
        Certificate cert = new Certificate(subject, pct, issuedAt);
        cert.setId(certificateDocId(cert));
        return cert;
    }

    public static Badge badgeFromMap(Map<String, Object> data) {
        if (data == null) {
            return null;
        }
        String badgeType = stringOrEmpty(data.get(FIELD_BADGE_TYPE));
        if (badgeType.isEmpty()) {
            return null;
        }
        long earnedAt = longOrZero(data.get(FIELD_EARNED_AT));
        return new Badge(badgeType, earnedAt);
    }

    private static String shortHash(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(8);
            for (int i = 0; i < 4; i++) {
                sb.append(String.format(java.util.Locale.US, "%02x", digest[i] & 0xff));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            return Integer.toHexString(input.hashCode());
        }
    }

    private static String nonNull(String value) {
        return value == null ? "" : value.trim();
    }

    private static String stringOrEmpty(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private static long longOrZero(Object value) {
        return value instanceof Number ? ((Number) value).longValue() : 0L;
    }

    private static double doubleOrZero(Object value) {
        return value instanceof Number ? ((Number) value).doubleValue() : 0.0;
    }
}
