package com.example.quizbyte.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import com.example.quizbyte.R;
import com.example.quizbyte.data.AppDatabase;
import com.example.quizbyte.data.dao.UserDao;
import com.example.quizbyte.data.entity.User;
import com.example.quizbyte.util.Validator;

import java.util.UUID;

public class AuthRepository {

    public interface AuthCallback {
        void onSuccess(int userId);
        void onError(String message);
    }

    public interface ResetCallback {
        void onComplete();
    }

    private final Context appContext;
    private final UserDao userDao;
    private final AuthService authService;
    private final Handler mainHandler;

    public AuthRepository(Context context) {
        this(context, AppDatabase.getInstance(context).userDao(), new FirebaseAuthService());
    }

    public AuthRepository(Context context, UserDao userDao) {
        this(context, userDao, new FirebaseAuthService());
    }

    public AuthRepository(Context context, UserDao userDao, AuthService authService) {
        this.appContext = context.getApplicationContext();
        this.userDao = userDao;
        this.authService = authService;
        this.mainHandler = new Handler(Looper.getMainLooper());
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
                        AppDatabase.databaseWriteExecutor.execute(() -> {
                            try {
                                User existing = userDao.getByEmail(normalizedEmail);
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
                                } else {
                                    User user = new User(
                                            trimmedName,
                                            normalizedEmail,
                                            randomPlaceholder(),
                                            randomPlaceholder(),
                                            System.currentTimeMillis()
                                    );
                                    user.setCollege(trimmedCollege);
                                    user.setYearOfStudy(trimmedYear);
                                    user.setCountry(trimmedCountry);
                                    userId = (int) userDao.insert(user);
                                }

                                if (userId > 0) {
                                    postSuccess(callback, userId);
                                } else {
                                    postError(callback,
                                            appContext.getString(R.string.error_generic_auth));
                                }
                            } catch (Exception e) {
                                postError(callback,
                                        appContext.getString(R.string.error_generic_auth));
                            }
                        });
                    }

                    @Override
                    public void onError(int messageRes) {
                        postError(callback, appContext.getString(messageRes));
                    }
                });
    }

    public void login(String email, String password, AuthCallback callback) {
        String normalizedEmail = Validator.normalizeEmail(email);

        authService.signIn(normalizedEmail, password, new AuthService.AuthResultCallback() {
            @Override
            public void onSuccess() {
                AppDatabase.databaseWriteExecutor.execute(() -> {
                    try {
                        User user = userDao.getByEmail(normalizedEmail);
                        if (user != null) {
                            postSuccess(callback, user.getId());
                            return;
                        }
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
                        if (newId > 0) {
                            postSuccess(callback, newId);
                        } else {
                            postError(callback, appContext.getString(R.string.error_generic_auth));
                        }
                    } catch (Exception e) {
                        postError(callback, appContext.getString(R.string.error_generic_auth));
                    }
                });
            }

            @Override
            public void onError(int messageRes) {
                postError(callback, appContext.getString(messageRes));
            }
        });
    }

    public void sendPasswordReset(String email, ResetCallback callback) {
        String normalizedEmail = Validator.normalizeEmail(email);
        authService.sendPasswordReset(normalizedEmail, new AuthService.AuthResultCallback() {
            @Override
            public void onSuccess() {
                mainHandler.post(callback::onComplete);
            }

            @Override
            public void onError(int messageRes) {
                mainHandler.post(callback::onComplete);
            }
        });
    }

    public void checkAutoLogin(AuthCallback callback) {
        if (!authService.isSignedIn()) {
            authService.signOut();
            postError(callback, appContext.getString(R.string.error_generic_auth));
            return;
        }
        String email = authService.getCurrentUserEmail();
        String normalizedEmail = Validator.normalizeEmail(email);
        if (normalizedEmail.isEmpty()) {
            authService.signOut();
            postError(callback, appContext.getString(R.string.error_generic_auth));
            return;
        }
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                User user = userDao.getByEmail(normalizedEmail);
                if (user != null) {
                    postSuccess(callback, user.getId());
                } else {
                    authService.signOut();
                    postError(callback, appContext.getString(R.string.error_generic_auth));
                }
            } catch (Exception e) {
                authService.signOut();
                postError(callback, appContext.getString(R.string.error_generic_auth));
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
        mainHandler.post(() -> callback.onSuccess(userId));
    }

    private void postError(AuthCallback callback, String message) {
        mainHandler.post(() -> callback.onError(message));
    }
}
