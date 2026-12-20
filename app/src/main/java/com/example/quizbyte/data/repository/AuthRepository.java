package com.example.quizbyte.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import com.example.quizbyte.R;
import com.example.quizbyte.data.entity.User;
import com.example.quizbyte.util.FirestoreProfileMapper;
import com.example.quizbyte.util.Validator;

import java.util.Map;
import java.util.concurrent.Executor;

public class AuthRepository {

    public interface AuthCallback {
        void onSuccess(String uid);
        void onError(String message);
    }

    public interface ResetCallback {
        void onComplete();
    }

    public interface StringResolver {
        String get(int resId);
    }

    private final AuthService authService;
    private final ProfileCloudSource profileCloudSource;
    private final Executor mainExecutor;
    private final StringResolver strings;

    public AuthRepository(Context context) {
        this(
                new FirebaseAuthService(),
                new FirestoreProfileSource(),
                new Handler(Looper.getMainLooper())::post,
                context.getApplicationContext()::getString
        );
    }

    public AuthRepository(AuthService authService,
                          ProfileCloudSource profileCloudSource,
                          Executor mainExecutor,
                          StringResolver strings) {
        this.authService = authService;
        this.profileCloudSource = profileCloudSource;
        this.mainExecutor = mainExecutor;
        this.strings = strings;
    }

    public void register(String name, String email, String password, AuthCallback callback) {
        register(name, email, password, null, null, null, callback);
    }

    public void register(String name,
                         String email,
                         String password,
                         String college,
                         String yearOfStudy,
                         String country,
                         AuthCallback callback) {
        String trimmedName = name == null ? "" : name.trim();
        String normalizedEmail = Validator.normalizeEmail(email);
        String trimmedCollege = Validator.trimToNull(college);
        String trimmedYear = Validator.trimToNull(yearOfStudy);
        String trimmedCountry = Validator.trimToNull(country);

        authService.signUp(trimmedName, normalizedEmail, password,
                new AuthService.AuthResultCallback() {
                    @Override
                    public void onSuccess() {
                        String uid = authService.getCurrentUserUid();
                        if (uid == null || uid.trim().isEmpty()) {
                            postError(callback, strings.get(R.string.error_generic_auth));
                            return;
                        }
                        long now = System.currentTimeMillis();
                        User user = new User(uid, trimmedName, normalizedEmail, now);
                        user.setCollege(trimmedCollege);
                        user.setYearOfStudy(trimmedYear);
                        user.setCountry(trimmedCountry);

                        Map<String, Object> fields = FirestoreProfileMapper.toMap(user, now);
                        profileCloudSource.saveProfile(uid, fields,
                                new ProfileCloudSource.OperationCallback() {
                                    @Override
                                    public void onSuccess() {
                                        postSuccess(callback, uid);
                                    }

                                    @Override
                                    public void onError(String message) {
                                        postSuccess(callback, uid);
                                    }
                                });
                    }

                    @Override
                    public void onError(int messageRes) {
                        postError(callback, strings.get(messageRes));
                    }
                });
    }

    public void login(String email, String password, AuthCallback callback) {
        String normalizedEmail = Validator.normalizeEmail(email);

        authService.signIn(normalizedEmail, password, new AuthService.AuthResultCallback() {
            @Override
            public void onSuccess() {
                String uid = authService.getCurrentUserUid();
                if (uid == null || uid.trim().isEmpty()) {
                    postError(callback, strings.get(R.string.error_generic_auth));
                    return;
                }
                String firebaseEmail = Validator.normalizeEmail(authService.getCurrentUserEmail());
                String effectiveEmail = firebaseEmail.isEmpty() ? normalizedEmail : firebaseEmail;

                profileCloudSource.getProfile(uid, new ProfileCloudSource.GetCallback() {
                    @Override
                    public void onSuccess(Map<String, Object> data) {
                        if (data != null) {
                            postSuccess(callback, uid);
                            return;
                        }
                        long now = System.currentTimeMillis();
                        String fallbackName = resolveDisplayName(
                                authService.getCurrentUserDisplayName(), effectiveEmail);
                        User initial = new User(uid, fallbackName, effectiveEmail, now);
                        profileCloudSource.saveProfile(uid,
                                FirestoreProfileMapper.toMap(initial, now),
                                new ProfileCloudSource.OperationCallback() {
                                    @Override
                                    public void onSuccess() {
                                        postSuccess(callback, uid);
                                    }

                                    @Override
                                    public void onError(String message) {
                                        postSuccess(callback, uid);
                                    }
                                });
                    }

                    @Override
                    public void onError(String message) {
                        postSuccess(callback, uid);
                    }
                });
            }

            @Override
            public void onError(int messageRes) {
                postError(callback, strings.get(messageRes));
            }
        });
    }

    public void sendPasswordReset(String email, ResetCallback callback) {
        String normalizedEmail = Validator.normalizeEmail(email);
        authService.sendPasswordReset(normalizedEmail, new AuthService.AuthResultCallback() {
            @Override
            public void onSuccess() {
                mainExecutor.execute(callback::onComplete);
            }

            @Override
            public void onError(int messageRes) {
                mainExecutor.execute(callback::onComplete);
            }
        });
    }

    public void checkAutoLogin(AuthCallback callback) {
        if (!authService.isSignedIn()) {
            authService.signOut();
            postError(callback, strings.get(R.string.error_generic_auth));
            return;
        }
        String uid = authService.getCurrentUserUid();
        if (uid == null || uid.trim().isEmpty()) {
            authService.signOut();
            postError(callback, strings.get(R.string.error_generic_auth));
            return;
        }
        postSuccess(callback, uid);
    }

    public void signOut() {
        authService.signOut();
    }

    public LiveData<User> getUserByUid(String uid) {
        return new SnapshotLiveData<>(consumer ->
                profileCloudSource.listenProfile(uid, new ProfileCloudSource.GetCallback() {
                    @Override
                    public void onSuccess(Map<String, Object> data) {
                        if (data == null) {
                            String email = Validator.normalizeEmail(
                                    authService.getCurrentUserEmail());
                            if (!email.isEmpty()) {
                                String fallbackName = resolveDisplayName(
                                        authService.getCurrentUserDisplayName(), email);
                                consumer.onValue(new User(
                                        uid, fallbackName, email, System.currentTimeMillis()));
                            } else {
                                consumer.onValue(null);
                            }
                            return;
                        }
                        User user = new User();
                        user.setUid(uid);
                        FirestoreProfileMapper.applyToUser(
                                data, user, authService.getCurrentUserEmail());
                        consumer.onValue(user);
                    }

                    @Override
                    public void onError(String message) {
                    }
                }));
    }

    static String resolveDisplayName(String displayName, String email) {
        if (displayName != null && !displayName.trim().isEmpty()) {
            return displayName.trim();
        }
        if (email != null) {
            int at = email.indexOf('@');
            if (at > 0) {
                return email.substring(0, at);
            }
        }
        return "Learner";
    }

    private void postSuccess(AuthCallback callback, String uid) {
        mainExecutor.execute(() -> callback.onSuccess(uid));
    }

    private void postError(AuthCallback callback, String message) {
        mainExecutor.execute(() -> callback.onError(message));
    }
}
