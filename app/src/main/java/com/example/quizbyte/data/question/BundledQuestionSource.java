package com.example.quizbyte.data.question;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.example.quizbyte.data.AppDatabase;
import com.example.quizbyte.util.SessionManager;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class BundledQuestionSource implements QuestionSource {

    public static final String QUESTIONS_DIR = "questions";

    private final Context appContext;
    private final SeenQuestionStore seenStore;
    private final SessionManager sessionManager;
    private final Handler mainHandler;
    private final Random random;

    public BundledQuestionSource(Context context) {
        this.appContext = context.getApplicationContext();
        this.seenStore = new SeenQuestionStore(this.appContext);
        this.sessionManager = new SessionManager(this.appContext);
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.random = new Random();
    }

    @Override
    public void getQuestions(String subjectId,
                             Difficulty difficulty,
                             int count,
                             Callback callback) {
        Difficulty safeDifficulty = difficulty != null ? difficulty : Difficulty.MEDIUM;
        String assetPath = assetPathFor(subjectId, safeDifficulty);

        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                String jsonText = readAsset(assetPath);
                List<Question> pool = parseQuestionsJson(jsonText, subjectId);
                if (pool.isEmpty()) {
                    postError(callback, "No questions found for this subject and difficulty.");
                    return;
                }

                int userId = sessionManager.getUserId();
                Set<String> seenIds = seenStore.getSeenIds(userId, subjectId, safeDifficulty);
                SeenQuestionSelector.SelectionResult selection =
                        SeenQuestionSelector.select(pool, seenIds, count, random);

                seenStore.saveSeenIds(
                        userId, subjectId, safeDifficulty, selection.getUpdatedSeenIds());
                postSuccess(callback, selection.getSelected());
            } catch (IOException e) {
                postError(callback, "Questions are not available for this subject yet.");
            } catch (JSONException | IllegalArgumentException e) {
                postError(callback, "Question bank file is malformed: " + e.getMessage());
            }
        });
    }

    public static String assetPathFor(String subjectId, Difficulty difficulty) {
        return QUESTIONS_DIR + "/" + subjectId + "_" + difficulty.getFileSuffix() + ".json";
    }

    public static List<Question> parseQuestionsJson(String jsonText, String subjectId)
            throws JSONException {
        JSONObject root = new JSONObject(jsonText);
        JSONArray array = root.getJSONArray("questions");
        List<Question> result = new ArrayList<>(array.length());

        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.getJSONObject(i);
            String id = item.getString("id").trim();
            String text = item.getString("text").trim();
            JSONArray optionsArr = item.getJSONArray("options");
            if (optionsArr.length() != 4) {
                throw new IllegalArgumentException("Question " + id + " must have 4 options");
            }
            List<String> options = new ArrayList<>(4);
            for (int j = 0; j < 4; j++) {
                options.add(optionsArr.getString(j).trim());
            }
            int correctIndex = item.getInt("correctIndex");
            String explanation = item.getString("explanation").trim();
            result.add(new Question(id, subjectId, text, options, correctIndex, explanation));
        }
        return result;
    }

    private String readAsset(String assetPath) throws IOException {
        try (InputStream is = appContext.getAssets().open(assetPath);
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
