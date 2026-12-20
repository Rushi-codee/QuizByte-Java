package com.example.quizbyte.data.repository;

import java.util.Map;

public interface ProfileCloudSource {

    interface GetCallback {
        void onSuccess(Map<String, Object> data);
        void onError(String message);
    }

    interface OperationCallback {
        void onSuccess();
        void onError(String message);
    }

    void getProfile(String uid, GetCallback callback);

    CloudListenerHandle listenProfile(String uid, GetCallback callback);

    void saveProfile(String uid, Map<String, Object> fields, OperationCallback callback);

    void deleteProfile(String uid, OperationCallback callback);
}
