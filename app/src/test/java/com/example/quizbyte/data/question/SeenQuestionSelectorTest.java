package com.example.quizbyte.data.question;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class SeenQuestionSelectorTest {

    private static List<Question> buildPool(int size) {
        List<Question> pool = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            pool.add(new Question(
                    "py-e-" + i,
                    "python",
                    "Question " + i,
                    Arrays.asList("Right" + i, "WrongA", "WrongB", "WrongC"),
                    0,
                    "Explanation " + i
            ));
        }
        return pool;
    }

    @Test
    public void unseenPickedFirstWithNoRepeatsUntilExhausted() {
        List<Question> pool = buildPool(6);
        Set<String> seen = new HashSet<>();
        Random rng = new Random(42);

        // First pick of 3: all unseen, none repeated
        SeenQuestionSelector.SelectionResult first =
                SeenQuestionSelector.select(pool, seen, 3, rng);
        assertEquals(3, first.getSelected().size());
        assertFalse(first.isResetOccurred());
        assertEquals(3, first.getUpdatedSeenIds().size());

        // Second pick of 3: remaining 3 unseen, no overlap with first
        SeenQuestionSelector.SelectionResult second =
                SeenQuestionSelector.select(pool, first.getUpdatedSeenIds(), 3, rng);
        assertEquals(3, second.getSelected().size());
        assertFalse(second.isResetOccurred());
        assertEquals(6, second.getUpdatedSeenIds().size());

        Set<String> combinedIds = new HashSet<>();
        for (Question q : first.getSelected()) {
            combinedIds.add(q.getId());
        }
        for (Question q : second.getSelected()) {
            combinedIds.add(q.getId());
        }
        assertEquals(6, combinedIds.size());
    }

    @Test
    public void resetsSeenListWhenFewerThanCountUnseenRemain() {
        List<Question> pool = buildPool(5);
        Set<String> seen = new HashSet<>(Arrays.asList("py-e-0", "py-e-1", "py-e-2", "py-e-3"));

        SeenQuestionSelector.SelectionResult res =
                SeenQuestionSelector.select(pool, seen, 3, new Random(7));

        assertEquals(3, res.getSelected().size());
        assertTrue(res.isResetOccurred());
        assertTrue(res.getUpdatedSeenIds().isEmpty());

        boolean containsUnseen = false;
        for (Question q : res.getSelected()) {
            if ("py-e-4".equals(q.getId())) {
                containsUnseen = true;
            }
            assertEquals("Right" + q.getId().substring("py-e-".length()),
                    q.getOptions().get(q.getCorrectIndex()));
        }
        assertTrue("Remaining unseen question must be included", containsUnseen);
    }

    @Test
    public void parsesBundledJsonFormat() throws Exception {
        String json = "{\"questions\":[{\"id\":\"py-e-001\",\"text\":\"Q?\",\"options\":[\"a\",\"b\",\"c\",\"d\"],\"correctIndex\":2,\"explanation\":\"Exp\"}]}";
        List<Question> parsed = BundledQuestionSource.parseQuestionsJson(json, "python");
        assertEquals(1, parsed.size());
        assertEquals("py-e-001", parsed.get(0).getId());
        assertEquals(2, parsed.get(0).getCorrectIndex());
    }
}
