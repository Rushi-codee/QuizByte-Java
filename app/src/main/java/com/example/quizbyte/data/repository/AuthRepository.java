package com.example.quizbyte.data.repository;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import com.example.quizbyte.R;
import com.example.quizbyte.data.AppDatabase;
import com.example.quizbyte.data.dao.UserDao;
import com.example.quizbyte.data.entity.User;
import com.example.quizbyte.util.PasswordHasher;
import com.example.quizbyte.util.Validator;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class AuthRepository {

    public interface AuthCallback {
        void onSuccess(int userId);
        void onError(String message);
    }

    private final Context appContext;
    private final UserDao userDao;
    private final Handler mainHandler;

    public AuthRepository(Context context) {
        this(context, AppDatabase.getInstance(context).userDao());
    }

    public AuthRepository(Context context, UserDao userDao) {
        this.appContext = context.getApplicationContext();
        this.userDao = userDao;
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

        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                if (userDao.countByEmail(normalizedEmail) > 0) {
                    postError(callback, appContext.getString(R.string.error_email_already_exists));
                    return;
                }

                String salt = PasswordHasher.generateSalt();
                String hash = PasswordHasher.hash(password, salt);
                User user = new User(
                        trimmedName,
                        normalizedEmail,
                        hash,
                        salt,
                        System.currentTimeMillis()
                );
                user.setCollege(trimmedCollege);
                user.setYearOfStudy(trimmedYear);
                user.setCountry(trimmedCountry);

                long newId = userDao.insert(user);
                if (newId > 0) {
                    postSuccess(callback, (int) newId);
                } else {
                    postError(callback, appContext.getString(R.string.error_generic_auth));
                }
            } catch (SQLiteConstraintException e) {
                postError(callback, appContext.getString(R.string.error_email_already_exists));
            } catch (Exception e) {
                postError(callback, appContext.getString(R.string.error_generic_auth));
            }
        });
    }

    public void login(String email, String password, AuthCallback callback) {
        String normalizedEmail = Validator.normalizeEmail(email);
        String invalidMessage = appContext.getString(R.string.error_invalid_credentials);

        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                User user = userDao.getByEmail(normalizedEmail);
                if (user == null || password == null) {
                    postError(callback, invalidMessage);
                    return;
                }

                String computedHash = PasswordHasher.hash(password, user.getSalt());
                boolean matches = MessageDigest.isEqual(
                        computedHash.getBytes(StandardCharsets.UTF_8),
                        user.getPasswordHash().getBytes(StandardCharsets.UTF_8)
                );

                if (matches) {
                    postSuccess(callback, user.getId());
                } else {
                    postError(callback, invalidMessage);
                }
            } catch (Exception e) {
                postError(callback, invalidMessage);
            }
        });
    }

    public LiveData<User> getUserById(int userId) {
        return userDao.getById(userId);
    }

    private void postSuccess(AuthCallback callback, int userId) {
        mainHandler.post(() -> callback.onSuccess(userId));
    }

    private void postError(AuthCallback callback, String message) {
        mainHandler.post(() -> callback.onError(message));
    }
}
