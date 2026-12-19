package com.example.quizbyte.data.question;

import java.util.List;

public interface QuestionSource {

    interface Callback {
        void onSuccess(List<Question> questions);
        void onError(String message);
    }

    void getQuestions(String subjectId, int count, Callback callback);
}
