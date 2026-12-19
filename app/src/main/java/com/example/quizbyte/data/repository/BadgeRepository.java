package com.example.quizbyte.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import com.example.quizbyte.data.AppDatabase;
import com.example.quizbyte.data.dao.BadgeDao;
import com.example.quizbyte.data.dao.ScoreDao;
import com.example.quizbyte.data.entity.Badge;
import com.example.quizbyte.data.entity.Score;
import com.example.quizbyte.util.BadgeRules;

import java.util.ArrayList;
import java.util.List;

public class BadgeRepository {

    public interface EvaluateCallback {
        void onResult(List<String> newlyAwarded);
        void onError(String message);
    }

    private final BadgeDao badgeDao;
    private final ScoreDao scoreDao;
    private final Handler mainHandler;

    public BadgeRepository(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        this.badgeDao = db.badgeDao();
        this.scoreDao = db.scoreDao();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public BadgeRepository(BadgeDao badgeDao, ScoreDao scoreDao) {
        this.badgeDao = badgeDao;
        this.scoreDao = scoreDao;
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public LiveData<List<Badge>> getBadgesForUser(int userId) {
        return badgeDao.getBadgesForUser(userId);
    }

    public void evaluateAndAward(int userId, EvaluateCallback callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                List<Score> scores = scoreDao.getScoresForUserSync(userId);
                List<String> earned = BadgeRules.evaluateEarnedBadges(scores);
                List<String> newlyAwarded = new ArrayList<>();
                long now = System.currentTimeMillis();

                for (String badgeType : earned) {
                    if (!badgeDao.hasBadge(userId, badgeType)) {
                        long insertedId = badgeDao.insert(new Badge(userId, badgeType, now));
                        if (insertedId > 0) {
                            newlyAwarded.add(badgeType);
                        }
                    }
                }

                if (callback != null) {
                    mainHandler.post(() -> callback.onResult(newlyAwarded));
                }
            } catch (Exception e) {
                if (callback != null) {
                    mainHandler.post(() -> callback.onError(
                            e.getMessage() != null ? e.getMessage() : "Failed to evaluate badges"));
                }
            }
        });
    }
}
