package com.example.quizbyte.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import com.example.quizbyte.data.AppDatabase;
import com.example.quizbyte.data.dao.ScoreDao;
import com.example.quizbyte.data.entity.Score;

import java.util.List;

public class ScoreRepository {

    public interface SaveCallback {
        void onSuccess(long scoreId);
        void onError(String message);
    }

    private final ScoreDao scoreDao;
    private final Handler mainHandler;

    public ScoreRepository(Context context) {
        this(AppDatabase.getInstance(context).scoreDao());
    }

    public ScoreRepository(ScoreDao scoreDao) {
        this.scoreDao = scoreDao;
        this.mainHandler = new Handler(Looper.getMainLooper());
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

        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                long id = scoreDao.insert(score);
                if (callback != null) {
                    mainHandler.post(() -> callback.onSuccess(id));
                }
            } catch (Exception e) {
                if (callback != null) {
                    mainHandler.post(() -> callback.onError(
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
