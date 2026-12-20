package com.example.quizbyte.data.repository;

import android.os.Handler;
import android.os.Looper;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;

import java.util.Map;

public class FirestoreProfileSource implements ProfileCloudSource {

    private static final String COLLECTION_USERS = "users";

    private final FirebaseFirestore firestore;
    private final Handler mainHandler;

    public FirestoreProfileSource() {
        this(FirebaseFirestore.getInstance());
    }

    public FirestoreProfileSource(FirebaseFirestore firestore) {
        this.firestore = firestore;
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    @Override
    public void getProfile(String uid, GetCallback callback) {
        if (uid == null || uid.trim().isEmpty()) {
            mainHandler.post(() -> callback.onError("Missing user id"));
            return;
        }
        firestore.collection(COLLECTION_USERS)
                .document(uid)
                .get()
                .addOnSuccessListener(snapshot -> {
                    Map<String, Object> data = snapshot.exists() ? snapshot.getData() : null;
                    mainHandler.post(() -> callback.onSuccess(data));
                })
                .addOnFailureListener(e ->
                        mainHandler.post(() -> callback.onError("Failed to fetch profile")));
    }

    @Override
    public CloudListenerHandle listenProfile(String uid, GetCallback callback) {
        if (uid == null || uid.trim().isEmpty()) {
            mainHandler.post(() -> callback.onSuccess(null));
            return () -> {
            };
        }
        ListenerRegistration registration = firestore.collection(COLLECTION_USERS)
                .document(uid)
                .addSnapshotListener(MetadataChanges.INCLUDE, (snapshot, error) -> {
                    if (error != null) {
                        mainHandler.post(() -> callback.onError("Failed to listen to profile"));
                        return;
                    }
                    Map<String, Object> data =
                            snapshot != null && snapshot.exists() ? snapshot.getData() : null;
                    mainHandler.post(() -> callback.onSuccess(data));
                });
        return registration::remove;
    }

    @Override
    public void saveProfile(String uid, Map<String, Object> fields, OperationCallback callback) {
        if (uid == null || uid.trim().isEmpty() || fields == null) {
            mainHandler.post(() -> callback.onError("Invalid profile data"));
            return;
        }
        firestore.collection(COLLECTION_USERS)
                .document(uid)
                .set(fields)
                .addOnSuccessListener(unused -> mainHandler.post(callback::onSuccess))
                .addOnFailureListener(e ->
                        mainHandler.post(() -> callback.onError("Failed to save profile")));
    }

    @Override
    public void deleteProfile(String uid, OperationCallback callback) {
        if (uid == null || uid.trim().isEmpty()) {
            mainHandler.post(() -> callback.onError("Missing user id"));
            return;
        }
        firestore.collection(COLLECTION_USERS)
                .document(uid)
                .delete()
                .addOnSuccessListener(unused -> mainHandler.post(callback::onSuccess))
                .addOnFailureListener(e ->
                        mainHandler.post(() -> callback.onError("Failed to delete cloud profile")));
    }
}
