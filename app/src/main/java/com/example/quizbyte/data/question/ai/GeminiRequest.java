package com.example.quizbyte.data.question.ai;

import java.util.Collections;
import java.util.List;

public class GeminiRequest {

    public final List<Content> contents;
    public final GenerationConfig generationConfig;

    public GeminiRequest(String promptText) {
        this.contents = Collections.singletonList(
                new Content("user", Collections.singletonList(new Part(promptText)))
        );
        this.generationConfig = new GenerationConfig("application/json");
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

        public GenerationConfig(String responseMimeType) {
            this.responseMimeType = responseMimeType;
        }
    }
}
