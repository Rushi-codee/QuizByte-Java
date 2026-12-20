package com.example.quizbyte.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;

import com.example.quizbyte.R;
import com.example.quizbyte.data.entity.User;
import com.example.quizbyte.util.FirestoreProfileMapper;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

public class FirestoreProfileSyncTest {

    @Rule
    public final InstantTaskExecutorRule instantRule = new InstantTaskExecutorRule();

    private static final Executor DIRECT = Runnable::run;

    private FakeAuthService authService;
    private FakeProfileCloudSource profileCloud;
    private FakeActivityCloudSource activityCloud;
    private AuthRepository authRepository;
    private ProfileRepository profileRepository;
    private final List<String> eventLog = new ArrayList<>();

    @Before
    public void setUp() {
        authService = new FakeAuthService(eventLog);
        profileCloud = new FakeProfileCloudSource(eventLog);
        activityCloud = new FakeActivityCloudSource(eventLog);

        AuthRepository.StringResolver strings = resId -> {
            if (resId == R.string.profile_saved_offline_sync) {
                return "Saved on this device. It will sync when you are online.";
            }
            if (resId == R.string.error_cloud_delete_failed) {
                return "Cloud delete failed";
            }
            if (resId == R.string.error_account_delete_auth_after_cloud_failed) {
                return "Auth delete failed after cloud delete";
            }
            if (resId == R.string.error_profile_update_failed) {
                return "Profile update failed";
            }
            return "error-" + resId;
        };

        authRepository = new AuthRepository(authService, profileCloud, DIRECT, strings);
        profileRepository = new ProfileRepository(
                null,
                authService,
                profileCloud,
                activityCloud,
                DIRECT,
                DIRECT,
                strings,
                uid -> eventLog.add("local_cleanup:" + uid)
        );
    }

    @Test
    public void register_writesProfileDocumentWithNoNulls() {
        authService.uid = "uid-reg";
        authService.email = "Ada@Example.com";

        final String[] resultUid = {null};
        authRepository.register("Ada Lovelace", "Ada@Example.com", "pass1234",
                "MIT", null, "India", new AuthRepository.AuthCallback() {
                    @Override
                    public void onSuccess(String uid) {
                        resultUid[0] = uid;
                    }

                    @Override
                    public void onError(String message) {
                    }
                });

        assertEquals("uid-reg", resultUid[0]);
        Map<String, Object> saved = profileCloud.docs.get("uid-reg");
        assertNotNull(saved);
        assertEquals("Ada Lovelace", saved.get("name"));
        assertEquals("ada@example.com", saved.get("email"));
        assertEquals("MIT", saved.get("college"));
        assertEquals("", saved.get("yearOfStudy"));
        for (Object v : saved.values()) {
            assertNotNull("Map sent to Firestore must not contain nulls", v);
        }
    }

    @Test
    public void login_whenCloudDocMissing_createsItFromAuthUser() {
        authService.uid = "uid-1";
        authService.email = "grace@example.com";
        authService.displayName = "Grace Hopper";

        final String[] resultUid = {null};
        authRepository.login("grace@example.com", "pass1234", new AuthRepository.AuthCallback() {
            @Override
            public void onSuccess(String uid) {
                resultUid[0] = uid;
            }

            @Override
            public void onError(String message) {
            }
        });

        assertEquals("uid-1", resultUid[0]);
        Map<String, Object> created = profileCloud.docs.get("uid-1");
        assertNotNull(created);
        assertEquals("Grace Hopper", created.get("name"));
        assertEquals("grace@example.com", created.get("email"));
        for (Object v : created.values()) {
            assertNotNull(v);
        }
    }

    @Test
    public void updateProfile_writesNoNulls_andRemoteFailureReportsWarning() {
        authService.uid = "uid-2";
        authService.email = "linus@example.com";

        ProfileRepository.ProfileUpdate update = new ProfileRepository.ProfileUpdate(
                "Linus",
                null,
                "CS",
                null,
                "Finland",
                null,
                "C, Linux",
                null,
                null,
                null,
                null
        );

        profileCloud.failNextSave = true;
        final String[] warning = {null};
        profileRepository.updateProfile("uid-2", 1000L, update,
                new ProfileRepository.ProfileSaveCallback() {
                    @Override
                    public void onSuccess() {
                    }

                    @Override
                    public void onSavedLocallySyncWarning(String message) {
                        warning[0] = message;
                    }

                    @Override
                    public void onError(String message) {
                    }
                });

        assertEquals("Saved on this device. It will sync when you are online.", warning[0]);

        // Retry without failure and verify map has no nulls
        profileRepository.updateProfile("uid-2", 1000L, update,
                new ProfileRepository.ProfileSaveCallback() {
                    @Override
                    public void onSuccess() {
                    }

                    @Override
                    public void onSavedLocallySyncWarning(String message) {
                    }

                    @Override
                    public void onError(String message) {
                    }
                });

        Map<String, Object> saved = profileCloud.docs.get("uid-2");
        assertNotNull(saved);
        assertEquals("Linus", saved.get("name"));
        assertEquals("CS", saved.get("branch"));
        assertEquals("", saved.get("college"));
        for (Object v : saved.values()) {
            assertNotNull(v);
        }
    }

    @Test
    public void getUserByUid_registersListenerOnObserveAndRemovesOnRemoveObserver() {
        User u = new User("uid-obs", "Ada", "ada@example.com", 500L);
        profileCloud.docs.put("uid-obs", FirestoreProfileMapper.toMap(u, 500L));

        LiveData<User> live = authRepository.getUserByUid("uid-obs");
        List<User> observed = new ArrayList<>();
        Observer<User> observer = observed::add;

        assertEquals(0, profileCloud.activeListeners);
        live.observeForever(observer);
        assertEquals(1, profileCloud.activeListeners);
        assertEquals(1, observed.size());
        assertEquals("Ada", observed.get(0).getName());

        live.removeObserver(observer);
        assertEquals(0, profileCloud.activeListeners);
        assertTrue(profileCloud.removedHandles > 0);
    }

    private static final class FakeAuthService implements AuthService {
        private final List<String> log;
        String uid = "uid-default";
        String email = "user@example.com";
        String displayName = "User";

        FakeAuthService(List<String> log) {
            this.log = log;
        }

        @Override
        public boolean isSignedIn() {
            return uid != null;
        }

        @Override
        public String getCurrentUserUid() {
            return uid;
        }

        @Override
        public String getCurrentUserEmail() {
            return email;
        }

        @Override
        public String getCurrentUserDisplayName() {
            return displayName;
        }

        @Override
        public void signUp(String name, String email, String password, AuthResultCallback cb) {
            this.displayName = name;
            this.email = email;
            cb.onSuccess();
        }

        @Override
        public void signIn(String email, String password, AuthResultCallback cb) {
            this.email = email;
            cb.onSuccess();
        }

        @Override
        public void sendPasswordReset(String email, AuthResultCallback cb) {
            cb.onSuccess();
        }

        @Override
        public void changePassword(String cur, String next, AuthResultCallback cb) {
            cb.onSuccess();
        }

        @Override
        public void reauthenticate(String password, AuthResultCallback cb) {
            log.add("auth_reauth");
            cb.onSuccess();
        }

        @Override
        public void deleteCurrentUser(AuthResultCallback cb) {
            log.add("auth_delete");
            cb.onSuccess();
        }

        @Override
        public void signOut() {
            log.add("auth_signout");
        }
    }

    private static final class FakeProfileCloudSource implements ProfileCloudSource {
        final Map<String, Map<String, Object>> docs = new HashMap<>();
        final List<String> log;
        boolean failNextSave;
        int activeListeners;
        int removedHandles;

        FakeProfileCloudSource(List<String> log) {
            this.log = log;
        }

        @Override
        public void getProfile(String uid, GetCallback callback) {
            callback.onSuccess(docs.get(uid));
        }

        @Override
        public CloudListenerHandle listenProfile(String uid, GetCallback callback) {
            activeListeners++;
            callback.onSuccess(docs.get(uid));
            return () -> {
                activeListeners = Math.max(0, activeListeners - 1);
                removedHandles++;
            };
        }

        @Override
        public void saveProfile(String uid, Map<String, Object> fields,
                                OperationCallback callback) {
            if (failNextSave) {
                failNextSave = false;
                callback.onError("offline");
                return;
            }
            docs.put(uid, new HashMap<>(fields));
            callback.onSuccess();
        }

        @Override
        public void deleteProfile(String uid, OperationCallback callback) {
            log.add("cloud_profile_delete");
            docs.remove(uid);
            callback.onSuccess();
        }
    }

    private static final class FakeActivityCloudSource implements ActivityCloudSource {
        private final List<String> log;

        FakeActivityCloudSource(List<String> log) {
            this.log = log;
        }

        @Override
        public void fetchScores(String uid, FetchCallback cb) {
            cb.onSuccess(new ArrayList<>());
        }

        @Override
        public void fetchCertificates(String uid, FetchCallback cb) {
            cb.onSuccess(new ArrayList<>());
        }

        @Override
        public void fetchBadges(String uid, FetchCallback cb) {
            cb.onSuccess(new ArrayList<>());
        }

        @Override
        public CloudListenerHandle listenScores(String uid, FetchCallback cb) {
            return () -> {
            };
        }

        @Override
        public CloudListenerHandle listenCertificates(String uid, FetchCallback cb) {
            return () -> {
            };
        }

        @Override
        public CloudListenerHandle listenBadges(String uid, FetchCallback cb) {
            return () -> {
            };
        }

        @Override
        public void saveScore(String uid, String docId, Map<String, Object> fields,
                              OperationCallback cb) {
            cb.onSuccess();
        }

        @Override
        public void saveCertificate(String uid, String docId, Map<String, Object> fields,
                                    OperationCallback cb) {
            cb.onSuccess();
        }

        @Override
        public void saveBadge(String uid, String badgeType, Map<String, Object> fields,
                              OperationCallback cb) {
            cb.onSuccess();
        }

        @Override
        public void saveAll(String uid, Map<String, Map<String, Object>> scores,
                            Map<String, Map<String, Object>> certs,
                            Map<String, Map<String, Object>> badges,
                            OperationCallback cb) {
            cb.onSuccess();
        }

        @Override
        public void deleteAll(String uid, OperationCallback cb) {
            log.add("cloud_activity_delete");
            cb.onSuccess();
        }
    }
}
