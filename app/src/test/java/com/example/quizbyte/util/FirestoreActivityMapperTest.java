package com.example.quizbyte.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.quizbyte.data.entity.Badge;
import com.example.quizbyte.data.entity.Certificate;
import com.example.quizbyte.data.entity.Score;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class FirestoreActivityMapperTest {

    @Test
    public void scoreToMap_hasExactKeysNoNullsAndCorrectTypes() {
        Score score = new Score(5, "Python", 8, 10, 80.0, 1700000000000L, null);
        Map<String, Object> map = FirestoreActivityMapper.scoreToMap(score);

        Set<String> expected = new HashSet<>(Arrays.asList(
                "subject", "difficulty", "correctAnswers",
                "totalQuestions", "percentage", "takenAt"
        ));
        assertEquals(expected, map.keySet());
        for (Object v : map.values()) {
            assertNotNull(v);
        }
        assertEquals("Python", map.get("subject"));
        assertEquals("", map.get("difficulty"));
        assertTrue(map.get("correctAnswers") instanceof Long);
        assertTrue(map.get("totalQuestions") instanceof Long);
        assertTrue(map.get("percentage") instanceof Double);
        assertTrue(map.get("takenAt") instanceof Long);
        assertEquals(8L, map.get("correctAnswers"));
        assertEquals(10L, map.get("totalQuestions"));
        assertEquals(80.0, (Double) map.get("percentage"), 0.001);
        assertEquals(1700000000000L, map.get("takenAt"));

        String docId1 = FirestoreActivityMapper.scoreDocId(score);
        String docId2 = FirestoreActivityMapper.scoreDocId(
                new Score(9, "Python", 8, 10, 80.0, 1700000000000L, ""));
        assertEquals(docId1, docId2);
        assertTrue(docId1.startsWith("s1700000000000_"));
    }

    @Test
    public void certificateToMap_hasExactKeysAndTypes() {
        Certificate cert = new Certificate(3, "Java", 90.0, 1700000000100L);
        Map<String, Object> map = FirestoreActivityMapper.certificateToMap(cert);

        assertEquals(new HashSet<>(Arrays.asList("subject", "percentage", "issuedAt")),
                map.keySet());
        assertEquals("Java", map.get("subject"));
        assertTrue(map.get("percentage") instanceof Double);
        assertTrue(map.get("issuedAt") instanceof Long);
        assertTrue(FirestoreActivityMapper.certificateDocId(cert)
                .startsWith("c1700000000100_"));
    }

    @Test
    public void badgeToMap_hasExactKeysAndTypes() {
        Badge badge = new Badge(3, BadgeRules.FIRST_QUIZ, 1700000000200L);
        Map<String, Object> map = FirestoreActivityMapper.badgeToMap(badge);

        assertEquals(new HashSet<>(Arrays.asList("badgeType", "earnedAt")), map.keySet());
        assertEquals(BadgeRules.FIRST_QUIZ, map.get("badgeType"));
        assertTrue(map.get("earnedAt") instanceof Long);

        Score roundTrip = FirestoreActivityMapper.scoreFromMap(1,
                FirestoreActivityMapper.scoreToMap(
                        new Score(1, "C", 7, 10, 70.0, 123L, null)));
        assertNull(roundTrip.getDifficulty());
    }
}
