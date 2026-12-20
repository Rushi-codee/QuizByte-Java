package com.example.quizbyte.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.quizbyte.R;
import com.example.quizbyte.data.dao.CertificateDao;
import com.example.quizbyte.data.dao.UserDao;
import com.example.quizbyte.data.entity.Certificate;
import com.example.quizbyte.data.entity.User;
import com.example.quizbyte.util.FirestoreProfileMapper;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

public class FirestoreProfileSyncTest {

    private static final Executor DIRECT = Runnable::run;

    private InMemoryUserDao userDao;
    private FakeAuthService authService;
    private FakeProfileCloudSource cloudSource;
    private AuthRepository authRepository;
    private ProfileRepository profileRepository;
    private final List<String> eventLog = new ArrayList<>();

    @Before
    public void setUp() {
        userDao = new InMemoryUserDao();
        authService = new FakeAuthService(eventLog);
        cloudSource = new FakeProfileCloudSource(eventLog);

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
            return "error-" + resId;
        };

        authRepository = new AuthRepository(
                userDao, authService, cloudSource, DIRECT, DIRECT, strings);

        CertificateDao emptyCertDao = new EmptyCertificateDao();
        profileRepository = new ProfileRepository(
                userDao,
                emptyCertDao,
                authService,
                cloudSource,
                DIRECT,
                DIRECT,
                strings,
                (userId, photoPath, certs) -> eventLog.add("local_cleanup")
        );
    }

    @Test
    public void login_whenCloudDocumentMissing_createsItFromLocalDataWithoutNulls() {
        User local = new User("Ada", "ada@example.com", "h", "s", 1234L);
        local.setCollege("MIT");
        int localId = (int) userDao.insert(local);
        authService.uid = "uid-1";
        authService.email = "ada@example.com";

        final int[] loggedInId = {-1};
        authRepository.login("ada@example.com", "pass1234", new AuthRepository.AuthCallback() {
            @Override
            public void onSuccess(int userId) {
                loggedInId[0] = userId;
            }

            @Override
            public void onError(String message) {
            }
        });

        assertEquals(localId, loggedInId[0]);
        Map<String, Object> saved = cloudSource.docs.get("uid-1");
        assertNotNull(saved);
        assertEquals("Ada", saved.get("name"));
        assertEquals("MIT", saved.get("college"));
        for (Object v : saved.values()) {
            assertNotNull(v);
        }
    }

    @Test
    public void login_whenCloudDocumentPresent_updatesLocalRowWithoutTouchingPhotoPath() {
        User local = new User("Old Name", "ada@example.com", "h", "s", 1234L);
        local.setPhotoPath("/local/avatar.jpg");
        int localId = (int) userDao.insert(local);

        authService.uid = "uid-1";
        authService.email = "ada@example.com";

        User cloudUser = new User("New Cloud Name", "ada@example.com", "x", "y", 1234L);
        cloudUser.setCollege("Oxford");
        cloudSource.docs.put("uid-1", FirestoreProfileMapper.toMap(cloudUser, 5000L));

        authRepository.login("ada@example.com", "pass1234", new AuthRepository.AuthCallback() {
            @Override
            public void onSuccess(int userId) {
            }

            @Override
            public void onError(String message) {
            }
        });

        User updated = userDao.getByIdSync(localId);
        assertEquals("New Cloud Name", updated.getName());
        assertEquals("Oxford", updated.getCollege());
        assertEquals("/local/avatar.jpg", updated.getPhotoPath());
    }

    @Test
    public void editProfile_savesLocallyThenRemotely_andOfflineFailureKeepsLocalEdit() {
        User local = new User("Ada", "ada@example.com", "h", "s", 1234L);
        int localId = (int) userDao.insert(local);
        authService.uid = "uid-1";
        authService.email = "ada@example.com";

        // 1. Remote succeeds
        ProfileRepository.ProfileUpdate update1 = new ProfileRepository.ProfileUpdate(
                "Ada Updated", "Cambridge", "CS", "4th year", "United Kingdom",
                "+441234567", "Java, Go", "Bio", "/local/p.jpg",
                "https://github.com/ada", "");
        final boolean[] successCalled = {false};
        profileRepository.updateProfile(localId, update1, new ProfileRepository.ProfileSaveCallback() {
            @Override
            public void onSuccess() {
                successCalled[0] = true;
            }

            @Override
            public void onSavedLocallySyncWarning(String message) {
            }

            @Override
            public void onError(String message) {
            }
        });
        assertTrue(successCalled[0]);
        assertEquals("Cambridge", cloudSource.docs.get("uid-1").get("college"));

        // 2. Remote fails -> local edit kept and offline message reported
        cloudSource.failNextSave = true;
        ProfileRepository.ProfileUpdate update2 = new ProfileRepository.ProfileUpdate(
                "Ada Offline", "Stanford", "AI", "Postgraduate", "United States",
                "", "", "", "/local/p.jpg", "", "");
        final String[] offlineMsg = {null};
        profileRepository.updateProfile(localId, update2, new ProfileRepository.ProfileSaveCallback() {
            @Override
            public void onSuccess() {
            }

            @Override
            public void onSavedLocallySyncWarning(String message) {
                offlineMsg[0] = message;
            }

            @Override
            public void onError(String message) {
            }
        });
        assertEquals("Saved on this device. It will sync when you are online.", offlineMsg[0]);
        assertEquals("Ada Offline", userDao.getByIdSync(localId).getName());
        assertEquals("Stanford", userDao.getByIdSync(localId).getCollege());
    }

    @Test
    public void deleteAccount_executesCloudDeleteThenAuthDeleteThenLocalDelete() {
        User local = new User("Ada", "ada@example.com", "h", "s", 1234L);
        int localId = (int) userDao.insert(local);
        authService.uid = "uid-1";
        authService.email = "ada@example.com";
        cloudSource.docs.put("uid-1", FirestoreProfileMapper.toMap(local, 1234L));
        eventLog.clear();

        final boolean[] deleted = {false};
        profileRepository.deleteAccount(localId, "pass1234", new ProfileRepository.ActionCallback() {
            @Override
            public void onSuccess() {
                deleted[0] = true;
            }

            @Override
            public void onError(String message) {
            }
        });

        assertTrue(deleted[0]);
        assertEquals(Arrays.asList("reauth", "cloud_delete", "auth_delete", "local_cleanup"),
                eventLog);
    }

    @Test
    public void deleteAccount_whenCloudDeleteFails_doesNotDeleteAuthOrLocal() {
        User local = new User("Ada", "ada@example.com", "h", "s", 1234L);
        int localId = (int) userDao.insert(local);
        authService.uid = "uid-1";
        authService.email = "ada@example.com";
        cloudSource.failNextDelete = true;
        eventLog.clear();

        final String[] err = {null};
        profileRepository.deleteAccount(localId, "pass1234", new ProfileRepository.ActionCallback() {
            @Override
            public void onSuccess() {
            }

            @Override
            public void onError(String message) {
                err[0] = message;
            }
        });

        assertNotNull(err[0]);
        assertNotNull(userDao.getByIdSync(localId));
        assertFalse(eventLog.contains("auth_delete"));
        assertFalse(eventLog.contains("local_cleanup"));
    }

    private static class InMemoryUserDao implements UserDao {
        private final Map<Integer, User> byId = new HashMap<>();
        private int seq = 1;

        @Override
        public long insert(User user) {
            int id = seq++;
            user.setId(id);
            byId.put(id, user);
            return id;
        }

        @Override
        public void update(User user) {
            byId.put(user.getId(), user);
        }

        @Override
        public void delete(User user) {
            byId.remove(user.getId());
        }

        @Override
        public User getByEmail(String email) {
            for (User u : byId.values()) {
                if (email.equals(u.getEmail())) {
                    return u;
                }
            }
            return null;
        }

        @Override
        public LiveData<User> getById(int id) {
            return new MutableLiveData<>(byId.get(id));
        }

        @Override
        public User getByIdSync(int id) {
            return byId.get(id);
        }

        @Override
        public int countByEmail(String email) {
            return getByEmail(email) != null ? 1 : 0;
        }
    }

    private static class EmptyCertificateDao implements CertificateDao {
        @Override
        public long insert(Certificate certificate) {
            return 0;
        }

        @Override
        public LiveData<List<Certificate>> getCertificatesForUser(int userId) {
            return new MutableLiveData<>(Collections.emptyList());
        }

        @Override
        public List<Certificate> getCertificatesForUserSync(int userId) {
            return Collections.emptyList();
        }

        @Override
        public LiveData<Certificate> getByIdForUser(int certificateId, int userId) {
            return new MutableLiveData<>(null);
        }

        @Override
        public Certificate getByIdForUserSync(int certificateId, int userId) {
            return null;
        }
    }

    private static class FakeAuthService implements AuthService {
        String uid;
        String email;
        String displayName;
        private final List<String> log;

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
        public void signUp(String name, String email, String password, AuthResultCallback callback) {
            this.email = email;
            this.displayName = name;
            callback.onSuccess();
        }

        @Override
        public void signIn(String email, String password, AuthResultCallback callback) {
            this.email = email;
            callback.onSuccess();
        }

        @Override
        public void sendPasswordReset(String email, AuthResultCallback callback) {
            callback.onSuccess();
        }

        @Override
        public void changePassword(String currentPassword, String newPassword,
                                   AuthResultCallback callback) {
            callback.onSuccess();
        }

        @Override
        public void reauthenticate(String password, AuthResultCallback callback) {
            log.add("reauth");
            callback.onSuccess();
        }

        @Override
        public void deleteCurrentUser(AuthResultCallback callback) {
            log.add("auth_delete");
            uid = null;
            callback.onSuccess();
        }

        @Override
        public void signOut() {
            uid = null;
        }
    }

    private static class FakeProfileCloudSource implements ProfileCloudSource {
        final Map<String, Map<String, Object>> docs = new HashMap<>();
        boolean failNextSave = false;
        boolean failNextDelete = false;
        private final List<String> log;

        FakeProfileCloudSource(List<String> log) {
            this.log = log;
        }

        @Override
        public void getProfile(String uid, GetCallback callback) {
            callback.onSuccess(docs.get(uid));
        }

        @Override
        public void saveProfile(String uid, Map<String, Object> fields, OperationCallback callback) {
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
            if (failNextDelete) {
                failNextDelete = false;
                callback.onError("offline");
                return;
            }
            log.add("cloud_delete");
            docs.remove(uid);
            callback.onSuccess();
        }
    }
}
