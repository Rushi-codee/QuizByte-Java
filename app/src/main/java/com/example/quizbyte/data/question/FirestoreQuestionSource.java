package com.example.quizbyte.data.question;

import android.os.Handler;
import android.os.Looper;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

public class FirestoreQuestionSource implements QuestionCloudSource {

    public static final String COLLECTION_QUESTION_BANK = "questionBank";
    public static final String FIELD_QUESTIONS = "questions";
    public static final long SERVER_TIMEOUT_MS = 8_000L;

    private final FirebaseFirestore firestore;
    private final Handler mainHandler;

    public FirestoreQuestionSource() {
        this(FirebaseFirestore.getInstance());
    }

    public FirestoreQuestionSource(FirebaseFirestore firestore) {
        this.firestore = firestore;
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public static String documentIdFor(String subjectId, Difficulty difficulty) {
        String safeSubject = subjectId != null ? subjectId.trim() : "";
        Difficulty safeDiff = difficulty != null ? difficulty : Difficulty.MEDIUM;
        return safeSubject + "_" + safeDiff.getFileSuffix();
    }

    @Override
    public void fetchPool(String subjectId,
                          Difficulty difficulty,
                          SourcePreference sourcePreference,
                          FetchCallback callback) {
        if (subjectId == null || subjectId.trim().isEmpty()) {
            mainHandler.post(() -> callback.onError("Missing subject id"));
            return;
        }
        String docId = documentIdFor(subjectId, difficulty);
        Source firestoreSource = sourcePreference == SourcePreference.CACHE
                ? Source.CACHE
                : Source.SERVER;

        final AtomicBoolean finished = new AtomicBoolean(false);
        final Runnable timeoutTask = () -> {
            if (finished.compareAndSet(false, true)) {
                callback.onError("Server fetch timed out");
            }
        };

        if (sourcePreference == SourcePreference.SERVER) {
            mainHandler.postDelayed(timeoutTask, SERVER_TIMEOUT_MS);
        }

        firestore.collection(COLLECTION_QUESTION_BANK)
                .document(docId)
                .get(firestoreSource)
                .addOnSuccessListener(snapshot -> {
                    mainHandler.removeCallbacks(timeoutTask);
                    if (!finished.compareAndSet(false, true)) {
                        return;
                    }
                    if (!snapshot.exists()) {
                        mainHandler.post(() -> callback.onError("Question pool not found"));
                        return;
                    }
                    List<Map<String, Object>> raw = extractQuestionsList(snapshot.get(FIELD_QUESTIONS));
                    mainHandler.post(() -> callback.onSuccess(raw));
                })
                .addOnFailureListener(e -> {
                    mainHandler.removeCallbacks(timeoutTask);
                    if (!finished.compareAndSet(false, true)) {
                        return;
                    }
                    mainHandler.post(() -> callback.onError("Failed to fetch question pool"));
                });
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> extractQuestionsList(Object rawField) {
        if (!(rawField instanceof List<?>)) {
            return new ArrayList<>();
        }
        List<?> list = (List<?>) rawField;
        List<Map<String, Object>> result = new ArrayList<>(list.size());
        for (Object item : list) {
            if (item instanceof Map<?, ?>) {
                result.add((Map<String, Object>) item);
            } else {
                result.add(null);
            }
        }
        return result;
    }
}
