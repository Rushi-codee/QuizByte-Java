package com.example.quizbyte.data.question.ai;

import com.example.quizbyte.data.question.Question;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

public final class AiResponseParser {

    public static final int MIN_VALID_QUESTIONS = 5;

    public static class ParseException extends Exception {
        public ParseException(String message) {
            super(message);
        }

        public ParseException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    private AiResponseParser() {
    }

    public static List<Question> parse(String rawText, String subjectId, Random random)
            throws ParseException {
        return parse(rawText, subjectId, MIN_VALID_QUESTIONS, random);
    }

    public static List<Question> parse(String rawText,
                                       String subjectId,
                                       int minValidQuestions,
                                       Random random) throws ParseException {
        if (rawText == null || rawText.trim().isEmpty()) {
            throw new ParseException("Empty AI response");
        }

        String cleaned = stripMarkdownFences(rawText.trim());
        JSONObject root;
        try {
            root = new JSONObject(cleaned);
        } catch (JSONException e) {
            throw new ParseException("Malformed JSON in AI response", e);
        }

        JSONArray questionsArray = root.optJSONArray("questions");
        if (questionsArray == null) {
            throw new ParseException("Missing 'questions' array in AI response");
        }

        List<Question> validQuestions = new ArrayList<>();
        Random rng = random != null ? random : new Random();
        String safeSubjectId = subjectId != null ? subjectId : "unknown";

        for (int i = 0; i < questionsArray.length(); i++) {
            JSONObject item = questionsArray.optJSONObject(i);
            if (item == null) {
                continue;
            }
            Question validated = validateAndBuild(item, safeSubjectId, safeSubjectId + "_" + i);
            if (validated != null) {
                validQuestions.add(validated.withShuffledOptions(rng));
            }
        }

        if (validQuestions.size() < minValidQuestions) {
            throw new ParseException("Too few valid questions returned ("
                    + validQuestions.size() + " < " + minValidQuestions + ")");
        }

        Collections.shuffle(validQuestions, rng);
        return validQuestions;
    }

    public static List<Question> mergeUnique(List<Question> existing, List<Question> incoming) {
        List<Question> merged = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        if (existing != null) {
            for (Question q : existing) {
                if (q != null && seen.add(normalizeQuestionText(q.getText()))) {
                    merged.add(q);
                }
            }
        }
        if (incoming != null) {
            for (Question q : incoming) {
                if (q != null && seen.add(normalizeQuestionText(q.getText()))) {
                    merged.add(q);
                }
            }
        }
        return merged;
    }

    public static String normalizeQuestionText(String text) {
        if (text == null) {
            return "";
        }
        return text.trim().toLowerCase(Locale.US).replaceAll("\\s+", " ");
    }

    private static Question validateAndBuild(JSONObject item, String subjectId, String id) {
        String text = item.optString("text", "").trim();
        String explanation = item.optString("explanation", "").trim();
        if (text.isEmpty() || explanation.isEmpty()) {
            return null;
        }

        if (!item.has("correctIndex") || item.isNull("correctIndex")) {
            return null;
        }
        int correctIndex = item.optInt("correctIndex", -1);
        if (correctIndex < 0 || correctIndex > 3) {
            return null;
        }

        JSONArray optionsArray = item.optJSONArray("options");
        if (optionsArray == null || optionsArray.length() != 4) {
            return null;
        }

        List<String> options = new ArrayList<>(4);
        Set<String> uniqueCheck = new HashSet<>(4);
        for (int j = 0; j < 4; j++) {
            String opt = optionsArray.optString(j, "").trim();
            if (opt.isEmpty() || !uniqueCheck.add(opt)) {
                return null;
            }
            options.add(opt);
        }

        return new Question(id, subjectId, text, options, correctIndex, explanation);
    }

    static String stripMarkdownFences(String text) {
        String trimmed = text.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            if (firstNewline != -1) {
                trimmed = trimmed.substring(firstNewline + 1);
            } else {
                trimmed = trimmed.substring(3);
            }
            int lastFence = trimmed.lastIndexOf("```");
            if (lastFence != -1) {
                trimmed = trimmed.substring(0, lastFence);
            }
        }
        return trimmed.trim();
    }
}
