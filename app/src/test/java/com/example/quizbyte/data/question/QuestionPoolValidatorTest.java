package com.example.quizbyte.data.question;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class QuestionPoolValidatorTest {

    private static Map<String, Object> validRaw(String id) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", id);
        map.put("text", "Question " + id);
        map.put("options", Arrays.asList("A", "B", "C", "D"));
        map.put("correctIndex", 1L);
        map.put("explanation", "Explanation for " + id);
        return map;
    }

    @Test
    public void parseAndValidate_dropsAllMalformedVariantsWithoutThrowing() {
        List<Map<String, Object>> raw = new ArrayList<>();
        raw.add(null);

        // Missing / non-string id
        Map<String, Object> badId = validRaw("q-bad-id");
        badId.put("id", 123);
        raw.add(badId);

        // Empty text
        Map<String, Object> emptyText = validRaw("q-empty-text");
        emptyText.put("text", "   ");
        raw.add(emptyText);

        // Empty explanation
        Map<String, Object> emptyExp = validRaw("q-empty-exp");
        emptyExp.put("explanation", "");
        raw.add(emptyExp);

        // Options length != 4
        Map<String, Object> threeOpts = validRaw("q-3-opts");
        threeOpts.put("options", Arrays.asList("A", "B", "C"));
        raw.add(threeOpts);

        // Duplicate option
        Map<String, Object> dupOpt = validRaw("q-dup-opt");
        dupOpt.put("options", Arrays.asList("A", "A", "C", "D"));
        raw.add(dupOpt);

        // Empty option
        Map<String, Object> emptyOpt = validRaw("q-empty-opt");
        emptyOpt.put("options", Arrays.asList("A", " ", "C", "D"));
        raw.add(emptyOpt);

        // Non-whole number correctIndex
        Map<String, Object> floatIdx = validRaw("q-float-idx");
        floatIdx.put("correctIndex", 1.5);
        raw.add(floatIdx);

        // Out-of-range correctIndex
        Map<String, Object> highIdx = validRaw("q-high-idx");
        highIdx.put("correctIndex", 4);
        raw.add(highIdx);

        Map<String, Object> negIdx = validRaw("q-neg-idx");
        negIdx.put("correctIndex", -1);
        raw.add(negIdx);

        // Valid + duplicate id
        raw.add(validRaw("q-ok-1"));
        raw.add(validRaw("q-ok-1"));
        raw.add(validRaw("q-ok-2"));

        List<Question> parsed = QuestionPoolValidator.parseAndValidate(raw, "python");
        assertEquals(2, parsed.size());
        assertEquals("q-ok-1", parsed.get(0).getId());
        assertEquals("q-ok-2", parsed.get(1).getId());
        assertFalse(QuestionPoolValidator.isUsable(parsed));
    }

    @Test
    public void isUsable_requiresAtLeastFiveValidQuestions() {
        List<Map<String, Object>> five = Arrays.asList(
                validRaw("1"), validRaw("2"), validRaw("3"), validRaw("4"), validRaw("5"));
        List<Question> parsed = QuestionPoolValidator.parseAndValidate(five, "java");
        assertEquals(5, parsed.size());
        assertTrue(QuestionPoolValidator.isUsable(parsed));

        assertTrue(QuestionPoolValidator.parseAndValidate(null, "java").isEmpty());
        assertTrue(QuestionPoolValidator.parseAndValidate(
                Collections.emptyList(), "java").isEmpty());
    }
}
