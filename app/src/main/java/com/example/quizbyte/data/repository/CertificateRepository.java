package com.example.quizbyte.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import com.example.quizbyte.data.AppDatabase;
import com.example.quizbyte.data.dao.CertificateDao;
import com.example.quizbyte.data.entity.Certificate;
import com.example.quizbyte.util.CertificateRules;
import com.example.quizbyte.util.FirestoreActivityMapper;

import java.util.List;
import java.util.concurrent.Executor;

public class CertificateRepository {

    public interface IssueCallback {
        void onResult(Certificate certificate);
        void onError(String message);
    }

    private final CertificateDao certificateDao;
    private final AuthService authService;
    private final ActivityCloudSource activityCloudSource;
    private final Executor ioExecutor;
    private final Executor mainExecutor;

    public CertificateRepository(Context context) {
        this(
                AppDatabase.getInstance(context).certificateDao(),
                new FirebaseAuthService(),
                new FirestoreActivitySource(),
                AppDatabase.databaseWriteExecutor,
                new Handler(Looper.getMainLooper())::post
        );
    }

    public CertificateRepository(CertificateDao certificateDao) {
        this(certificateDao, null, null,
                AppDatabase.databaseWriteExecutor,
                new Handler(Looper.getMainLooper())::post);
    }

    public CertificateRepository(CertificateDao certificateDao,
                                 AuthService authService,
                                 ActivityCloudSource activityCloudSource,
                                 Executor ioExecutor,
                                 Executor mainExecutor) {
        this.certificateDao = certificateDao;
        this.authService = authService;
        this.activityCloudSource = activityCloudSource;
        this.ioExecutor = ioExecutor;
        this.mainExecutor = mainExecutor;
    }

    public void issueIfEligible(int userId, String subject, double percentage, IssueCallback callback) {
        if (userId <= 0 || !CertificateRules.isEligible(percentage)) {
            if (callback != null) {
                mainExecutor.execute(() -> callback.onResult(null));
            }
            return;
        }

        String safeSubject = subject != null ? subject : "";
        Certificate certificate = new Certificate(
                userId,
                safeSubject,
                percentage,
                System.currentTimeMillis()
        );

        ioExecutor.execute(() -> {
            try {
                long newId = certificateDao.insert(certificate);
                certificate.setId((int) newId);
                String uid = authService != null ? authService.getCurrentUserUid() : null;
                if (uid != null && activityCloudSource != null) {
                    activityCloudSource.saveCertificate(
                            uid,
                            FirestoreActivityMapper.certificateDocId(certificate),
                            FirestoreActivityMapper.certificateToMap(certificate),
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
                    mainExecutor.execute(() -> callback.onResult(certificate));
                }
            } catch (Exception e) {
                if (callback != null) {
                    mainExecutor.execute(() -> callback.onError(
                            e.getMessage() != null ? e.getMessage() : "Failed to issue certificate"));
                }
            }
        });
    }

    public LiveData<List<Certificate>> getCertificatesForUser(int userId) {
        return certificateDao.getCertificatesForUser(userId);
    }

    public LiveData<Certificate> getCertificateByIdForUser(int certificateId, int userId) {
        return certificateDao.getByIdForUser(certificateId, userId);
    }

    public Certificate getCertificateByIdForUserSync(int certificateId, int userId) {
        return certificateDao.getByIdForUserSync(certificateId, userId);
    }
}
