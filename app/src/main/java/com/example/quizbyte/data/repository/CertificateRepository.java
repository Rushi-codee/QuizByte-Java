package com.example.quizbyte.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import com.example.quizbyte.data.AppDatabase;
import com.example.quizbyte.data.dao.CertificateDao;
import com.example.quizbyte.data.entity.Certificate;
import com.example.quizbyte.util.CertificateRules;

import java.util.List;

public class CertificateRepository {

    public interface IssueCallback {
        void onResult(Certificate certificate);
        void onError(String message);
    }

    private final CertificateDao certificateDao;
    private final Handler mainHandler;

    public CertificateRepository(Context context) {
        this(AppDatabase.getInstance(context).certificateDao());
    }

    public CertificateRepository(CertificateDao certificateDao) {
        this.certificateDao = certificateDao;
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public void issueIfEligible(int userId, String subject, double percentage, IssueCallback callback) {
        if (userId <= 0 || !CertificateRules.isEligible(percentage)) {
            if (callback != null) {
                mainHandler.post(() -> callback.onResult(null));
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

        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                long newId = certificateDao.insert(certificate);
                certificate.setId((int) newId);
                if (callback != null) {
                    mainHandler.post(() -> callback.onResult(certificate));
                }
            } catch (Exception e) {
                if (callback != null) {
                    mainHandler.post(() -> callback.onError(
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
