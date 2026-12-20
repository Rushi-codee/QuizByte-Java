package com.example.quizbyte.util;

import com.example.quizbyte.data.entity.Badge;
import com.example.quizbyte.data.entity.Certificate;
import com.example.quizbyte.data.entity.Score;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ActivityMerger {

    public static final class MergeResult {
        public final List<Score> scoresToInsertLocal;
        public final Map<String, Map<String, Object>> scoresToUploadCloud;
        public final List<Certificate> certificatesToInsertLocal;
        public final Map<String, Map<String, Object>> certificatesToUploadCloud;
        public final List<Badge> badgesToInsertLocal;
        public final Map<String, Map<String, Object>> badgesToUploadCloud;

        public MergeResult(List<Score> scoresToInsertLocal,
                           Map<String, Map<String, Object>> scoresToUploadCloud,
                           List<Certificate> certificatesToInsertLocal,
                           Map<String, Map<String, Object>> certificatesToUploadCloud,
                           List<Badge> badgesToInsertLocal,
                           Map<String, Map<String, Object>> badgesToUploadCloud) {
            this.scoresToInsertLocal = scoresToInsertLocal;
            this.scoresToUploadCloud = scoresToUploadCloud;
            this.certificatesToInsertLocal = certificatesToInsertLocal;
            this.certificatesToUploadCloud = certificatesToUploadCloud;
            this.badgesToInsertLocal = badgesToInsertLocal;
            this.badgesToUploadCloud = badgesToUploadCloud;
        }

        public boolean hasLocalInserts() {
            return !scoresToInsertLocal.isEmpty()
                    || !certificatesToInsertLocal.isEmpty()
                    || !badgesToInsertLocal.isEmpty();
        }

        public boolean hasCloudUploads() {
            return !scoresToUploadCloud.isEmpty()
                    || !certificatesToUploadCloud.isEmpty()
                    || !badgesToUploadCloud.isEmpty();
        }
    }

    private ActivityMerger() {
    }

    public static MergeResult merge(int localUserId,
                                    List<Score> localScores,
                                    List<Map<String, Object>> cloudScores,
                                    List<Certificate> localCertificates,
                                    List<Map<String, Object>> cloudCertificates,
                                    List<Badge> localBadges,
                                    List<Map<String, Object>> cloudBadges) {
        // 1. Scores
        Set<String> localScoreKeys = new HashSet<>();
        if (localScores != null) {
            for (Score s : localScores) {
                localScoreKeys.add(scoreKey(s.getTakenAt(), s.getSubject(), s.getDifficulty()));
            }
        }

        Set<String> cloudScoreKeys = new HashSet<>();
        List<Score> scoresToInsert = new ArrayList<>();
        if (cloudScores != null) {
            for (Map<String, Object> raw : cloudScores) {
                Score converted = FirestoreActivityMapper.scoreFromMap(localUserId, raw);
                if (converted == null) {
                    continue;
                }
                String key = scoreKey(
                        converted.getTakenAt(), converted.getSubject(), converted.getDifficulty());
                cloudScoreKeys.add(key);
                if (localScoreKeys.add(key)) {
                    scoresToInsert.add(converted);
                }
            }
        }

        Map<String, Map<String, Object>> scoresToUpload = new LinkedHashMap<>();
        if (localScores != null) {
            for (Score s : localScores) {
                String key = scoreKey(s.getTakenAt(), s.getSubject(), s.getDifficulty());
                if (!cloudScoreKeys.contains(key)) {
                    scoresToUpload.put(
                            FirestoreActivityMapper.scoreDocId(s),
                            FirestoreActivityMapper.scoreToMap(s));
                }
            }
        }

        // 2. Certificates
        Set<String> localCertKeys = new HashSet<>();
        if (localCertificates != null) {
            for (Certificate c : localCertificates) {
                localCertKeys.add(certKey(c.getIssuedAt(), c.getSubject()));
            }
        }

        Set<String> cloudCertKeys = new HashSet<>();
        List<Certificate> certsToInsert = new ArrayList<>();
        if (cloudCertificates != null) {
            for (Map<String, Object> raw : cloudCertificates) {
                Certificate converted =
                        FirestoreActivityMapper.certificateFromMap(localUserId, raw);
                if (converted == null) {
                    continue;
                }
                String key = certKey(converted.getIssuedAt(), converted.getSubject());
                cloudCertKeys.add(key);
                if (localCertKeys.add(key)) {
                    certsToInsert.add(converted);
                }
            }
        }

        Map<String, Map<String, Object>> certsToUpload = new LinkedHashMap<>();
        if (localCertificates != null) {
            for (Certificate c : localCertificates) {
                String key = certKey(c.getIssuedAt(), c.getSubject());
                if (!cloudCertKeys.contains(key)) {
                    certsToUpload.put(
                            FirestoreActivityMapper.certificateDocId(c),
                            FirestoreActivityMapper.certificateToMap(c));
                }
            }
        }

        // 3. Badges
        Set<String> localBadgeKeys = new HashSet<>();
        if (localBadges != null) {
            for (Badge b : localBadges) {
                if (b.getBadgeType() != null) {
                    localBadgeKeys.add(b.getBadgeType());
                }
            }
        }

        Set<String> cloudBadgeKeys = new HashSet<>();
        List<Badge> badgesToInsert = new ArrayList<>();
        if (cloudBadges != null) {
            for (Map<String, Object> raw : cloudBadges) {
                Badge converted = FirestoreActivityMapper.badgeFromMap(localUserId, raw);
                if (converted == null || converted.getBadgeType() == null) {
                    continue;
                }
                String key = converted.getBadgeType();
                cloudBadgeKeys.add(key);
                if (localBadgeKeys.add(key)) {
                    badgesToInsert.add(converted);
                }
            }
        }

        Map<String, Map<String, Object>> badgesToUpload = new LinkedHashMap<>();
        if (localBadges != null) {
            for (Badge b : localBadges) {
                String key = b.getBadgeType();
                if (key != null && !key.isEmpty() && !cloudBadgeKeys.contains(key)) {
                    badgesToUpload.put(key, FirestoreActivityMapper.badgeToMap(b));
                }
            }
        }

        return new MergeResult(
                scoresToInsert,
                scoresToUpload,
                certsToInsert,
                certsToUpload,
                badgesToInsert,
                badgesToUpload
        );
    }

    private static String scoreKey(long takenAt, String subject, String difficulty) {
        String safeSubject = subject == null ? "" : subject.trim();
        String normDiff = FirestoreActivityMapper.normalizeDifficultyForCloud(difficulty);
        return takenAt + "|" + safeSubject + "|" + normDiff;
    }

    private static String certKey(long issuedAt, String subject) {
        String safeSubject = subject == null ? "" : subject.trim();
        return issuedAt + "|" + safeSubject;
    }
}
