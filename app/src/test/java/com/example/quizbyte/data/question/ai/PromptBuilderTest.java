package com.example.quizbyte.data.question.ai;

import static org.junit.Assert.assertTrue;

import com.example.quizbyte.data.question.Difficulty;

import org.junit.Test;

public class PromptBuilderTest {

    @Test
    public void buildContainsSubjectDifficultyAndCount() {
        String prompt = PromptBuilder.build("Rust", Difficulty.HARD, 10);

        assertTrue(prompt.contains("Rust"));
        assertTrue(prompt.contains("HARD"));
        assertTrue(prompt.contains("10"));
    }
}
