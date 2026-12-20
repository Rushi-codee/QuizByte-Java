package com.example.quizbyte.data.question.ai;

import com.example.quizbyte.data.question.Difficulty;

public final class PromptBuilder {

    private PromptBuilder() {
    }

    public static String build(String subjectName, Difficulty difficulty, int count) {
        String safeSubject = (subjectName != null && !subjectName.trim().isEmpty())
                ? subjectName.trim()
                : "Programming";
        Difficulty safeDifficulty = difficulty != null ? difficulty : Difficulty.MEDIUM;

        return "Generate exactly " + count + " multiple-choice questions about " + safeSubject
                + " at " + safeDifficulty.name() + " difficulty level for students and programmers.\n"
                + "Difficulty guidance: " + difficultyGuidance(safeDifficulty) + "\n"
                + "Rules:\n"
                + "- Each question must have exactly 4 distinct options.\n"
                + "- Only one option is correct, with correctIndex from 0 to 3.\n"
                + "- Include a very short one-sentence explanation (max 20 words) for each question.\n"
                + "- Questions must be technically accurate with no duplicates and no \"all of the above\" options.\n"
                + "- Return ONLY a valid JSON object matching this exact schema:\n"
                + "{\"questions\":[{\"text\":\"...\",\"options\":[\"...\",\"...\",\"...\",\"...\"],\"correctIndex\":0,\"explanation\":\"...\"}]}";
    }

    private static String difficultyGuidance(Difficulty difficulty) {
        switch (difficulty) {
            case EASY:
                return "EASY = basic syntax and definitions.";
            case HARD:
                return "HARD = edge cases, internals, and tricky code output.";
            case MEDIUM:
            default:
                return "MEDIUM = applying concepts and reading short code.";
        }
    }
}
