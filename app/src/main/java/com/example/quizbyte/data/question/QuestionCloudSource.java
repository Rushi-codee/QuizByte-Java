package com.example.quizbyte.data.question;

import java.util.List;
import java.util.Map;

public interface QuestionCloudSource {

    enum SourcePreference {
        SERVER,
        CACHE
    }

    interface FetchCallback {
        void onSuccess(List<Map<String, Object>> rawQuestions);
        void onError(String message);
    }

    void fetchPool(String subjectId,
                   Difficulty difficulty,
                   SourcePreference sourcePreference,
                   FetchCallback callback);
}
