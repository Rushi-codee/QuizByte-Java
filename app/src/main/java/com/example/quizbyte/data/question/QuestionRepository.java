package com.example.quizbyte.data.question;

import com.example.quizbyte.data.question.ai.AiQuestionSource;

public class QuestionRepository {

    private final QuestionSource questionSource;

    public QuestionRepository() {
        this(new AiQuestionSource());
    }

    public QuestionRepository(QuestionSource questionSource) {
        this.questionSource = questionSource;
    }

    public void getQuestions(String subjectId,
                             String subjectName,
                             Difficulty difficulty,
                             int count,
                             QuestionSource.Callback callback) {
        questionSource.getQuestions(subjectId, subjectName, difficulty, count, callback);
    }

    public void cancelAll() {
        questionSource.cancelAll();
    }
}
