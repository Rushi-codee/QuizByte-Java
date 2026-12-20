package com.example.quizbyte.data.repository;

import com.example.quizbyte.R;
import com.example.quizbyte.util.FirebaseAuthErrorMapper;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

public class FirebaseAuthService implements AuthService {

    private final FirebaseAuth firebaseAuth;

    public FirebaseAuthService() {
        this(FirebaseAuth.getInstance());
    }

    public FirebaseAuthService(FirebaseAuth firebaseAuth) {
        this.firebaseAuth = firebaseAuth;
    }

    @Override
    public boolean isSignedIn() {
        return firebaseAuth.getCurrentUser() != null;
    }

    @Override
    public String getCurrentUserUid() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        return user != null ? user.getUid() : null;
    }

    @Override
    public String getCurrentUserEmail() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        return user != null ? user.getEmail() : null;
    }

    @Override
    public String getCurrentUserDisplayName() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        return user != null ? user.getDisplayName() : null;
    }

    @Override
    public void signUp(String name, String email, String password, AuthResultCallback callback) {
        firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        callback.onError(FirebaseAuthErrorMapper.mapException(task.getException()));
                        return;
                    }
                    FirebaseUser user = firebaseAuth.getCurrentUser();
                    if (user != null && name != null && !name.trim().isEmpty()) {
                        UserProfileChangeRequest profileUpdate = new UserProfileChangeRequest.Builder()
                                .setDisplayName(name.trim())
                                .build();
                        user.updateProfile(profileUpdate)
                                .addOnCompleteListener(profileTask -> callback.onSuccess());
                    } else {
                        callback.onSuccess();
                    }
                });
    }

    @Override
    public void signIn(String email, String password, AuthResultCallback callback) {
        firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        callback.onSuccess();
                    } else {
                        callback.onError(FirebaseAuthErrorMapper.mapException(task.getException()));
                    }
                });
    }

    @Override
    public void sendPasswordReset(String email, AuthResultCallback callback) {
        firebaseAuth.sendPasswordResetEmail(email)
                .addOnCompleteListener(task -> callback.onSuccess());
    }

    @Override
    public void changePassword(String currentPassword,
                               String newPassword,
                               AuthResultCallback callback) {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null || user.getEmail() == null) {
            callback.onError(R.string.error_current_password_incorrect);
            return;
        }
        AuthCredential credential =
                EmailAuthProvider.getCredential(user.getEmail(), currentPassword);
        user.reauthenticate(credential).addOnCompleteListener(reauthTask -> {
            if (!reauthTask.isSuccessful()) {
                callback.onError(FirebaseAuthErrorMapper.mapReauthException(
                        reauthTask.getException(),
                        R.string.error_current_password_incorrect));
                return;
            }
            user.updatePassword(newPassword).addOnCompleteListener(updateTask -> {
                if (updateTask.isSuccessful()) {
                    callback.onSuccess();
                } else {
                    callback.onError(FirebaseAuthErrorMapper.mapReauthException(
                            updateTask.getException(),
                            R.string.error_password_change_failed));
                }
            });
        });
    }

    @Override
    public void reauthenticate(String password, AuthResultCallback callback) {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null || user.getEmail() == null) {
            callback.onError(R.string.error_account_password_incorrect);
            return;
        }
        AuthCredential credential = EmailAuthProvider.getCredential(user.getEmail(), password);
        user.reauthenticate(credential).addOnCompleteListener(reauthTask -> {
            if (reauthTask.isSuccessful()) {
                callback.onSuccess();
            } else {
                callback.onError(FirebaseAuthErrorMapper.mapReauthException(
                        reauthTask.getException(),
                        R.string.error_account_password_incorrect));
            }
        });
    }

    @Override
    public void deleteCurrentUser(AuthResultCallback callback) {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null) {
            callback.onError(R.string.error_account_delete_auth_after_cloud_failed);
            return;
        }
        user.delete().addOnCompleteListener(deleteTask -> {
            if (deleteTask.isSuccessful()) {
                callback.onSuccess();
            } else {
                callback.onError(R.string.error_account_delete_auth_after_cloud_failed);
            }
        });
    }

    @Override
    public void signOut() {
        firebaseAuth.signOut();
    }
}
