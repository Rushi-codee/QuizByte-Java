package com.example.quizbyte.data.question;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class QuestionPoolValidator {

    public static final int MIN_USABLE_POOL_SIZE = 5;

    private QuestionPoolValidator() {
    }

    public static List<Question> parseAndValidate(List<Map<String, Object>> rawQuestions,
                                                  String subjectId) {
        if (rawQuestions == null || rawQuestions.isEmpty()) {
            return Collections.emptyList();
        }
        List<Question> valid = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();

        for (Map<String, Object> raw : rawQuestions) {
            Question parsed = parseSingle(raw, subjectId, seenIds);
            if (parsed != null) {
                seenIds.add(parsed.getId());
                valid.add(parsed);
            }
        }
        return Collections.unmodifiableList(valid);
    }

    public static boolean isUsable(List<Question> pool) {
        return pool != null && pool.size() >= MIN_USABLE_POOL_SIZE;
    }

    private static Question parseSingle(Map<String, Object> raw,
                                        String subjectId,
                                        Set<String> seenIds) {
        if (raw == null) {
            return null;
        }
        try {
            Object idObj = raw.get("id");
            Object textObj = raw.get("text");
            Object expObj = raw.get("explanation");
            Object optsObj = raw.get("options");
            Object idxObj = raw.get("correctIndex");

            if (!(idObj instanceof String)
                    || !(textObj instanceof String)
                    || !(expObj instanceof String)) {
                return null;
            }

            String id = ((String) idObj).trim();
            String text = ((String) textObj).trim();
            String explanation = ((String) expObj).trim();

            if (id.isEmpty() || text.isEmpty() || explanation.isEmpty()) {
                return null;
            }
            if (seenIds.contains(id)) {
                return null;
            }

            if (!(optsObj instanceof List<?>)) {
                return null;
            }
            List<?> rawOptions = (List<?>) optsObj;
            if (rawOptions.size() != 4) {
                return null;
            }

            List<String> options = new ArrayList<>(4);
            Set<String> distinctOptions = new HashSet<>();
            for (Object optObj : rawOptions) {
                if (!(optObj instanceof String)) {
                    return null;
                }
                String opt = ((String) optObj).trim();
                if (opt.isEmpty() || !distinctOptions.add(opt)) {
                    return null;
                }
                options.add(opt);
            }

            if (!(idxObj instanceof Number)) {
                return null;
            }
            double idxDouble = ((Number) idxObj).doubleValue();
            if (Double.isNaN(idxDouble) || Double.isInfinite(idxDouble)
                    || idxDouble != Math.floor(idxDouble)) {
                return null;
            }
            int correctIndex = (int) idxDouble;
            if (correctIndex < 0 || correctIndex > 3) {
                return null;
            }

            String safeSubject = subjectId != null ? subjectId : "";
            return new Question(id, safeSubject, text, options, correctIndex, explanation);
        } catch (Exception e) {
            return null;
        }
    }
}
