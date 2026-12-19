package com.example.quizbyte.data.question;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class Question {

    private final String id;
    private final String subject;
    private final String text;
    private final List<String> options;
    private final int correctIndex;
    private final String explanation;

    public Question(String id,
                    String subject,
                    String text,
                    List<String> options,
                    int correctIndex,
                    String explanation) {
        if (options == null || options.size() != 4) {
            throw new IllegalArgumentException("Question must have exactly 4 options");
        }
        if (correctIndex < 0 || correctIndex >= 4) {
            throw new IllegalArgumentException("correctIndex must be between 0 and 3");
        }
        this.id = id;
        this.subject = subject;
        this.text = text;
        this.options = Collections.unmodifiableList(new ArrayList<>(options));
        this.correctIndex = correctIndex;
        this.explanation = explanation;
    }

    public String getId() {
        return id;
    }

    public String getSubject() {
        return subject;
    }

    public String getText() {
        return text;
    }

    public List<String> getOptions() {
        return options;
    }

    public int getCorrectIndex() {
        return correctIndex;
    }

    public String getExplanation() {
        return explanation;
    }

    public Question withShuffledOptions(Random random) {
        List<Integer> indices = new ArrayList<>(4);
        for (int i = 0; i < 4; i++) {
            indices.add(i);
        }
        Collections.shuffle(indices, random);

        List<String> shuffledOptions = new ArrayList<>(4);
        int newCorrectIndex = 0;
        for (int newPos = 0; newPos < 4; newPos++) {
            int oldPos = indices.get(newPos);
            shuffledOptions.add(options.get(oldPos));
            if (oldPos == correctIndex) {
                newCorrectIndex = newPos;
            }
        }
        return new Question(id, subject, text, shuffledOptions, newCorrectIndex, explanation);
    }
}
