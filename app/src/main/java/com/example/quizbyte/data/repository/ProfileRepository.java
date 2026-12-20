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
import com.example.quizbyte.util.FirestoreProfileMapper;
import com.example.quizbyte.util.ProfilePhotoHelper;
import com.example.quizbyte.util.SessionManager;
import com.example.quizbyte.util.Validator;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

public class ProfileRepository {

    public interface ActionCallback {
        void onSuccess();
        void onError(String message);
    }

    public interface ProfileSaveCallback {
        void onSuccess();
        void onSavedLocallySyncWarning(String message);
        void onError(String message);
    }

    public interface LocalSessionCleanup {
        void clear(int userId, String photoPath, List<Certificate> certificates);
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

    private final UserDao userDao;
    private final CertificateDao certificateDao;
    private final AuthService authService;
    private final ProfileCloudSource profileCloudSource;
    private final ActivityCloudSource activityCloudSource;
    private final Executor ioExecutor;
    private final Executor mainExecutor;
    private final AuthRepository.StringResolver strings;
    private final LocalSessionCleanup localCleanup;

    public ProfileRepository(Context context) {
        this(
                context,
                AppDatabase.getInstance(context).userDao(),
                AppDatabase.getInstance(context).certificateDao(),
                new SessionManager(context),
                new SeenQuestionStore(context),
                new FirebaseAuthService(),
                new FirestoreProfileSource(),
                new FirestoreActivitySource()
        );
    }

    public ProfileRepository(Context context,
                             UserDao userDao,
                             CertificateDao certificateDao,
                             SessionManager sessionManager,
                             SeenQuestionStore seenQuestionStore,
                             AuthService authService,
                             ProfileCloudSource profileCloudSource) {
        this(context, userDao, certificateDao, sessionManager, seenQuestionStore,
                authService, profileCloudSource, new FirestoreActivitySource());
    }

    public ProfileRepository(Context context,
                             UserDao userDao,
                             CertificateDao certificateDao,
                             SessionManager sessionManager,
                             SeenQuestionStore seenQuestionStore,
                             AuthService authService,
                             ProfileCloudSource profileCloudSource,
                             ActivityCloudSource activityCloudSource) {
        this(
                userDao,
                certificateDao,
                authService,
                profileCloudSource,
                activityCloudSource,
                AppDatabase.databaseWriteExecutor,
                new Handler(Looper.getMainLooper())::post,
                context.getApplicationContext()::getString,
                (userId, photoPath, certificates) -> {
                    Context appCtx = context.getApplicationContext();
                    ProfilePhotoHelper.deletePhoto(appCtx, userId, photoPath);
                    if (certificates != null) {
                        File certDir = new File(appCtx.getFilesDir(), "certificates");
                        for (Certificate cert : certificates) {
                            File pdf = new File(certDir,
                                    CertificateRules.formatCertificateId(cert.getId()) + ".pdf");
                            if (pdf.exists()) {
                                //noinspection ResultOfMethodCallIgnored
                                pdf.delete();
                            }
                        }
                    }
                    sessionManager.clear();
                    seenQuestionStore.clearForUser(userId);
                    ActivitySyncManager.getInstance(appCtx).resetSession();
                }
        );
    }

    public ProfileRepository(UserDao userDao,
                             CertificateDao certificateDao,
                             AuthService authService,
                             ProfileCloudSource profileCloudSource,
                             Executor ioExecutor,
                             Executor mainExecutor,
                             AuthRepository.StringResolver strings,
                             LocalSessionCleanup localCleanup) {
        this(userDao, certificateDao, authService, profileCloudSource, null,
                ioExecutor, mainExecutor, strings, localCleanup);
    }

    public ProfileRepository(UserDao userDao,
                             CertificateDao certificateDao,
                             AuthService authService,
                             ProfileCloudSource profileCloudSource,
                             ActivityCloudSource activityCloudSource,
                             Executor ioExecutor,
                             Executor mainExecutor,
                             AuthRepository.StringResolver strings,
                             LocalSessionCleanup localCleanup) {
        this.userDao = userDao;
        this.certificateDao = certificateDao;
        this.authService = authService;
        this.profileCloudSource = profileCloudSource;
        this.activityCloudSource = activityCloudSource;
        this.ioExecutor = ioExecutor;
        this.mainExecutor = mainExecutor;
        this.strings = strings;
        this.localCleanup = localCleanup;
    }

    public void updateProfile(int userId, ProfileUpdate update, ProfileSaveCallback callback) {
        ioExecutor.execute(() -> {
            try {
                User user = userDao.getByIdSync(userId);
                if (user == null || update == null) {
                    mainExecutor.execute(() -> callback.onError(
                            strings.get(R.string.error_profile_update_failed)));
                    return;
                }
                String trimmedName = update.name != null ? update.name.trim() : "";
                if (!trimmedName.isEmpty()) {
                    user.setName(trimmedName);
                }
                String firebaseEmail = authService.getCurrentUserEmail();
                if (firebaseEmail != null && !firebaseEmail.trim().isEmpty()) {
                    user.setEmail(Validator.normalizeEmail(firebaseEmail));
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

                String uid = authService.getCurrentUserUid();
                if (uid == null || profileCloudSource == null) {
                    mainExecutor.execute(() -> callback.onSavedLocallySyncWarning(
                            strings.get(R.string.profile_saved_offline_sync)));
                    return;
                }

                Map<String, Object> fields =
                        FirestoreProfileMapper.toMap(user, System.currentTimeMillis());
                profileCloudSource.saveProfile(uid, fields,
                        new ProfileCloudSource.OperationCallback() {
                            @Override
                            public void onSuccess() {
                                mainExecutor.execute(callback::onSuccess);
                            }

                            @Override
                            public void onError(String message) {
                                mainExecutor.execute(() -> callback.onSavedLocallySyncWarning(
                                        strings.get(R.string.profile_saved_offline_sync)));
                            }
                        });
            } catch (Exception e) {
                mainExecutor.execute(() -> callback.onError(
                        strings.get(R.string.error_profile_update_failed)));
            }
        });
    }

    public void changePassword(int userId,
                               String currentPassword,
                               String newPassword,
                               ActionCallback callback) {
        if (currentPassword == null || currentPassword.isEmpty()) {
            postError(callback, strings.get(R.string.error_current_password_required));
            return;
        }
        String passwordError = Validator.validatePassword(null, newPassword);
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
                        postError(callback, strings.get(messageRes));
                    }
                });
    }

    public void deleteAccount(int userId, String password, ActionCallback callback) {
        if (password == null || password.isEmpty()) {
            postError(callback, strings.get(R.string.error_account_password_incorrect));
            return;
        }
        String uid = authService.getCurrentUserUid();
        if (uid == null) {
            postError(callback, strings.get(R.string.error_account_delete_failed));
            return;
        }

        // 1. Re-authenticate with password
        authService.reauthenticate(password, new AuthService.AuthResultCallback() {
            @Override
            public void onSuccess() {
                // 2. Delete subcollections (scores, certificates, badges) first
                if (activityCloudSource != null) {
                    activityCloudSource.deleteAll(uid, new ActivityCloudSource.OperationCallback() {
                        @Override
                        public void onSuccess() {
                            deleteProfileDocThenAuthThenLocal(uid, userId, callback);
                        }

                        @Override
                        public void onError(String message) {
                            postError(callback, strings.get(R.string.error_cloud_delete_failed));
                        }
                    });
                } else {
                    deleteProfileDocThenAuthThenLocal(uid, userId, callback);
                }
            }

            @Override
            public void onError(int messageRes) {
                postError(callback, strings.get(messageRes));
            }
        });
    }

    private void deleteProfileDocThenAuthThenLocal(String uid,
                                                   int userId,
                                                   ActionCallback callback) {
        // 3. Delete users/{uid} profile document
        profileCloudSource.deleteProfile(uid, new ProfileCloudSource.OperationCallback() {
            @Override
            public void onSuccess() {
                // 4. Delete Firebase user
                authService.deleteCurrentUser(new AuthService.AuthResultCallback() {
                    @Override
                    public void onSuccess() {
                        // 5. Delete local Room data and files
                        deleteLocalUserData(userId, callback);
                    }

                    @Override
                    public void onError(int messageRes) {
                        postError(callback, strings.get(messageRes));
                    }
                });
            }

            @Override
            public void onError(String message) {
                postError(callback, strings.get(R.string.error_cloud_delete_failed));
            }
        });
    }

    private void deleteLocalUserData(int userId, ActionCallback callback) {
        ioExecutor.execute(() -> {
            try {
                User user = userDao.getByIdSync(userId);
                String photoPath = user != null ? user.getPhotoPath() : null;
                List<Certificate> certificates =
                        certificateDao.getCertificatesForUserSync(userId);
                if (user != null) {
                    userDao.delete(user);
                }
                if (localCleanup != null) {
                    localCleanup.clear(userId, photoPath, certificates);
                }
                postSuccess(callback);
            } catch (Exception e) {
                postError(callback, strings.get(R.string.error_account_delete_failed));
            }
        });
    }

    private void postSuccess(ActionCallback callback) {
        if (callback != null) {
            mainExecutor.execute(callback::onSuccess);
        }
    }

    private void postError(ActionCallback callback, String message) {
        if (callback != null) {
            mainExecutor.execute(() -> callback.onError(message));
        }
    }
}
