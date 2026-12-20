package com.example.quizbyte.data.question.ai;

import java.util.Collections;
import java.util.List;

public class GeminiRequest {

    public final List<Content> contents;
    public final GenerationConfig generationConfig;

    public GeminiRequest(String promptText, int maxOutputTokens, String modelName) {
        this.contents = Collections.singletonList(
                new Content("user", Collections.singletonList(new Part(promptText)))
        );
        this.generationConfig = new GenerationConfig(
                "application/json",
                maxOutputTokens,
                ThinkingConfig.forModel(modelName)
        );
    }

    public static class Content {
        public final String role;
        public final List<Part> parts;

        public Content(String role, List<Part> parts) {
            this.role = role;
            this.parts = parts;
        }
    }

    public static class Part {
        public final String text;

        public Part(String text) {
            this.text = text;
        }
    }

    public static class GenerationConfig {
        public final String responseMimeType;
        public final int maxOutputTokens;
        public final ThinkingConfig thinkingConfig;

        public GenerationConfig(String responseMimeType,
                                int maxOutputTokens,
                                ThinkingConfig thinkingConfig) {
            this.responseMimeType = responseMimeType;
            this.maxOutputTokens = maxOutputTokens;
            this.thinkingConfig = thinkingConfig;
        }
    }

    public static class ThinkingConfig {
        public final Integer thinkingBudget;
        public final String thinkingLevel;

        private ThinkingConfig(Integer thinkingBudget, String thinkingLevel) {
            this.thinkingBudget = thinkingBudget;
            this.thinkingLevel = thinkingLevel;
        }

        public static ThinkingConfig forModel(String modelName) {
            if (modelName == null) {
                return null;
            }
            if (modelName.startsWith("gemini-3")) {
                return new ThinkingConfig(null, "MINIMAL");
            }
            if (modelName.startsWith("gemini-2.5")) {
                return new ThinkingConfig(0, null);
            }
            return null;
        }
    }
}
