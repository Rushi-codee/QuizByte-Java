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
import com.example.quizbyte.util.FirestoreActivityMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;

public class BadgeRepository {

    public interface EvaluateCallback {
        void onResult(List<String> newlyAwarded);
        void onError(String message);
    }

    private final BadgeDao badgeDao;
    private final ScoreDao scoreDao;
    private final AuthService authService;
    private final ActivityCloudSource activityCloudSource;
    private final Executor ioExecutor;
    private final Executor mainExecutor;

    public BadgeRepository(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        this.badgeDao = db.badgeDao();
        this.scoreDao = db.scoreDao();
        this.authService = new FirebaseAuthService();
        this.activityCloudSource = new FirestoreActivitySource();
        this.ioExecutor = AppDatabase.databaseWriteExecutor;
        this.mainExecutor = new Handler(Looper.getMainLooper())::post;
    }

    public BadgeRepository(BadgeDao badgeDao, ScoreDao scoreDao) {
        this(badgeDao, scoreDao, null, null,
                AppDatabase.databaseWriteExecutor,
                new Handler(Looper.getMainLooper())::post);
    }

    public BadgeRepository(BadgeDao badgeDao,
                           ScoreDao scoreDao,
                           AuthService authService,
                           ActivityCloudSource activityCloudSource,
                           Executor ioExecutor,
                           Executor mainExecutor) {
        this.badgeDao = badgeDao;
        this.scoreDao = scoreDao;
        this.authService = authService;
        this.activityCloudSource = activityCloudSource;
        this.ioExecutor = ioExecutor;
        this.mainExecutor = mainExecutor;
    }

    public LiveData<List<Badge>> getBadgesForUser(int userId) {
        return badgeDao.getBadgesForUser(userId);
    }

    public void evaluateAndAward(int userId, EvaluateCallback callback) {
        ioExecutor.execute(() -> {
            try {
                List<Score> scores = scoreDao.getScoresForUserSync(userId);
                List<String> earned = BadgeRules.evaluateEarnedBadges(scores);
                List<String> newlyAwarded = new ArrayList<>();
                long now = System.currentTimeMillis();
                String uid = authService != null ? authService.getCurrentUserUid() : null;

                for (String badgeType : earned) {
                    if (!badgeDao.hasBadge(userId, badgeType)) {
                        Badge badge = new Badge(userId, badgeType, now);
                        long insertedId = badgeDao.insert(badge);
                        if (insertedId > 0) {
                            newlyAwarded.add(badgeType);
                            if (uid != null && activityCloudSource != null) {
                                activityCloudSource.saveBadge(
                                        uid,
                                        badgeType,
                                        FirestoreActivityMapper.badgeToMap(badge),
                                        new ActivityCloudSource.OperationCallback() {
                                            @Override
                                            public void onSuccess() {
                                            }

                                            @Override
                                            public void onError(String message) {
                                            }
                                        });
                            }
                        }
                    }
                }

                if (callback != null) {
                    mainExecutor.execute(() -> callback.onResult(newlyAwarded));
                }
            } catch (Exception e) {
                if (callback != null) {
                    mainExecutor.execute(() -> callback.onError(
                            e.getMessage() != null ? e.getMessage() : "Failed to evaluate badges"));
                }
            }
        });
    }
}
