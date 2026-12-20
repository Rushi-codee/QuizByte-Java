package com.example.quizbyte.data.question.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.example.quizbyte.data.question.Question;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class AiResponseParserTest {

    private static String buildQuestionJson(String text, String[] opts, int correctIndex) {
        return "{\"text\":\"" + text + "\",\"options\":[\""
                + opts[0] + "\",\"" + opts[1] + "\",\"" + opts[2] + "\",\"" + opts[3]
                + "\"],\"correctIndex\":" + correctIndex + ",\"explanation\":\"Because.\"}";
    }

    private static String validFiveQuestionsJson() {
        StringBuilder sb = new StringBuilder("{\"questions\":[");
        for (int i = 0; i < 5; i++) {
            if (i > 0) sb.append(",");
            sb.append(buildQuestionJson(
                    "Question " + i,
                    new String[]{"OptA" + i, "OptB" + i, "OptC" + i, "OptD" + i},
                    i % 4
            ));
        }
        sb.append("]}");
        return sb.toString();
    }

    @Test
    public void parsesValidResponseAndShufflesSafely() throws Exception {
        String json = validFiveQuestionsJson();
        Map<String, String> expectedCorrectByText = new HashMap<>();
        for (int i = 0; i < 5; i++) {
            String[] opts = new String[]{"OptA" + i, "OptB" + i, "OptC" + i, "OptD" + i};
            expectedCorrectByText.put("Question " + i, opts[i % 4]);
        }

        List<Question> result = AiResponseParser.parse(json, "java", new Random(42));
        assertEquals(5, result.size());
        for (Question q : result) {
            String expectedCorrect = expectedCorrectByText.get(q.getText());
            assertEquals(expectedCorrect, q.getOptions().get(q.getCorrectIndex()));
        }
    }

    @Test
    public void stripsMarkdownFences() throws Exception {
        String fenced = "```json\n" + validFiveQuestionsJson() + "\n```";
        List<Question> result = AiResponseParser.parse(fenced, "java", new Random(1));
        assertEquals(5, result.size());
    }

    @Test
    public void dropsInvalidOptionsDuplicatesAndBadCorrectIndex() throws Exception {
        StringBuilder sb = new StringBuilder("{\"questions\":[");
        // 5 valid questions
        for (int i = 0; i < 5; i++) {
            sb.append(buildQuestionJson(
                    "Valid " + i,
                    new String[]{"A" + i, "B" + i, "C" + i, "D" + i},
                    0
            )).append(",");
        }
        // Invalid: only 3 options
        sb.append("{\"text\":\"TooFew\",\"options\":[\"A\",\"B\",\"C\"],\"correctIndex\":0,\"explanation\":\"Exp\"},");
        // Invalid: duplicate options
        sb.append(buildQuestionJson("DupOpts", new String[]{"Same", "Same", "C", "D"}, 0)).append(",");
        // Invalid: correctIndex out of range
        sb.append(buildQuestionJson("BadIdx", new String[]{"A", "B", "C", "D"}, 4));
        sb.append("]}");

        List<Question> result = AiResponseParser.parse(sb.toString(), "java", new Random(2));
        assertEquals(5, result.size());
        for (Question q : result) {
            assertTrue(q.getText().startsWith("Valid "));
        }
    }

    @Test
    public void failsWhenFewerThanFiveValidQuestionsRemain() {
        StringBuilder sb = new StringBuilder("{\"questions\":[");
        for (int i = 0; i < 4; i++) {
            if (i > 0) sb.append(",");
            sb.append(buildQuestionJson(
                    "Q" + i,
                    new String[]{"A" + i, "B" + i, "C" + i, "D" + i},
                    0
            ));
        }
        sb.append("]}");

        try {
            AiResponseParser.parse(sb.toString(), "java", new Random(3));
            fail("Expected ParseException when fewer than 5 valid questions remain");
        } catch (AiResponseParser.ParseException expected) {
            assertTrue(expected.getMessage().contains("Too few valid questions"));
        }
    }

    @Test
    public void mergesUniqueQuestionsAndRemovesNormalizedDuplicates() {
        List<String> opts = Arrays.asList("A", "B", "C", "D");
        Question q1 = new Question("1", "java", "  What   is Java? ", opts, 0, "Exp");
        Question q2 = new Question("2", "java", "What is JVM?", opts, 1, "Exp");
        Question dupQ1 = new Question("3", "java", "what is java?", opts, 2, "Exp");
        Question q3 = new Question("4", "java", "What is JDK?", opts, 3, "Exp");

        List<Question> merged = AiResponseParser.mergeUnique(
                Arrays.asList(q1, q2),
                Arrays.asList(dupQ1, q3)
        );

        assertEquals(3, merged.size());
        assertEquals("1", merged.get(0).getId());
        assertEquals("2", merged.get(1).getId());
        assertEquals("4", merged.get(2).getId());
    }
}
