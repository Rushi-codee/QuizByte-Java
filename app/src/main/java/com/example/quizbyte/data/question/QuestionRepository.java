package com.example.quizbyte.data.question;

import android.content.Context;

public class QuestionRepository {

    private final QuestionSource questionSource;

    public QuestionRepository(Context context) {
        this(new SampleQuestionSource(context));
    }

    public QuestionRepository(QuestionSource questionSource) {
        this.questionSource = questionSource;
    }

    public void getQuestions(String subjectId, int count, QuestionSource.Callback callback) {
        questionSource.getQuestions(subjectId, count, callback);
    }
}
