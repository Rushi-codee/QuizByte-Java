package com.example.quizbyte.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import com.example.quizbyte.R;
import com.example.quizbyte.data.AppDatabase;
import com.example.quizbyte.data.dao.UserDao;
import com.example.quizbyte.data.entity.User;
import com.example.quizbyte.util.FirestoreProfileMapper;
import com.example.quizbyte.util.Validator;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executor;

public class AuthRepository {

    public interface AuthCallback {
        void onSuccess(int userId);
        void onError(String message);
    }

    public interface ResetCallback {
        void onComplete();
    }

    public interface StringResolver {
        String get(int resId);
    }

    private final UserDao userDao;
    private final AuthService authService;
    private final ProfileCloudSource profileCloudSource;
    private final Executor ioExecutor;
    private final Executor mainExecutor;
    private final StringResolver strings;

    public AuthRepository(Context context) {
        this(
                context,
                AppDatabase.getInstance(context).userDao(),
                new FirebaseAuthService(),
                new FirestoreProfileSource()
        );
    }

    public AuthRepository(Context context, UserDao userDao, AuthService authService) {
        this(context, userDao, authService, new FirestoreProfileSource());
    }

    public AuthRepository(Context context,
                          UserDao userDao,
                          AuthService authService,
                          ProfileCloudSource profileCloudSource) {
        this(
                userDao,
                authService,
                profileCloudSource,
                AppDatabase.databaseWriteExecutor,
                new Handler(Looper.getMainLooper())::post,
                context.getApplicationContext()::getString
        );
    }

    public AuthRepository(UserDao userDao,
                          AuthService authService,
                          ProfileCloudSource profileCloudSource,
                          Executor ioExecutor,
                          Executor mainExecutor,
                          StringResolver strings) {
        this.userDao = userDao;
        this.authService = authService;
        this.profileCloudSource = profileCloudSource;
        this.ioExecutor = ioExecutor;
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
                        ioExecutor.execute(() -> {
                            try {
                                long now = System.currentTimeMillis();
                                User existing = userDao.getByEmail(normalizedEmail);
                                User syncedUser;
                                int userId;
                                if (existing != null) {
                                    existing.setName(trimmedName);
                                    existing.setCollege(trimmedCollege);
                                    existing.setYearOfStudy(trimmedYear);
                                    existing.setCountry(trimmedCountry);
                                    existing.setPasswordHash(randomPlaceholder());
                                    existing.setSalt(randomPlaceholder());
                                    userDao.update(existing);
                                    userId = existing.getId();
                                    syncedUser = existing;
                                } else {
                                    User user = new User(
                                            trimmedName,
                                            normalizedEmail,
                                            randomPlaceholder(),
                                            randomPlaceholder(),
                                            now
                                    );
                                    user.setCollege(trimmedCollege);
                                    user.setYearOfStudy(trimmedYear);
                                    user.setCountry(trimmedCountry);
                                    userId = (int) userDao.insert(user);
                                    user.setId(userId);
                                    syncedUser = user;
                                }

                                if (userId <= 0) {
                                    postError(callback,
                                            strings.get(R.string.error_generic_auth));
                                    return;
                                }

                                String uid = authService.getCurrentUserUid();
                                if (uid != null && profileCloudSource != null) {
                                    Map<String, Object> fields =
                                            FirestoreProfileMapper.toMap(syncedUser, now);
                                    profileCloudSource.saveProfile(uid, fields,
                                            new ProfileCloudSource.OperationCallback() {
                                                @Override
                                                public void onSuccess() {
                                                    postSuccess(callback, userId);
                                                }

                                                @Override
                                                public void onError(String message) {
                                                    postSuccess(callback, userId);
                                                }
                                            });
                                } else {
                                    postSuccess(callback, userId);
                                }
                            } catch (Exception e) {
                                postError(callback,
                                        strings.get(R.string.error_generic_auth));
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
                ioExecutor.execute(() -> {
                    try {
                        User localUser = userDao.getByEmail(normalizedEmail);
                        if (localUser == null) {
                            String fallbackName = resolveDisplayName(
                                    authService.getCurrentUserDisplayName(), normalizedEmail);
                            User created = new User(
                                    fallbackName,
                                    normalizedEmail,
                                    randomPlaceholder(),
                                    randomPlaceholder(),
                                    System.currentTimeMillis()
                            );
                            int newId = (int) userDao.insert(created);
                            if (newId <= 0) {
                                postError(callback,
                                        strings.get(R.string.error_generic_auth));
                                return;
                            }
                            created.setId(newId);
                            localUser = created;
                        }

                        final User resolvedUser = localUser;
                        final String uid = authService.getCurrentUserUid();
                        final String firebaseEmail = authService.getCurrentUserEmail();

                        if (uid != null && profileCloudSource != null) {
                            profileCloudSource.getProfile(uid,
                                    new ProfileCloudSource.GetCallback() {
                                        @Override
                                        public void onSuccess(Map<String, Object> data) {
                                            syncAfterLogin(uid, resolvedUser, firebaseEmail,
                                                    data, callback);
                                        }

                                        @Override
                                        public void onError(String message) {
                                            postSuccess(callback, resolvedUser.getId());
                                        }
                                    });
                        } else {
                            postSuccess(callback, resolvedUser.getId());
                        }
                    } catch (Exception e) {
                        postError(callback, strings.get(R.string.error_generic_auth));
                    }
                });
            }

            @Override
            public void onError(int messageRes) {
                postError(callback, strings.get(messageRes));
            }
        });
    }

    private void syncAfterLogin(String uid,
                                User localUser,
                                String firebaseEmail,
                                Map<String, Object> cloudData,
                                AuthCallback callback) {
        ioExecutor.execute(() -> {
            try {
                if (cloudData != null) {
                    FirestoreProfileMapper.applyToUser(cloudData, localUser, firebaseEmail);
                    userDao.update(localUser);
                    postSuccess(callback, localUser.getId());
                } else {
                    long now = System.currentTimeMillis();
                    Map<String, Object> fields = FirestoreProfileMapper.toMap(localUser, now);
                    profileCloudSource.saveProfile(uid, fields,
                            new ProfileCloudSource.OperationCallback() {
                                @Override
                                public void onSuccess() {
                                    postSuccess(callback, localUser.getId());
                                }

                                @Override
                                public void onError(String message) {
                                    postSuccess(callback, localUser.getId());
                                }
                            });
                }
            } catch (Exception e) {
                postSuccess(callback, localUser.getId());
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
        String email = authService.getCurrentUserEmail();
        String normalizedEmail = Validator.normalizeEmail(email);
        if (normalizedEmail.isEmpty()) {
            authService.signOut();
            postError(callback, strings.get(R.string.error_generic_auth));
            return;
        }
        ioExecutor.execute(() -> {
            try {
                User user = userDao.getByEmail(normalizedEmail);
                if (user != null) {
                    postSuccess(callback, user.getId());
                } else {
                    authService.signOut();
                    postError(callback, strings.get(R.string.error_generic_auth));
                }
            } catch (Exception e) {
                authService.signOut();
                postError(callback, strings.get(R.string.error_generic_auth));
            }
        });
    }

    public void signOut() {
        authService.signOut();
    }

    public LiveData<User> getUserById(int userId) {
        return userDao.getById(userId);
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

    private static String randomPlaceholder() {
        return "firebase_" + UUID.randomUUID().toString();
    }

    private void postSuccess(AuthCallback callback, int userId) {
        mainExecutor.execute(() -> callback.onSuccess(userId));
    }

    private void postError(AuthCallback callback, String message) {
        mainExecutor.execute(() -> callback.onError(message));
    }
}
