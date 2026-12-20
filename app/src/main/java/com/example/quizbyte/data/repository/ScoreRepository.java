package com.example.quizbyte.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import com.example.quizbyte.data.AppDatabase;
import com.example.quizbyte.data.dao.ScoreDao;
import com.example.quizbyte.data.entity.Score;
import com.example.quizbyte.util.FirestoreActivityMapper;

import java.util.List;
import java.util.concurrent.Executor;

public class ScoreRepository {

    public interface SaveCallback {
        void onSuccess(long scoreId);
        void onError(String message);
    }

    private final ScoreDao scoreDao;
    private final AuthService authService;
    private final ActivityCloudSource activityCloudSource;
    private final Executor ioExecutor;
    private final Executor mainExecutor;

    public ScoreRepository(Context context) {
        this(
                AppDatabase.getInstance(context).scoreDao(),
                new FirebaseAuthService(),
                new FirestoreActivitySource(),
                AppDatabase.databaseWriteExecutor,
                new Handler(Looper.getMainLooper())::post
        );
    }

    public ScoreRepository(ScoreDao scoreDao) {
        this(scoreDao, null, null,
                AppDatabase.databaseWriteExecutor,
                new Handler(Looper.getMainLooper())::post);
    }

    public ScoreRepository(ScoreDao scoreDao,
                           AuthService authService,
                           ActivityCloudSource activityCloudSource,
                           Executor ioExecutor,
                           Executor mainExecutor) {
        this.scoreDao = scoreDao;
        this.authService = authService;
        this.activityCloudSource = activityCloudSource;
        this.ioExecutor = ioExecutor;
        this.mainExecutor = mainExecutor;
    }

    public void saveScore(int userId, String subject, int correct, int total, SaveCallback callback) {
        saveScore(userId, subject, null, correct, total, callback);
    }

    public void saveScore(int userId, String subject, String difficulty, int correct, int total,
                          SaveCallback callback) {
        double percentage = total > 0 ? (correct * 100.0) / total : 0.0;
        Score score = new Score(
                userId,
                subject,
                correct,
                total,
                percentage,
                System.currentTimeMillis(),
                difficulty
        );

        ioExecutor.execute(() -> {
            try {
                long id = scoreDao.insert(score);
                String uid = authService != null ? authService.getCurrentUserUid() : null;
                if (uid != null && activityCloudSource != null) {
                    activityCloudSource.saveScore(
                            uid,
                            FirestoreActivityMapper.scoreDocId(score),
                            FirestoreActivityMapper.scoreToMap(score),
                            new ActivityCloudSource.OperationCallback() {
                                @Override
                                public void onSuccess() {
                                }

                                @Override
                                public void onError(String message) {
                                }
                            });
                }
                if (callback != null) {
                    mainExecutor.execute(() -> callback.onSuccess(id));
                }
            } catch (Exception e) {
                if (callback != null) {
                    mainExecutor.execute(() -> callback.onError(
                            e.getMessage() != null ? e.getMessage() : "Failed to save score"));
                }
            }
        });
    }

    public LiveData<List<Score>> getScoresForUser(int userId) {
        return scoreDao.getScoresForUser(userId);
    }

    public LiveData<Double> getAveragePercentage(int userId) {
        return Transformations.map(scoreDao.getScoresForUser(userId), scores -> {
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

    public LiveData<Integer> getTotalQuizzes(int userId) {
        return Transformations.map(scoreDao.getScoresForUser(userId),
                scores -> scores == null ? 0 : scores.size());
    }

    public LiveData<Double> getBestScoreForSubject(int userId, String subject) {
        return Transformations.map(scoreDao.getScoresForUser(userId), scores -> {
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

    public LiveData<Score> getBestScoreOverall(int userId) {
        return Transformations.map(scoreDao.getScoresForUser(userId), scores -> {
            if (scores == null || scores.isEmpty()) {
                return null;
            }
            Score best = scores.get(0);
            for (int i = 1; i < scores.size(); i++) {
                Score candidate = scores.get(i);
                if (candidate.getPercentage() > best.getPercentage()) {
                    best = candidate;
                }
            }
            return best;
        });
    }
}
