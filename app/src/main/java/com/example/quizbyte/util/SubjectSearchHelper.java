package com.example.quizbyte.util;

import com.example.quizbyte.data.question.Subject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class SubjectSearchHelper {

    private SubjectSearchHelper() {
    }

    public static List<Subject> filterSubjects(List<Subject> subjects, String query) {
        if (subjects == null || subjects.isEmpty()) {
            return Collections.emptyList();
        }
        String trimmed = query == null ? "" : query.trim().toLowerCase(Locale.US);
        if (trimmed.isEmpty()) {
            return new ArrayList<>(subjects);
        }
        List<Subject> filtered = new ArrayList<>();
        for (Subject subject : subjects) {
            String name = subject.getDisplayName() != null
                    ? subject.getDisplayName().toLowerCase(Locale.US)
                    : "";
            String desc = subject.getDescription() != null
                    ? subject.getDescription().toLowerCase(Locale.US)
                    : "";
            if (name.contains(trimmed) || desc.contains(trimmed)) {
                filtered.add(subject);
            }
        }
        return filtered;
    }

    public static String formatBestScoreLabel(Double bestPercentage) {
        if (bestPercentage == null) {
            return "Not Attempted";
        }
        return "Best: " + Math.round(bestPercentage) + "%";
    }
}
