package com.example.quizbyte.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.quizbyte.R;
import com.example.quizbyte.data.dao.BadgeDao;
import com.example.quizbyte.data.dao.CertificateDao;
import com.example.quizbyte.data.dao.ScoreDao;
import com.example.quizbyte.data.dao.UserDao;
import com.example.quizbyte.data.entity.Badge;
import com.example.quizbyte.data.entity.Certificate;
import com.example.quizbyte.data.entity.Score;
import com.example.quizbyte.data.entity.User;
import com.example.quizbyte.util.BadgeRules;
import com.example.quizbyte.util.FirestoreProfileMapper;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

public class ActivitySyncAndDeleteTest {

    private static final Executor DIRECT = Runnable::run;

    private final List<String> eventLog = new ArrayList<>();
    private FakeAuthService authService;
    private FakeProfileCloudSource profileCloud;
    private FakeActivityCloudSource activityCloud;
    private InMemoryUserDao userDao;
    private InMemoryScoreDao scoreDao;
    private InMemoryCertDao certDao;
    private InMemoryBadgeDao badgeDao;

    @Before
    public void setUp() {
        authService = new FakeAuthService(eventLog);
        authService.uid = "uid-1";
        authService.email = "ada@example.com";
        profileCloud = new FakeProfileCloudSource(eventLog);
        activityCloud = new FakeActivityCloudSource(eventLog);
        userDao = new InMemoryUserDao();
        scoreDao = new InMemoryScoreDao();
        certDao = new InMemoryCertDao();
        badgeDao = new InMemoryBadgeDao();
    }

    @Test
    public void writePath_savesScoreCertAndBadgesLocallyThenRemotely_andSurvivesRemoteFailure() {
        ScoreRepository scoreRepo = new ScoreRepository(
                scoreDao, authService, activityCloud, DIRECT, DIRECT);
        CertificateRepository certRepo = new CertificateRepository(
                certDao, authService, activityCloud, DIRECT, DIRECT);
        BadgeRepository badgeRepo = new BadgeRepository(
                badgeDao, scoreDao, authService, activityCloud, DIRECT, DIRECT);

        // Remote fails on score save -> local row still saved and callback still succeeds
        activityCloud.failNextWrite = true;
        final long[] savedId = {-1};
        scoreRepo.saveScore(1, "Python", "HARD", 9, 10, new ScoreRepository.SaveCallback() {
            @Override
            public void onSuccess(long scoreId) {
                savedId[0] = scoreId;
            }

            @Override
            public void onError(String message) {
            }
        });
        assertTrue(savedId[0] > 0);
        assertEquals(1, scoreDao.getScoresForUserSync(1).size());

        // Certificate and badges write locally and remotely
        certRepo.issueIfEligible(1, "Python", 90.0, null);
        badgeRepo.evaluateAndAward(1, null);
        assertEquals(1, certDao.getCertificatesForUserSync(1).size());
        assertEquals(1, activityCloud.certs.size());
        assertTrue(badgeDao.hasBadge(1, BadgeRules.FIRST_QUIZ));
        assertTrue(activityCloud.badges.containsKey(BadgeRules.FIRST_QUIZ));
    }

    @Test
    public void deleteAccount_deletesActivitySubcollectionsThenProfileThenAuthThenLocal() {
        User local = new User("Ada", "ada@example.com", "h", "s", 1000L);
        int localId = (int) userDao.insert(local);
        profileCloud.docs.put("uid-1", FirestoreProfileMapper.toMap(local, 1000L));

        ProfileRepository repo = new ProfileRepository(
                userDao,
                certDao,
                authService,
                profileCloud,
                activityCloud,
                DIRECT,
                DIRECT,
                resId -> "err-" + resId,
                (userId, photoPath, certs) -> eventLog.add("local_cleanup")
        );

        final boolean[] ok = {false};
        repo.deleteAccount(localId, "pass1234", new ProfileRepository.ActionCallback() {
            @Override
            public void onSuccess() {
                ok[0] = true;
            }

            @Override
            public void onError(String message) {
            }
        });

        assertTrue(ok[0]);
        assertEquals(
                Arrays.asList("reauth", "activity_delete_all", "cloud_delete",
                        "auth_delete", "local_cleanup"),
                eventLog);
    }

    @Test
    public void deleteAccount_stopsIfActivityCloudDeleteFails() {
        User local = new User("Ada", "ada@example.com", "h", "s", 1000L);
        int localId = (int) userDao.insert(local);
        activityCloud.failNextDelete = true;

        ProfileRepository repo = new ProfileRepository(
                userDao,
                certDao,
                authService,
                profileCloud,
                activityCloud,
                DIRECT,
                DIRECT,
                resId -> "err-" + resId,
                (userId, photoPath, certs) -> eventLog.add("local_cleanup")
        );

        final String[] err = {null};
        repo.deleteAccount(localId, "pass1234", new ProfileRepository.ActionCallback() {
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
        assertFalse(eventLog.contains("cloud_delete"));
        assertFalse(eventLog.contains("auth_delete"));
        assertFalse(eventLog.contains("local_cleanup"));
    }

    private static class InMemoryUserDao implements UserDao {
        private final Map<Integer, User> map = new HashMap<>();
        private int seq = 1;

        @Override
        public long insert(User user) {
            int id = seq++;
            user.setId(id);
            map.put(id, user);
            return id;
        }

        @Override
        public void update(User user) {
            map.put(user.getId(), user);
        }

        @Override
        public void delete(User user) {
            map.remove(user.getId());
        }

        @Override
        public User getByEmail(String email) {
            return null;
        }

        @Override
        public LiveData<User> getById(int id) {
            return new MutableLiveData<>(map.get(id));
        }

        @Override
        public User getByIdSync(int id) {
            return map.get(id);
        }

        @Override
        public int countByEmail(String email) {
            return 0;
        }
    }

    private static class InMemoryScoreDao implements ScoreDao {
        private final List<Score> items = new ArrayList<>();
        private int seq = 1;

        @Override
        public long insert(Score score) {
            score.setId(seq++);
            items.add(score);
            return score.getId();
        }

        @Override
        public LiveData<List<Score>> getScoresForUser(int userId) {
            return new MutableLiveData<>(getScoresForUserSync(userId));
        }

        @Override
        public List<Score> getScoresForUserSync(int userId) {
            List<Score> out = new ArrayList<>();
            for (Score s : items) {
                if (s.getUserId() == userId) {
                    out.add(s);
                }
            }
            return out;
        }

        @Override
        public double getAverageForUser(int userId) {
            return 0;
        }

        @Override
        public int getTotalCountForUser(int userId) {
            return getScoresForUserSync(userId).size();
        }

        @Override
        public double getBestForSubject(int userId, String subject) {
            return 0;
        }
    }

    private static class InMemoryCertDao implements CertificateDao {
        private final List<Certificate> items = new ArrayList<>();
        private int seq = 1;

        @Override
        public long insert(Certificate certificate) {
            certificate.setId(seq++);
            items.add(certificate);
            return certificate.getId();
        }

        @Override
        public LiveData<List<Certificate>> getCertificatesForUser(int userId) {
            return new MutableLiveData<>(getCertificatesForUserSync(userId));
        }

        @Override
        public List<Certificate> getCertificatesForUserSync(int userId) {
            List<Certificate> out = new ArrayList<>();
            for (Certificate c : items) {
                if (c.getUserId() == userId) {
                    out.add(c);
                }
            }
            return out;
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

    private static class InMemoryBadgeDao implements BadgeDao {
        private final List<Badge> items = new ArrayList<>();
        private int seq = 1;

        @Override
        public long insert(Badge badge) {
            if (hasBadge(badge.getUserId(), badge.getBadgeType())) {
                return -1;
            }
            badge.setId(seq++);
            items.add(badge);
            return badge.getId();
        }

        @Override
        public LiveData<List<Badge>> getBadgesForUser(int userId) {
            return new MutableLiveData<>(getBadgesForUserSync(userId));
        }

        @Override
        public List<Badge> getBadgesForUserSync(int userId) {
            List<Badge> out = new ArrayList<>();
            for (Badge b : items) {
                if (b.getUserId() == userId) {
                    out.add(b);
                }
            }
            return out;
        }

        @Override
        public boolean hasBadge(int userId, String badgeType) {
            for (Badge b : items) {
                if (b.getUserId() == userId && badgeType.equals(b.getBadgeType())) {
                    return true;
                }
            }
            return false;
        }
    }

    private static class FakeAuthService implements AuthService {
        String uid;
        String email;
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
            return null;
        }

        @Override
        public void signUp(String name, String email, String password, AuthResultCallback callback) {
            callback.onSuccess();
        }

        @Override
        public void signIn(String email, String password, AuthResultCallback callback) {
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
            docs.put(uid, fields);
            callback.onSuccess();
        }

        @Override
        public void deleteProfile(String uid, OperationCallback callback) {
            log.add("cloud_delete");
            docs.remove(uid);
            callback.onSuccess();
        }
    }

    private static class FakeActivityCloudSource implements ActivityCloudSource {
        final Map<String, Map<String, Object>> scores = new HashMap<>();
        final Map<String, Map<String, Object>> certs = new HashMap<>();
        final Map<String, Map<String, Object>> badges = new HashMap<>();
        boolean failNextWrite = false;
        boolean failNextDelete = false;
        private final List<String> log;

        FakeActivityCloudSource(List<String> log) {
            this.log = log;
        }

        @Override
        public void fetchScores(String uid, FetchCallback callback) {
            callback.onSuccess(new ArrayList<>(scores.values()));
        }

        @Override
        public void fetchCertificates(String uid, FetchCallback callback) {
            callback.onSuccess(new ArrayList<>(certs.values()));
        }

        @Override
        public void fetchBadges(String uid, FetchCallback callback) {
            callback.onSuccess(new ArrayList<>(badges.values()));
        }

        @Override
        public void saveScore(String uid, String docId, Map<String, Object> fields,
                              OperationCallback callback) {
            if (failNextWrite) {
                failNextWrite = false;
                callback.onError("offline");
                return;
            }
            scores.put(docId, fields);
            callback.onSuccess();
        }

        @Override
        public void saveCertificate(String uid, String docId, Map<String, Object> fields,
                                    OperationCallback callback) {
            certs.put(docId, fields);
            callback.onSuccess();
        }

        @Override
        public void saveBadge(String uid, String badgeType, Map<String, Object> fields,
                              OperationCallback callback) {
            badges.put(badgeType, fields);
            callback.onSuccess();
        }

        @Override
        public void saveAll(String uid, Map<String, Map<String, Object>> s,
                            Map<String, Map<String, Object>> c,
                            Map<String, Map<String, Object>> b, OperationCallback callback) {
            scores.putAll(s);
            certs.putAll(c);
            badges.putAll(b);
            callback.onSuccess();
        }

        @Override
        public void deleteAll(String uid, OperationCallback callback) {
            if (failNextDelete) {
                failNextDelete = false;
                callback.onError("offline");
                return;
            }
            log.add("activity_delete_all");
            scores.clear();
            certs.clear();
            badges.clear();
            callback.onSuccess();
        }
    }
}
