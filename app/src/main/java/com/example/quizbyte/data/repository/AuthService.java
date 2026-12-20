package com.example.quizbyte.data.repository;

import androidx.annotation.StringRes;

public interface AuthService {

    interface AuthResultCallback {
        void onSuccess();
        void onError(@StringRes int messageRes);
    }

    boolean isSignedIn();

    String getCurrentUserUid();

    String getCurrentUserEmail();

    String getCurrentUserDisplayName();

    void signUp(String name, String email, String password, AuthResultCallback callback);

    void signIn(String email, String password, AuthResultCallback callback);

    void sendPasswordReset(String email, AuthResultCallback callback);

    void changePassword(String currentPassword, String newPassword, AuthResultCallback callback);

    void reauthenticate(String password, AuthResultCallback callback);

    void deleteCurrentUser(AuthResultCallback callback);

    void signOut();
}
