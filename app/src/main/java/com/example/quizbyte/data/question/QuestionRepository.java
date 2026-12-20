package com.example.quizbyte.data.question;

import android.content.Context;

public class QuestionRepository {

    private final QuestionSource questionSource;

    public QuestionRepository(Context context) {
        this(new CloudFirstQuestionSource(context));
    }

    public QuestionRepository(QuestionSource questionSource) {
        this.questionSource = questionSource;
    }

    public void getQuestions(String subjectId,
                             Difficulty difficulty,
                             int count,
                             QuestionSource.Callback callback) {
        questionSource.getQuestions(subjectId, difficulty, count, callback);
    }
}
