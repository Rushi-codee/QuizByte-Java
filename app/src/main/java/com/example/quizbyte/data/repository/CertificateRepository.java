package com.example.quizbyte.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import com.example.quizbyte.data.entity.Certificate;
import com.example.quizbyte.util.CertificateRules;
import com.example.quizbyte.util.FirestoreActivityMapper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

public class CertificateRepository {

    public interface IssueCallback {
        void onResult(Certificate certificate);
        void onError(String message);
    }

    private final ActivityCloudSource activityCloudSource;
    private final Executor mainExecutor;

    public CertificateRepository(Context context) {
        this(
                new FirestoreActivitySource(),
                new Handler(Looper.getMainLooper())::post
        );
    }

    public CertificateRepository(ActivityCloudSource activityCloudSource, Executor mainExecutor) {
        this.activityCloudSource = activityCloudSource;
        this.mainExecutor = mainExecutor;
    }

    public void issueIfEligible(String uid,
                                String subject,
                                double percentage,
                                IssueCallback callback) {
        if (uid == null || uid.trim().isEmpty() || !CertificateRules.isEligible(percentage)) {
            if (callback != null) {
                mainExecutor.execute(() -> callback.onResult(null));
            }
            return;
        }

        String safeSubject = subject != null ? subject : "";
        Certificate certificate = new Certificate(
                safeSubject,
                percentage,
                System.currentTimeMillis()
        );
        String docId = FirestoreActivityMapper.certificateDocId(certificate);
        certificate.setId(docId);

        activityCloudSource.saveCertificate(
                uid,
                docId,
                FirestoreActivityMapper.certificateToMap(certificate),
                new ActivityCloudSource.OperationCallback() {
                    @Override
                    public void onSuccess() {
                        if (callback != null) {
                            mainExecutor.execute(() -> callback.onResult(certificate));
                        }
                    }

                    @Override
                    public void onError(String message) {
                        if (callback != null) {
                            mainExecutor.execute(() -> callback.onError(
                                    message != null ? message : "Failed to issue certificate"));
                        }
                    }
                });
    }

    public LiveData<List<Certificate>> getCertificatesForUser(String uid) {
        return new SnapshotLiveData<>(consumer ->
                activityCloudSource.listenCertificates(uid,
                        new ActivityCloudSource.FetchCallback() {
                            @Override
                            public void onSuccess(List<Map<String, Object>> items) {
                                List<Certificate> list = new ArrayList<>();
                                if (items != null) {
                                    for (Map<String, Object> raw : items) {
                                        Certificate parsed =
                                                FirestoreActivityMapper.certificateFromMap(raw);
                                        if (parsed != null) {
                                            list.add(parsed);
                                        }
                                    }
                                }
                                Collections.sort(list,
                                        (a, b) -> Long.compare(b.getIssuedAt(), a.getIssuedAt()));
                                consumer.onValue(list);
                            }

                            @Override
                            public void onError(String message) {
                            }
                        }));
    }

    public LiveData<Certificate> getCertificateByIdForUser(String certificateId, String uid) {
        return Transformations.map(getCertificatesForUser(uid), list -> {
            if (list == null || certificateId == null) {
                return null;
            }
            for (Certificate c : list) {
                if (certificateId.equals(c.getId())) {
                    return c;
                }
            }
            return null;
        });
    }
}
