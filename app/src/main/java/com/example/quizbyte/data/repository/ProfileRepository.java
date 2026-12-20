package com.example.quizbyte.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.example.quizbyte.R;
import com.example.quizbyte.data.entity.User;
import com.example.quizbyte.data.question.SeenQuestionStore;
import com.example.quizbyte.util.AppExecutors;
import com.example.quizbyte.util.FirestoreProfileMapper;
import com.example.quizbyte.util.ProfilePhotoHelper;
import com.example.quizbyte.util.SessionManager;
import com.example.quizbyte.util.Validator;

import java.io.File;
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
        void clear(String uid);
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
    private final AuthService authService;
    private final ProfileCloudSource profileCloudSource;
    private final ActivityCloudSource activityCloudSource;
    private final Executor ioExecutor;
    private final Executor mainExecutor;
    private final AuthRepository.StringResolver strings;
    private final LocalSessionCleanup localCleanup;

    public ProfileRepository(Context context) {
        this(
                context.getApplicationContext(),
                new FirebaseAuthService(),
                new FirestoreProfileSource(),
                new FirestoreActivitySource(),
                AppExecutors.diskIO,
                new Handler(Looper.getMainLooper())::post,
                context.getApplicationContext()::getString,
                uid -> {
                    Context appCtx = context.getApplicationContext();
                    ProfilePhotoHelper.deletePhoto(appCtx, uid,
                            ProfilePhotoHelper.getPhotoPath(appCtx, uid));
                    File certDir = new File(appCtx.getFilesDir(), "certificates");
                    File[] files = certDir.listFiles();
                    if (files != null) {
                        for (File f : files) {
                            if (f.isFile() && f.getName().endsWith(".pdf")) {
                                //noinspection ResultOfMethodCallIgnored
                                f.delete();
                            }
                        }
                    }
                    new SessionManager(appCtx).clear();
                    new SeenQuestionStore(appCtx).clearForUser(uid);
                }
        );
    }

    public ProfileRepository(Context appContext,
                             AuthService authService,
                             ProfileCloudSource profileCloudSource,
                             ActivityCloudSource activityCloudSource,
                             Executor ioExecutor,
                             Executor mainExecutor,
                             AuthRepository.StringResolver strings,
                             LocalSessionCleanup localCleanup) {
        this.appContext = appContext;
        this.authService = authService;
        this.profileCloudSource = profileCloudSource;
        this.activityCloudSource = activityCloudSource;
        this.ioExecutor = ioExecutor;
        this.mainExecutor = mainExecutor;
        this.strings = strings;
        this.localCleanup = localCleanup;
    }

    public void updateProfile(String uid, long createdAt, ProfileUpdate update,
                              ProfileSaveCallback callback) {
        if (uid == null || uid.trim().isEmpty() || update == null) {
            mainExecutor.execute(() -> callback.onError(
                    strings.get(R.string.error_profile_update_failed)));
            return;
        }

        if (appContext != null) {
            if (update.photoPath != null && !update.photoPath.trim().isEmpty()) {
                ProfilePhotoHelper.savePhotoPath(appContext, uid, update.photoPath);
            } else {
                ProfilePhotoHelper.clearPhotoPath(appContext, uid);
            }
        }

        String firebaseEmail = Validator.normalizeEmail(authService.getCurrentUserEmail());
        User user = new User();
        user.setUid(uid);
        user.setName(update.name != null ? update.name.trim() : "");
        user.setEmail(firebaseEmail);
        user.setCreatedAt(createdAt > 0 ? createdAt : System.currentTimeMillis());
        user.setCollege(Validator.trimToNull(update.college));
        user.setBranch(Validator.trimToNull(update.branch));
        user.setYearOfStudy(Validator.trimToNull(update.yearOfStudy));
        user.setCountry(Validator.trimToNull(update.country));
        user.setPhone(Validator.trimToNull(update.phone));
        user.setInterests(Validator.normalizeInterests(update.interests));
        user.setBio(Validator.trimToNull(update.bio));
        user.setGithubUrl(Validator.trimToNull(update.githubUrl));
        user.setLinkedinUrl(Validator.trimToNull(update.linkedinUrl));

        Map<String, Object> fields =
                FirestoreProfileMapper.toMap(user, System.currentTimeMillis());
        profileCloudSource.saveProfile(uid, fields, new ProfileCloudSource.OperationCallback() {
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
    }

    public void changePassword(String currentPassword,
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

    public void deleteAccount(String uid, String password, ActionCallback callback) {
        if (password == null || password.isEmpty()) {
            postError(callback, strings.get(R.string.error_account_password_incorrect));
            return;
        }
        String effectiveUid = uid != null && !uid.trim().isEmpty()
                ? uid
                : authService.getCurrentUserUid();
        if (effectiveUid == null || effectiveUid.trim().isEmpty()) {
            postError(callback, strings.get(R.string.error_account_delete_failed));
            return;
        }

        // 1. Re-authenticate with password
        authService.reauthenticate(password, new AuthService.AuthResultCallback() {
            @Override
            public void onSuccess() {
                // 2. Delete subcollections (scores, certificates, badges) in batches
                activityCloudSource.deleteAll(effectiveUid,
                        new ActivityCloudSource.OperationCallback() {
                            @Override
                            public void onSuccess() {
                                deleteProfileDocThenAuthThenLocal(effectiveUid, callback);
                            }

                            @Override
                            public void onError(String message) {
                                postError(callback, strings.get(R.string.error_cloud_delete_failed));
                            }
                        });
            }

            @Override
            public void onError(int messageRes) {
                postError(callback, strings.get(messageRes));
            }
        });
    }

    private void deleteProfileDocThenAuthThenLocal(String uid, ActionCallback callback) {
        // 3. Delete users/{uid} profile document
        profileCloudSource.deleteProfile(uid, new ProfileCloudSource.OperationCallback() {
            @Override
            public void onSuccess() {
                // 4. Delete Firebase user
                authService.deleteCurrentUser(new AuthService.AuthResultCallback() {
                    @Override
                    public void onSuccess() {
                        // 5. Clear local files, photo path, seen store, and session
                        ioExecutor.execute(() -> {
                            try {
                                if (localCleanup != null) {
                                    localCleanup.clear(uid);
                                }
                                postSuccess(callback);
                            } catch (Exception e) {
                                postError(callback,
                                        strings.get(R.string.error_account_delete_failed));
                            }
                        });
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
