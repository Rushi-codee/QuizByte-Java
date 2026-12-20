package com.example.quizbyte.data.question.ai;

import java.util.List;

public class GeminiResponse {

    public List<Candidate> candidates;

    public static class Candidate {
        public Content content;
    }

    public static class Content {
        public List<Part> parts;
    }

    public static class Part {
        public String text;
    }

    public String extractFirstText() {
        if (candidates == null || candidates.isEmpty()) {
            return null;
        }
        Candidate first = candidates.get(0);
        if (first == null || first.content == null || first.content.parts == null
                || first.content.parts.isEmpty()) {
            return null;
        }
        Part part = first.content.parts.get(0);
        return part != null ? part.text : null;
    }
}
