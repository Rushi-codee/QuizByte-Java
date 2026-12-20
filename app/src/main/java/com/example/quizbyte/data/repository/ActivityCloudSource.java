package com.example.quizbyte.data.repository;

import java.util.List;
import java.util.Map;

public interface ActivityCloudSource {

    interface FetchCallback {
        void onSuccess(List<Map<String, Object>> items);
        void onError(String message);
    }

    interface OperationCallback {
        void onSuccess();
        void onError(String message);
    }

    void fetchScores(String uid, FetchCallback callback);

    void fetchCertificates(String uid, FetchCallback callback);

    void fetchBadges(String uid, FetchCallback callback);

    CloudListenerHandle listenScores(String uid, FetchCallback callback);

    CloudListenerHandle listenCertificates(String uid, FetchCallback callback);

    CloudListenerHandle listenBadges(String uid, FetchCallback callback);

    void saveScore(String uid, String docId, Map<String, Object> fields, OperationCallback callback);

    void saveCertificate(String uid, String docId, Map<String, Object> fields,
                         OperationCallback callback);

    void saveBadge(String uid, String badgeType, Map<String, Object> fields,
                   OperationCallback callback);

    void saveAll(String uid,
                 Map<String, Map<String, Object>> scores,
                 Map<String, Map<String, Object>> certificates,
                 Map<String, Map<String, Object>> badges,
                 OperationCallback callback);

    void deleteAll(String uid, OperationCallback callback);
}
