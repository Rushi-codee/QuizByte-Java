package com.example.quizbyte.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.example.quizbyte.data.AppDatabase;
import com.example.quizbyte.data.dao.BadgeDao;
import com.example.quizbyte.data.dao.CertificateDao;
import com.example.quizbyte.data.dao.ScoreDao;
import com.example.quizbyte.data.entity.Badge;
import com.example.quizbyte.data.entity.Certificate;
import com.example.quizbyte.data.entity.Score;
import com.example.quizbyte.util.ActivityMerger;

import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

public class ActivitySyncManager {

    public interface SyncCallback {
        void onComplete(boolean hadError);
    }

    private static volatile ActivitySyncManager instance;

    private final ScoreDao scoreDao;
    private final CertificateDao certificateDao;
    private final BadgeDao badgeDao;
    private final AuthService authService;
    private final ActivityCloudSource cloudSource;
    private final Executor ioExecutor;
    private final Executor mainExecutor;

    private int syncedUserId = -1;
    private boolean syncInProgress = false;
    private boolean shownOfflineNoticeThisSession = false;

    private ActivitySyncManager(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        this.scoreDao = db.scoreDao();
        this.certificateDao = db.certificateDao();
        this.badgeDao = db.badgeDao();
        this.authService = new FirebaseAuthService();
        this.cloudSource = new FirestoreActivitySource();
        this.ioExecutor = AppDatabase.databaseWriteExecutor;
        this.mainExecutor = new Handler(Looper.getMainLooper())::post;
    }

    public ActivitySyncManager(ScoreDao scoreDao,
                               CertificateDao certificateDao,
                               BadgeDao badgeDao,
                               AuthService authService,
                               ActivityCloudSource cloudSource,
                               Executor ioExecutor,
                               Executor mainExecutor) {
        this.scoreDao = scoreDao;
        this.certificateDao = certificateDao;
        this.badgeDao = badgeDao;
        this.authService = authService;
        this.cloudSource = cloudSource;
        this.ioExecutor = ioExecutor;
        this.mainExecutor = mainExecutor;
    }

    public static ActivitySyncManager getInstance(Context context) {
        if (instance == null) {
            synchronized (ActivitySyncManager.class) {
                if (instance == null) {
                    instance = new ActivitySyncManager(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    public synchronized void resetSession() {
        syncedUserId = -1;
        syncInProgress = false;
        shownOfflineNoticeThisSession = false;
    }

    public synchronized boolean shouldShowOfflineNoticeOnce() {
        if (shownOfflineNoticeThisSession) {
            return false;
        }
        shownOfflineNoticeThisSession = true;
        return true;
    }

    public void syncOncePerSession(int localUserId, SyncCallback callback) {
        String uid;
        synchronized (this) {
            if (localUserId <= 0 || syncInProgress || syncedUserId == localUserId) {
                return;
            }
            uid = authService.getCurrentUserUid();
            if (uid == null || uid.trim().isEmpty()) {
                return;
            }
            syncInProgress = true;
        }

        cloudSource.fetchScores(uid, new ActivityCloudSource.FetchCallback() {
            @Override
            public void onSuccess(List<Map<String, Object>> cloudScores) {
                cloudSource.fetchCertificates(uid, new ActivityCloudSource.FetchCallback() {
                    @Override
                    public void onSuccess(List<Map<String, Object>> cloudCerts) {
                        cloudSource.fetchBadges(uid, new ActivityCloudSource.FetchCallback() {
                            @Override
                            public void onSuccess(List<Map<String, Object>> cloudBadges) {
                                performMerge(localUserId, uid, cloudScores, cloudCerts,
                                        cloudBadges, callback);
                            }

                            @Override
                            public void onError(String message) {
                                finishWithError(callback);
                            }
                        });
                    }

                    @Override
                    public void onError(String message) {
                        finishWithError(callback);
                    }
                });
            }

            @Override
            public void onError(String message) {
                finishWithError(callback);
            }
        });
    }

    private void performMerge(int localUserId,
                              String uid,
                              List<Map<String, Object>> cloudScores,
                              List<Map<String, Object>> cloudCerts,
                              List<Map<String, Object>> cloudBadges,
                              SyncCallback callback) {
        ioExecutor.execute(() -> {
            try {
                List<Score> localScores = scoreDao.getScoresForUserSync(localUserId);
                List<Certificate> localCerts =
                        certificateDao.getCertificatesForUserSync(localUserId);
                List<Badge> localBadges = badgeDao.getBadgesForUserSync(localUserId);

                ActivityMerger.MergeResult result = ActivityMerger.merge(
                        localUserId,
                        localScores, cloudScores,
                        localCerts, cloudCerts,
                        localBadges, cloudBadges);

                for (Score s : result.scoresToInsertLocal) {
                    scoreDao.insert(s);
                }
                for (Certificate c : result.certificatesToInsertLocal) {
                    certificateDao.insert(c);
                }
                for (Badge b : result.badgesToInsertLocal) {
                    badgeDao.insert(b);
                }

                if (result.hasCloudUploads()) {
                    cloudSource.saveAll(
                            uid,
                            result.scoresToUploadCloud,
                            result.certificatesToUploadCloud,
                            result.badgesToUploadCloud,
                            new ActivityCloudSource.OperationCallback() {
                                @Override
                                public void onSuccess() {
                                    finishSuccess(localUserId, callback);
                                }

                                @Override
                                public void onError(String message) {
                                    finishWithError(callback);
                                }
                            });
                } else {
                    finishSuccess(localUserId, callback);
                }
            } catch (Exception e) {
                finishWithError(callback);
            }
        });
    }

    private void finishSuccess(int localUserId, SyncCallback callback) {
        synchronized (this) {
            syncedUserId = localUserId;
            syncInProgress = false;
        }
        if (callback != null) {
            mainExecutor.execute(() -> callback.onComplete(false));
        }
    }

    private void finishWithError(SyncCallback callback) {
        synchronized (this) {
            syncInProgress = false;
        }
        if (callback != null) {
            mainExecutor.execute(() -> callback.onComplete(true));
        }
    }
}
