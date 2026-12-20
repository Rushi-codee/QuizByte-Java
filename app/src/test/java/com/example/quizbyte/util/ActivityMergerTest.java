package com.example.quizbyte.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.quizbyte.data.entity.Badge;
import com.example.quizbyte.data.entity.Certificate;
import com.example.quizbyte.data.entity.Score;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class ActivityMergerTest {

    @Test
    public void emptyLocalAndCloud_producesNothing() {
        ActivityMerger.MergeResult result = ActivityMerger.merge(
                1,
                Collections.emptyList(), Collections.emptyList(),
                Collections.emptyList(), Collections.emptyList(),
                Collections.emptyList(), Collections.emptyList()
        );
        assertFalse(result.hasLocalInserts());
        assertFalse(result.hasCloudUploads());
    }

    @Test
    public void cloudOnly_insertsLocallyWithNothingToUpload() {
        Map<String, Object> cloudScore = FirestoreActivityMapper.scoreToMap(
                new Score(9, "Python", 9, 10, 90.0, 1000L, "HARD"));
        Map<String, Object> cloudCert = FirestoreActivityMapper.certificateToMap(
                new Certificate(9, "Python", 90.0, 1000L));
        Map<String, Object> cloudBadge = FirestoreActivityMapper.badgeToMap(
                new Badge(9, BadgeRules.HIGH_SCORER, 1000L));

        ActivityMerger.MergeResult result = ActivityMerger.merge(
                1,
                Collections.emptyList(), Collections.singletonList(cloudScore),
                Collections.emptyList(), Collections.singletonList(cloudCert),
                Collections.emptyList(), Collections.singletonList(cloudBadge)
        );

        assertEquals(1, result.scoresToInsertLocal.size());
        assertEquals(1, result.scoresToInsertLocal.get(0).getUserId());
        assertEquals("HARD", result.scoresToInsertLocal.get(0).getDifficulty());
        assertEquals(1, result.certificatesToInsertLocal.size());
        assertEquals(1, result.badgesToInsertLocal.size());
        assertFalse(result.hasCloudUploads());
    }

    @Test
    public void localOnly_uploadsToCloudWithNothingToInsert() {
        Score s = new Score(1, "Java", 8, 10, 80.0, 2000L, "MEDIUM");
        Certificate c = new Certificate(1, "Java", 80.0, 2000L);
        Badge b = new Badge(1, BadgeRules.FIRST_QUIZ, 2000L);

        ActivityMerger.MergeResult result = ActivityMerger.merge(
                1,
                Collections.singletonList(s), Collections.emptyList(),
                Collections.singletonList(c), Collections.emptyList(),
                Collections.singletonList(b), Collections.emptyList()
        );

        assertFalse(result.hasLocalInserts());
        assertEquals(1, result.scoresToUploadCloud.size());
        assertEquals(1, result.certificatesToUploadCloud.size());
        assertEquals(1, result.badgesToUploadCloud.size());
    }

    @Test
    public void overlapAndNullDifficultyMatch_producesNoDuplicatesAndIdempotentOnSecondRun() {
        Score oldLocal = new Score(1, "C", 7, 10, 70.0, 3000L, null);
        Map<String, Object> cloudEmptyDiff = FirestoreActivityMapper.scoreToMap(
                new Score(1, "C", 7, 10, 70.0, 3000L, ""));

        Score extraLocal = new Score(1, "Go", 10, 10, 100.0, 4000L, "EASY");
        Map<String, Object> extraCloud = FirestoreActivityMapper.scoreToMap(
                new Score(1, "Rust", 6, 10, 60.0, 5000L, "HARD"));

        List<Score> localScores = Arrays.asList(oldLocal, extraLocal);
        List<Map<String, Object>> cloudScores = Arrays.asList(cloudEmptyDiff, extraCloud);

        ActivityMerger.MergeResult first = ActivityMerger.merge(
                1,
                localScores, cloudScores,
                Collections.emptyList(), Collections.emptyList(),
                Collections.emptyList(), Collections.emptyList()
        );

        assertEquals(1, first.scoresToInsertLocal.size());
        assertEquals("Rust", first.scoresToInsertLocal.get(0).getSubject());
        assertEquals(1, first.scoresToUploadCloud.size());
        assertTrue(first.scoresToUploadCloud.containsKey(
                FirestoreActivityMapper.scoreDocId(extraLocal)));

        // Second run after applying inserts/uploads yields nothing new
        List<Score> mergedLocal = Arrays.asList(oldLocal, extraLocal, first.scoresToInsertLocal.get(0));
        List<Map<String, Object>> mergedCloud = Arrays.asList(
                cloudEmptyDiff, extraCloud, FirestoreActivityMapper.scoreToMap(extraLocal));

        ActivityMerger.MergeResult second = ActivityMerger.merge(
                1,
                mergedLocal, mergedCloud,
                Collections.emptyList(), Collections.emptyList(),
                Collections.emptyList(), Collections.emptyList()
        );
        assertFalse(second.hasLocalInserts());
        assertFalse(second.hasCloudUploads());
    }
}
