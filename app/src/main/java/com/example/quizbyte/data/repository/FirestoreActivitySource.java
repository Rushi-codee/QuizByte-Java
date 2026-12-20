package com.example.quizbyte.data.repository;

import android.os.Handler;
import android.os.Looper;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class FirestoreActivitySource implements ActivityCloudSource {

    private static final String COLLECTION_USERS = "users";
    private static final String SUB_SCORES = "scores";
    private static final String SUB_CERTIFICATES = "certificates";
    private static final String SUB_BADGES = "badges";
    private static final int MAX_BATCH_OPS = 400;

    private final FirebaseFirestore firestore;
    private final Handler mainHandler;

    public FirestoreActivitySource() {
        this(FirebaseFirestore.getInstance());
    }

    public FirestoreActivitySource(FirebaseFirestore firestore) {
        this.firestore = firestore;
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    @Override
    public void fetchScores(String uid, FetchCallback callback) {
        fetchSubcollection(uid, SUB_SCORES, callback);
    }

    @Override
    public void fetchCertificates(String uid, FetchCallback callback) {
        fetchSubcollection(uid, SUB_CERTIFICATES, callback);
    }

    @Override
    public void fetchBadges(String uid, FetchCallback callback) {
        fetchSubcollection(uid, SUB_BADGES, callback);
    }

    @Override
    public CloudListenerHandle listenScores(String uid, FetchCallback callback) {
        return listenSubcollection(uid, SUB_SCORES, callback);
    }

    @Override
    public CloudListenerHandle listenCertificates(String uid, FetchCallback callback) {
        return listenSubcollection(uid, SUB_CERTIFICATES, callback);
    }

    @Override
    public CloudListenerHandle listenBadges(String uid, FetchCallback callback) {
        return listenSubcollection(uid, SUB_BADGES, callback);
    }

    @Override
    public void saveScore(String uid, String docId, Map<String, Object> fields,
                          OperationCallback callback) {
        saveDocument(uid, SUB_SCORES, docId, fields, callback);
    }

    @Override
    public void saveCertificate(String uid, String docId, Map<String, Object> fields,
                                OperationCallback callback) {
        saveDocument(uid, SUB_CERTIFICATES, docId, fields, callback);
    }

    @Override
    public void saveBadge(String uid, String badgeType, Map<String, Object> fields,
                          OperationCallback callback) {
        saveDocument(uid, SUB_BADGES, badgeType, fields, callback);
    }

    @Override
    public void saveAll(String uid,
                        Map<String, Map<String, Object>> scores,
                        Map<String, Map<String, Object>> certificates,
                        Map<String, Map<String, Object>> badges,
                        OperationCallback callback) {
        if (uid == null || uid.trim().isEmpty()) {
            postError(callback, "Missing user id");
            return;
        }
        List<BatchWriteOp> ops = new ArrayList<>();
        collectOps(uid, SUB_SCORES, scores, ops);
        collectOps(uid, SUB_CERTIFICATES, certificates, ops);
        collectOps(uid, SUB_BADGES, badges, ops);

        if (ops.isEmpty()) {
            postSuccess(callback);
            return;
        }
        commitWriteBatchChunk(ops, 0, callback);
    }

    @Override
    public void deleteAll(String uid, OperationCallback callback) {
        if (uid == null || uid.trim().isEmpty()) {
            postError(callback, "Missing user id");
            return;
        }
        List<DocumentReference> toDelete = new ArrayList<>();
        subcollection(uid, SUB_SCORES).get()
                .addOnSuccessListener(scoreSnap -> {
                    for (DocumentSnapshot doc : scoreSnap.getDocuments()) {
                        toDelete.add(doc.getReference());
                    }
                    subcollection(uid, SUB_CERTIFICATES).get()
                            .addOnSuccessListener(certSnap -> {
                                for (DocumentSnapshot doc : certSnap.getDocuments()) {
                                    toDelete.add(doc.getReference());
                                }
                                subcollection(uid, SUB_BADGES).get()
                                        .addOnSuccessListener(badgeSnap -> {
                                            for (DocumentSnapshot doc : badgeSnap.getDocuments()) {
                                                toDelete.add(doc.getReference());
                                            }
                                            if (toDelete.isEmpty()) {
                                                postSuccess(callback);
                                            } else {
                                                commitDeleteBatchChunk(toDelete, 0, callback);
                                            }
                                        })
                                        .addOnFailureListener(e -> postError(callback,
                                                "Failed to delete cloud badges"));
                            })
                            .addOnFailureListener(e -> postError(callback,
                                    "Failed to delete cloud certificates"));
                })
                .addOnFailureListener(e -> postError(callback,
                        "Failed to delete cloud scores"));
    }

    private void fetchSubcollection(String uid, String sub, FetchCallback callback) {
        if (uid == null || uid.trim().isEmpty()) {
            mainHandler.post(() -> callback.onError("Missing user id"));
            return;
        }
        subcollection(uid, sub).get()
                .addOnSuccessListener(querySnapshot -> {
                    List<Map<String, Object>> items = new ArrayList<>();
                    for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                        if (doc.exists() && doc.getData() != null) {
                            items.add(doc.getData());
                        }
                    }
                    mainHandler.post(() -> callback.onSuccess(items));
                })
                .addOnFailureListener(e -> mainHandler.post(() ->
                        callback.onError("Failed to fetch cloud data")));
    }

    private CloudListenerHandle listenSubcollection(String uid,
                                                      String sub,
                                                      FetchCallback callback) {
        if (uid == null || uid.trim().isEmpty()) {
            mainHandler.post(() -> callback.onSuccess(new ArrayList<>()));
            return () -> {
            };
        }
        ListenerRegistration registration = subcollection(uid, sub)
                .addSnapshotListener(MetadataChanges.INCLUDE, (querySnapshot, error) -> {
                    if (error != null) {
                        mainHandler.post(() -> callback.onError("Failed to listen to cloud data"));
                        return;
                    }
                    List<Map<String, Object>> items = new ArrayList<>();
                    if (querySnapshot != null) {
                        for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                            if (doc.exists() && doc.getData() != null) {
                                items.add(doc.getData());
                            }
                        }
                    }
                    mainHandler.post(() -> callback.onSuccess(items));
                });
        return registration::remove;
    }

    private void saveDocument(String uid,
                              String sub,
                              String docId,
                              Map<String, Object> fields,
                              OperationCallback callback) {
        if (uid == null || uid.trim().isEmpty() || docId == null || docId.trim().isEmpty()
                || fields == null) {
            postError(callback, "Invalid cloud document");
            return;
        }
        subcollection(uid, sub).document(docId).set(fields)
                .addOnSuccessListener(unused -> postSuccess(callback))
                .addOnFailureListener(e -> postError(callback, "Failed to save cloud document"));
    }

    private void commitWriteBatchChunk(List<BatchWriteOp> ops,
                                       int startIndex,
                                       OperationCallback callback) {
        int endIndex = Math.min(startIndex + MAX_BATCH_OPS, ops.size());
        WriteBatch batch = firestore.batch();
        for (int i = startIndex; i < endIndex; i++) {
            BatchWriteOp op = ops.get(i);
            batch.set(op.ref, op.fields);
        }
        batch.commit()
                .addOnSuccessListener(unused -> {
                    if (endIndex < ops.size()) {
                        commitWriteBatchChunk(ops, endIndex, callback);
                    } else {
                        postSuccess(callback);
                    }
                })
                .addOnFailureListener(e -> postError(callback, "Failed to upload cloud batch"));
    }

    private void commitDeleteBatchChunk(List<DocumentReference> refs,
                                        int startIndex,
                                        OperationCallback callback) {
        int endIndex = Math.min(startIndex + MAX_BATCH_OPS, refs.size());
        WriteBatch batch = firestore.batch();
        for (int i = startIndex; i < endIndex; i++) {
            batch.delete(refs.get(i));
        }
        batch.commit()
                .addOnSuccessListener(unused -> {
                    if (endIndex < refs.size()) {
                        commitDeleteBatchChunk(refs, endIndex, callback);
                    } else {
                        postSuccess(callback);
                    }
                })
                .addOnFailureListener(e -> postError(callback, "Failed to delete cloud batch"));
    }

    private void collectOps(String uid,
                            String sub,
                            Map<String, Map<String, Object>> items,
                            List<BatchWriteOp> out) {
        if (items == null) {
            return;
        }
        for (Map.Entry<String, Map<String, Object>> entry : items.entrySet()) {
            out.add(new BatchWriteOp(
                    subcollection(uid, sub).document(entry.getKey()),
                    entry.getValue()));
        }
    }

    private CollectionReference subcollection(String uid, String sub) {
        return firestore.collection(COLLECTION_USERS).document(uid).collection(sub);
    }

    private void postSuccess(OperationCallback callback) {
        if (callback != null) {
            mainHandler.post(callback::onSuccess);
        }
    }

    private void postError(OperationCallback callback, String message) {
        if (callback != null) {
            mainHandler.post(() -> callback.onError(message));
        }
    }

    private static final class BatchWriteOp {
        final DocumentReference ref;
        final Map<String, Object> fields;

        BatchWriteOp(DocumentReference ref, Map<String, Object> fields) {
            this.ref = ref;
            this.fields = fields;
        }
    }
}
