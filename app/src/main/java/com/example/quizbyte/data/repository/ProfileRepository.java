package com.example.quizbyte.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.example.quizbyte.R;
import com.example.quizbyte.data.AppDatabase;
import com.example.quizbyte.data.dao.CertificateDao;
import com.example.quizbyte.data.dao.UserDao;
import com.example.quizbyte.data.entity.Certificate;
import com.example.quizbyte.data.entity.User;
import com.example.quizbyte.data.question.SeenQuestionStore;
import com.example.quizbyte.util.CertificateRules;
import com.example.quizbyte.util.ProfilePhotoHelper;
import com.example.quizbyte.util.SessionManager;
import com.example.quizbyte.util.Validator;

import java.io.File;
import java.util.List;

public class ProfileRepository {

    public interface ActionCallback {
        void onSuccess();
        void onError(String message);
    }

    public static class ProfileUpdate {
        public final String name;
        public final String college;
        public final String branch;
        public final String yearOfStudy;
        public final String country;
        public final String phone;
        public final String interests;
        public final String bio;
        public final String photoPath;
        public final String githubUrl;
        public final String linkedinUrl;

        public ProfileUpdate(String name,
                             String college,
                             String branch,
                             String yearOfStudy,
                             String country,
                             String phone,
                             String interests,
                             String bio,
                             String photoPath,
                             String githubUrl,
                             String linkedinUrl) {
            this.name = name;
            this.college = college;
            this.branch = branch;
            this.yearOfStudy = yearOfStudy;
            this.country = country;
            this.phone = phone;
            this.interests = interests;
            this.bio = bio;
            this.photoPath = photoPath;
            this.githubUrl = githubUrl;
            this.linkedinUrl = linkedinUrl;
        }
    }

    private final Context appContext;
    private final UserDao userDao;
    private final CertificateDao certificateDao;
    private final SessionManager sessionManager;
    private final SeenQuestionStore seenQuestionStore;
    private final AuthService authService;
    private final Handler mainHandler;

    public ProfileRepository(Context context) {
        this(
                context,
                AppDatabase.getInstance(context).userDao(),
                AppDatabase.getInstance(context).certificateDao(),
                new SessionManager(context),
                new SeenQuestionStore(context),
                new FirebaseAuthService()
        );
    }

    public ProfileRepository(Context context,
                             UserDao userDao,
                             CertificateDao certificateDao,
                             SessionManager sessionManager,
                             SeenQuestionStore seenQuestionStore,
                             AuthService authService) {
        this.appContext = context.getApplicationContext();
        this.userDao = userDao;
        this.certificateDao = certificateDao;
        this.sessionManager = sessionManager;
        this.seenQuestionStore = seenQuestionStore;
        this.authService = authService;
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public void updateProfile(int userId, ProfileUpdate update, ActionCallback callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                User user = userDao.getByIdSync(userId);
                if (user == null || update == null) {
                    postError(callback,
                            appContext.getString(R.string.error_profile_update_failed));
                    return;
                }
                String trimmedName = update.name != null ? update.name.trim() : "";
                if (!trimmedName.isEmpty()) {
                    user.setName(trimmedName);
                }
                user.setCollege(Validator.trimToNull(update.college));
                user.setBranch(Validator.trimToNull(update.branch));
                user.setYearOfStudy(Validator.trimToNull(update.yearOfStudy));
                user.setCountry(Validator.trimToNull(update.country));
                user.setPhone(Validator.trimToNull(update.phone));
                user.setInterests(Validator.normalizeInterests(update.interests));
                user.setBio(Validator.trimToNull(update.bio));
                user.setPhotoPath(Validator.trimToNull(update.photoPath));
                user.setGithubUrl(Validator.trimToNull(update.githubUrl));
                user.setLinkedinUrl(Validator.trimToNull(update.linkedinUrl));

                userDao.update(user);
                postSuccess(callback);
            } catch (Exception e) {
                postError(callback, appContext.getString(R.string.error_profile_update_failed));
            }
        });
    }

    public void changePassword(int userId,
                               String currentPassword,
                               String newPassword,
                               ActionCallback callback) {
        if (currentPassword == null || currentPassword.isEmpty()) {
            postError(callback, appContext.getString(R.string.error_current_password_required));
            return;
        }
        String passwordError = Validator.validatePassword(appContext, newPassword);
        if (passwordError != null) {
            postError(callback, passwordError);
            return;
        }

        authService.changePassword(currentPassword, newPassword,
                new AuthService.AuthResultCallback() {
                    @Override
                    public void onSuccess() {
                        postSuccess(callback);
                    }

                    @Override
                    public void onError(int messageRes) {
                        postError(callback, appContext.getString(messageRes));
                    }
                });
    }

    public void deleteAccount(int userId, String password, ActionCallback callback) {
        if (password == null || password.isEmpty()) {
            postError(callback, appContext.getString(R.string.error_account_password_incorrect));
            return;
        }

        authService.reauthenticateAndDelete(password, new AuthService.AuthResultCallback() {
            @Override
            public void onSuccess() {
                AppDatabase.databaseWriteExecutor.execute(() -> {
                    try {
                        User user = userDao.getByIdSync(userId);
                        if (user != null) {
                            String photoPath = user.getPhotoPath();
                            List<Certificate> certificates =
                                    certificateDao.getCertificatesForUserSync(userId);

                            userDao.delete(user);

                            ProfilePhotoHelper.deletePhoto(appContext, userId, photoPath);
                            if (certificates != null) {
                                File certDir = new File(appContext.getFilesDir(), "certificates");
                                for (Certificate cert : certificates) {
                                    File pdf = new File(certDir,
                                            CertificateRules.formatCertificateId(cert.getId())
                                                    + ".pdf");
                                    if (pdf.exists()) {
                                        //noinspection ResultOfMethodCallIgnored
                                        pdf.delete();
                                    }
                                }
                            }
                        }
                        sessionManager.clear();
                        seenQuestionStore.clearForUser(userId);
                        postSuccess(callback);
                    } catch (Exception e) {
                        postError(callback,
                                appContext.getString(R.string.error_account_delete_failed));
                    }
                });
            }

            @Override
            public void onError(int messageRes) {
                postError(callback, appContext.getString(messageRes));
            }
        });
    }

    private void postSuccess(ActionCallback callback) {
        if (callback != null) {
            mainHandler.post(callback::onSuccess);
        }
    }

    private void postError(ActionCallback callback, String message) {
        if (callback != null) {
            mainHandler.post(() -> callback.onError(message));
        }
    }
}
