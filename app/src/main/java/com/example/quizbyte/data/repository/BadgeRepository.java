package com.example.quizbyte.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import com.example.quizbyte.data.entity.Badge;
import com.example.quizbyte.data.entity.Score;
import com.example.quizbyte.util.BadgeRules;
import com.example.quizbyte.util.FirestoreActivityMapper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executor;

public class BadgeRepository {

    public interface EvaluateCallback {
        void onResult(List<String> newlyAwarded);
        void onError(String message);
    }

    private final ActivityCloudSource activityCloudSource;
    private final Executor mainExecutor;

    public BadgeRepository(Context context) {
        this(
                new FirestoreActivitySource(),
                new Handler(Looper.getMainLooper())::post
        );
    }

    public BadgeRepository(ActivityCloudSource activityCloudSource, Executor mainExecutor) {
        this.activityCloudSource = activityCloudSource;
        this.mainExecutor = mainExecutor;
    }

    public LiveData<List<Badge>> getBadgesForUser(String uid) {
        return new SnapshotLiveData<>(consumer ->
                activityCloudSource.listenBadges(uid, new ActivityCloudSource.FetchCallback() {
                    @Override
                    public void onSuccess(List<Map<String, Object>> items) {
                        List<Badge> list = new ArrayList<>();
                        if (items != null) {
                            for (Map<String, Object> raw : items) {
                                Badge parsed = FirestoreActivityMapper.badgeFromMap(raw);
                                if (parsed != null) {
                                    list.add(parsed);
                                }
                            }
                        }
                        Collections.sort(list,
                                (a, b) -> Long.compare(b.getEarnedAt(), a.getEarnedAt()));
                        consumer.onValue(list);
                    }

                    @Override
                    public void onError(String message) {
                    }
                }));
    }

    public void evaluateAndAward(String uid, EvaluateCallback callback) {
        if (uid == null || uid.trim().isEmpty()) {
            if (callback != null) {
                mainExecutor.execute(() -> callback.onResult(Collections.emptyList()));
            }
            return;
        }
        activityCloudSource.fetchScores(uid, new ActivityCloudSource.FetchCallback() {
            @Override
            public void onSuccess(List<Map<String, Object>> rawScores) {
                List<Score> scores = new ArrayList<>();
                if (rawScores != null) {
                    for (Map<String, Object> raw : rawScores) {
                        Score s = FirestoreActivityMapper.scoreFromMap(raw);
                        if (s != null) {
                            scores.add(s);
                        }
                    }
                }
                Collections.sort(scores, (a, b) -> Long.compare(b.getTakenAt(), a.getTakenAt()));

                activityCloudSource.fetchBadges(uid, new ActivityCloudSource.FetchCallback() {
                    @Override
                    public void onSuccess(List<Map<String, Object>> rawBadges) {
                        Set<String> existing = new HashSet<>();
                        if (rawBadges != null) {
                            for (Map<String, Object> raw : rawBadges) {
                                Badge b = FirestoreActivityMapper.badgeFromMap(raw);
                                if (b != null && b.getBadgeType() != null) {
                                    existing.add(b.getBadgeType());
                                }
                            }
                        }

                        List<String> earned = BadgeRules.evaluateEarnedBadges(scores);
                        List<String> newlyAwarded = new ArrayList<>();
                        Map<String, Map<String, Object>> toUpload = new HashMap<>();
                        long now = System.currentTimeMillis();

                        for (String badgeType : earned) {
                            if (!existing.contains(badgeType)) {
                                newlyAwarded.add(badgeType);
                                Badge badge = new Badge(badgeType, now);
                                toUpload.put(badgeType, FirestoreActivityMapper.badgeToMap(badge));
                            }
                        }

                        if (toUpload.isEmpty()) {
                            if (callback != null) {
                                mainExecutor.execute(() -> callback.onResult(newlyAwarded));
                            }
                            return;
                        }

                        activityCloudSource.saveAll(
                                uid,
                                Collections.emptyMap(),
                                Collections.emptyMap(),
                                toUpload,
                                new ActivityCloudSource.OperationCallback() {
                                    @Override
                                    public void onSuccess() {
                                        if (callback != null) {
                                            mainExecutor.execute(
                                                    () -> callback.onResult(newlyAwarded));
                                        }
                                    }

                                    @Override
                                    public void onError(String message) {
                                        if (callback != null) {
                                            mainExecutor.execute(() -> callback.onError(
                                                    message != null
                                                            ? message
                                                            : "Failed to save badges"));
                                        }
                                    }
                                });
                    }

                    @Override
                    public void onError(String message) {
                        if (callback != null) {
                            mainExecutor.execute(() -> callback.onError(
                                    message != null ? message : "Failed to evaluate badges"));
                        }
                    }
                });
            }

            @Override
            public void onError(String message) {
                if (callback != null) {
                    mainExecutor.execute(() -> callback.onError(
                            message != null ? message : "Failed to load scores for badges"));
                }
            }
        });
    }
}
