package com.example.quizbyte.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import com.example.quizbyte.data.entity.Score;
import com.example.quizbyte.util.FirestoreActivityMapper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

public class ScoreRepository {

    public interface SaveCallback {
        void onSuccess(String scoreId);
        void onError(String message);
    }

    private final ActivityCloudSource activityCloudSource;
    private final Executor mainExecutor;

    public ScoreRepository(Context context) {
        this(
                new FirestoreActivitySource(),
                new Handler(Looper.getMainLooper())::post
        );
    }

    public ScoreRepository(ActivityCloudSource activityCloudSource, Executor mainExecutor) {
        this.activityCloudSource = activityCloudSource;
        this.mainExecutor = mainExecutor;
    }

    public void saveScore(String uid,
                          String subject,
                          String difficulty,
                          int correct,
                          int total,
                          SaveCallback callback) {
        if (uid == null || uid.trim().isEmpty()) {
            if (callback != null) {
                mainExecutor.execute(() -> callback.onError("User not signed in"));
            }
            return;
        }
        double percentage = total > 0 ? (correct * 100.0) / total : 0.0;
        Score score = new Score(
                subject,
                correct,
                total,
                percentage,
                System.currentTimeMillis(),
                difficulty
        );
        String docId = FirestoreActivityMapper.scoreDocId(score);
        score.setId(docId);

        activityCloudSource.saveScore(
                uid,
                docId,
                FirestoreActivityMapper.scoreToMap(score),
                new ActivityCloudSource.OperationCallback() {
                    @Override
                    public void onSuccess() {
                        if (callback != null) {
                            mainExecutor.execute(() -> callback.onSuccess(docId));
                        }
                    }

                    @Override
                    public void onError(String message) {
                        if (callback != null) {
                            mainExecutor.execute(() -> callback.onError(
                                    message != null ? message : "Failed to save score"));
                        }
                    }
                });
    }

    public LiveData<List<Score>> getScoresForUser(String uid) {
        return new SnapshotLiveData<>(consumer ->
                activityCloudSource.listenScores(uid, new ActivityCloudSource.FetchCallback() {
                    @Override
                    public void onSuccess(List<Map<String, Object>> items) {
                        List<Score> list = new ArrayList<>();
                        if (items != null) {
                            for (Map<String, Object> raw : items) {
                                Score parsed = FirestoreActivityMapper.scoreFromMap(raw);
                                if (parsed != null) {
                                    list.add(parsed);
                                }
                            }
                        }
                        Collections.sort(list,
                                (a, b) -> Long.compare(b.getTakenAt(), a.getTakenAt()));
                        consumer.onValue(list);
                    }

                    @Override
                    public void onError(String message) {
                    }
                }));
    }

    public LiveData<Double> getAveragePercentage(String uid) {
        return Transformations.map(getScoresForUser(uid), scores -> {
            if (scores == null || scores.isEmpty()) {
                return 0.0;
            }
            double sum = 0.0;
            for (Score s : scores) {
                sum += s.getPercentage();
            }
            return sum / scores.size();
        });
    }

    public LiveData<Integer> getTotalQuizzes(String uid) {
        return Transformations.map(getScoresForUser(uid),
                scores -> scores == null ? 0 : scores.size());
    }

    public LiveData<Double> getBestScoreForSubject(String uid, String subject) {
        return Transformations.map(getScoresForUser(uid), scores -> {
            if (scores == null || scores.isEmpty() || subject == null) {
                return 0.0;
            }
            double best = 0.0;
            for (Score s : scores) {
                if (subject.equals(s.getSubject()) && s.getPercentage() > best) {
                    best = s.getPercentage();
                }
            }
            return best;
        });
    }

    public LiveData<Score> getBestScoreOverall(String uid) {
        return Transformations.map(getScoresForUser(uid), scores -> {
            if (scores == null || scores.isEmpty()) {
                return null;
            }
            Score best = scores.get(0);
            for (Score s : scores) {
                if (s.getPercentage() > best.getPercentage()) {
                    best = s;
                }
            }
            return best;
        });
    }
}
