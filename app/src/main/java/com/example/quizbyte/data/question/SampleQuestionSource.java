package com.example.quizbyte.data.question;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.example.quizbyte.data.AppDatabase;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class SampleQuestionSource implements QuestionSource {

    private static final String QUESTIONS_ASSET = "questions.json";

    private final Context appContext;
    private final Handler mainHandler;
    private final Random random;

    public SampleQuestionSource(Context context) {
        this.appContext = context.getApplicationContext();
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.random = new Random();
    }

    @Override
    public void getQuestions(String subjectId, int count, Callback callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                String jsonText = readAsset(QUESTIONS_ASSET);
                JSONObject root = new JSONObject(jsonText);
                JSONObject subjectsObj = root.optJSONObject("subjects");
                if (subjectsObj == null) {
                    postError(callback, "Questions file is malformed: missing 'subjects'.");
                    return;
                }

                JSONArray subjectArray = subjectsObj.optJSONArray(subjectId);
                if (subjectArray == null || subjectArray.length() == 0) {
                    postError(callback, "No questions found for subject: " + subjectId);
                    return;
                }

                List<Question> parsed = new ArrayList<>(subjectArray.length());
                for (int i = 0; i < subjectArray.length(); i++) {
                    JSONObject item = subjectArray.getJSONObject(i);
                    String text = item.getString("text");
                    JSONArray optionsArr = item.getJSONArray("options");
                    if (optionsArr.length() != 4) {
                        postError(callback, "Question " + i + " does not have 4 options.");
                        return;
                    }
                    List<String> options = new ArrayList<>(4);
                    for (int j = 0; j < 4; j++) {
                        options.add(optionsArr.getString(j));
                    }
                    int correctIndex = item.getInt("correctIndex");
                    String explanation = item.getString("explanation");
                    String id = subjectId + "_" + i;

                    Question question = new Question(
                            id, subjectId, text, options, correctIndex, explanation);
                    parsed.add(question.withShuffledOptions(random));
                }

                Collections.shuffle(parsed, random);
                int limit = Math.min(Math.max(count, 0), parsed.size());
                List<Question> result = new ArrayList<>(parsed.subList(0, limit));
                postSuccess(callback, result);
            } catch (IOException e) {
                postError(callback, "Could not load questions file: " + e.getMessage());
            } catch (JSONException | IllegalArgumentException e) {
                postError(callback, "Questions file is malformed: " + e.getMessage());
            }
        });
    }

    private String readAsset(String assetName) throws IOException {
        try (InputStream is = appContext.getAssets().open(assetName);
             ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            byte[] chunk = new byte[4096];
            int read;
            while ((read = is.read(chunk)) != -1) {
                buffer.write(chunk, 0, read);
            }
            return buffer.toString(StandardCharsets.UTF_8.name());
        }
    }

    private void postSuccess(Callback callback, List<Question> questions) {
        mainHandler.post(() -> callback.onSuccess(questions));
    }

    private void postError(Callback callback, String message) {
        mainHandler.post(() -> callback.onError(message));
    }
}
