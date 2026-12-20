package com.example.quizbyte.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;

import com.example.quizbyte.R;
import com.example.quizbyte.data.entity.Badge;
import com.example.quizbyte.data.entity.Certificate;
import com.example.quizbyte.data.entity.Score;
import com.example.quizbyte.util.BadgeRules;
import com.example.quizbyte.util.FirestoreActivityMapper;
import com.example.quizbyte.util.ProfileStatsCalculator;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

public class ActivitySyncAndDeleteTest {

    @Rule
    public final InstantTaskExecutorRule instantRule = new InstantTaskExecutorRule();

    private static final Executor DIRECT = Runnable::run;

    private final List<String> eventLog = new ArrayList<>();
    private FakeAuthService authService;
    private FakeProfileCloudSource profileCloud;
    private FakeActivityCloudSource activityCloud;
    private ScoreRepository scoreRepo;
    private CertificateRepository certRepo;
    private BadgeRepository badgeRepo;

    @Before
    public void setUp() {
        authService = new FakeAuthService(eventLog);
        authService.uid = "uid-1";
        authService.email = "ada@example.com";
        profileCloud = new FakeProfileCloudSource(eventLog);
        activityCloud = new FakeActivityCloudSource(eventLog);
        scoreRepo = new ScoreRepository(activityCloud, DIRECT);
        certRepo = new CertificateRepository(activityCloud, DIRECT);
        badgeRepo = new BadgeRepository(activityCloud, DIRECT);
    }

    @Test
    public void saveScore_usesDeterministicIdAndNoNulls() {
        final String[] savedId = {null};
        scoreRepo.saveScore("uid-1", "Python", "HARD", 9, 10, new ScoreRepository.SaveCallback() {
            @Override
            public void onSuccess(String scoreId) {
                savedId[0] = scoreId;
            }

            @Override
            public void onError(String message) {
            }
        });

        assertNotNull(savedId[0]);
        assertTrue(savedId[0].startsWith("s"));
        assertEquals(1, activityCloud.scores.size());
        Map<String, Object> stored = activityCloud.scores.get(savedId[0]);
        assertNotNull(stored);
        for (Object v : stored.values()) {
            assertNotNull("Score map must not contain nulls", v);
        }
        assertEquals("Python", stored.get("subject"));
        assertEquals("HARD", stored.get("difficulty"));
        assertEquals(90.0, (Double) stored.get("percentage"), 0.001);
    }

    @Test
    public void issueIfEligible_issuesAtSixtyAndSkipsAtFiftyNine() {
        final Certificate[] under = {new Certificate()};
        certRepo.issueIfEligible("uid-1", "Java", 59.0, new CertificateRepository.IssueCallback() {
            @Override
            public void onResult(Certificate certificate) {
                under[0] = certificate;
            }

            @Override
            public void onError(String message) {
            }
        });
        assertNull(under[0]);
        assertEquals(0, activityCloud.certs.size());

        final Certificate[] passing = {null};
        certRepo.issueIfEligible("uid-1", "Java", 60.0, new CertificateRepository.IssueCallback() {
            @Override
            public void onResult(Certificate certificate) {
                passing[0] = certificate;
            }

            @Override
            public void onError(String message) {
            }
        });
        assertNotNull(passing[0]);
        assertNotNull(passing[0].getId());
        assertEquals(1, activityCloud.certs.size());
        for (Object v : activityCloud.certs.get(passing[0].getId()).values()) {
            assertNotNull("Certificate map must not contain nulls", v);
        }
    }

    @Test
    public void evaluateAndAward_awardsBadgesOnce() {
        Score s = new Score("Python", 10, 10, 100.0, 1700000000000L, "EASY");
        String docId = FirestoreActivityMapper.scoreDocId(s);
        activityCloud.scores.put(docId, FirestoreActivityMapper.scoreToMap(s));

        final List<String> firstAward = new ArrayList<>();
        badgeRepo.evaluateAndAward("uid-1", new BadgeRepository.EvaluateCallback() {
            @Override
            public void onResult(List<String> newlyAwarded) {
                firstAward.addAll(newlyAwarded);
            }

            @Override
            public void onError(String message) {
            }
        });

        assertTrue(firstAward.contains(BadgeRules.FIRST_QUIZ));
        assertTrue(firstAward.contains(BadgeRules.PERFECT_SCORE));
        assertTrue(firstAward.contains(BadgeRules.HIGH_SCORER));
        assertTrue(activityCloud.badges.containsKey(BadgeRules.FIRST_QUIZ));
        for (Map<String, Object> badgeMap : activityCloud.badges.values()) {
            for (Object v : badgeMap.values()) {
                assertNotNull("Badge map must not contain nulls", v);
            }
        }

        // Second evaluation with no new scores awards nothing new
        final List<String> secondAward = new ArrayList<>();
        badgeRepo.evaluateAndAward("uid-1", new BadgeRepository.EvaluateCallback() {
            @Override
            public void onResult(List<String> newlyAwarded) {
                secondAward.addAll(newlyAwarded);
            }

            @Override
            public void onError(String message) {
            }
        });
        assertTrue(secondAward.isEmpty());
    }

    @Test
    public void derivedStatsAndScoreLiveData_computeFromFirestoreListenerAndDetachCleanly() {
        Score s1 = new Score("Java", 8, 10, 80.0, 1000L, "EASY");
        Score s2 = new Score("Java", 10, 10, 100.0, 2000L, "EASY");
        activityCloud.scores.put(FirestoreActivityMapper.scoreDocId(s1),
                FirestoreActivityMapper.scoreToMap(s1));
        activityCloud.scores.put(FirestoreActivityMapper.scoreDocId(s2),
                FirestoreActivityMapper.scoreToMap(s2));

        LiveData<List<Score>> scoresLive = scoreRepo.getScoresForUser("uid-1");
        LiveData<Double> avgLive = scoreRepo.getAveragePercentage("uid-1");
        LiveData<Integer> countLive = scoreRepo.getTotalQuizzes("uid-1");
        LiveData<Double> bestJava = scoreRepo.getBestScoreForSubject("uid-1", "Java");

        List<Score> observedScores = new ArrayList<>();
        Observer<List<Score>> sObs = observedScores::addAll;
        Observer<Double> aObs = avg -> assertEquals(90.0, avg, 0.001);
        Observer<Integer> cObs = cnt -> assertEquals(Integer.valueOf(2), cnt);
        Observer<Double> bObs = best -> assertEquals(100.0, best, 0.001);

        scoresLive.observeForever(sObs);
        avgLive.observeForever(aObs);
        countLive.observeForever(cObs);
        bestJava.observeForever(bObs);

        assertEquals(2, observedScores.size());
        ProfileStatsCalculator.ProfileStats stats = ProfileStatsCalculator.calculate(
                observedScores, java.util.Collections.emptyList());
        assertEquals(2, stats.totalQuizzes);
        assertEquals(90.0, stats.averagePercentage, 0.001);
        assertEquals(100.0, stats.bestPercentage, 0.001);

        scoresLive.removeObserver(sObs);
        avgLive.removeObserver(aObs);
        countLive.removeObserver(cObs);
        bestJava.removeObserver(bObs);
        assertEquals(0, activityCloud.activeScoreListeners);
    }

    @Test
    public void deleteAccount_runsInExactOrderAndStopsOnCloudFailure() {
        ProfileRepository repo = createProfileRepo();

        final boolean[] deleted = {false};
        repo.deleteAccount("uid-1", "pass1234", new ProfileRepository.ActionCallback() {
            @Override
            public void onSuccess() {
                deleted[0] = true;
            }

            @Override
            public void onError(String message) {
            }
        });

        assertTrue(deleted[0]);
        assertEquals(Arrays.asList(
                "auth_reauth",
                "cloud_activity_delete",
                "cloud_profile_delete",
                "auth_delete",
                "local_cleanup"
        ), eventLog);

        // Failure on activity delete stops before profile delete, auth delete, or local cleanup
        eventLog.clear();
        activityCloud.failDeleteAll = true;
        final String[] errorMsg = {null};
        repo.deleteAccount("uid-1", "pass1234", new ProfileRepository.ActionCallback() {
            @Override
            public void onSuccess() {
            }

            @Override
            public void onError(String message) {
                errorMsg[0] = message;
            }
        });

        assertNotNull(errorMsg[0]);
        assertEquals(Arrays.asList("auth_reauth", "cloud_activity_delete"), eventLog);
        assertFalse(eventLog.contains("auth_delete"));
        assertFalse(eventLog.contains("local_cleanup"));
    }

    private ProfileRepository createProfileRepo() {
        return new ProfileRepository(
                null,
                authService,
                profileCloud,
                activityCloud,
                DIRECT,
                DIRECT,
                resId -> resId == R.string.error_cloud_delete_failed
                        ? "Cloud delete failed" : "err-" + resId,
                uid -> eventLog.add("local_cleanup")
        );
    }

    private static final class FakeAuthService implements AuthService {
        private final List<String> log;
        String uid;
        String email;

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
            return "Ada";
        }

        @Override
        public void signUp(String n, String e, String p, AuthResultCallback cb) {
            cb.onSuccess();
        }

        @Override
        public void signIn(String e, String p, AuthResultCallback cb) {
            cb.onSuccess();
        }

        @Override
        public void sendPasswordReset(String e, AuthResultCallback cb) {
            cb.onSuccess();
        }

        @Override
        public void changePassword(String c, String n, AuthResultCallback cb) {
            cb.onSuccess();
        }

        @Override
        public void reauthenticate(String p, AuthResultCallback cb) {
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
        private final List<String> log;

        FakeProfileCloudSource(List<String> log) {
            this.log = log;
        }

        @Override
        public void getProfile(String uid, GetCallback cb) {
            cb.onSuccess(null);
        }

        @Override
        public CloudListenerHandle listenProfile(String uid, GetCallback cb) {
            return () -> {
            };
        }

        @Override
        public void saveProfile(String uid, Map<String, Object> fields, OperationCallback cb) {
            cb.onSuccess();
        }

        @Override
        public void deleteProfile(String uid, OperationCallback cb) {
            log.add("cloud_profile_delete");
            cb.onSuccess();
        }
    }

    private static final class FakeActivityCloudSource implements ActivityCloudSource {
        final Map<String, Map<String, Object>> scores = new HashMap<>();
        final Map<String, Map<String, Object>> certs = new HashMap<>();
        final Map<String, Map<String, Object>> badges = new HashMap<>();
        private final List<String> log;
        boolean failDeleteAll;
        int activeScoreListeners;

        FakeActivityCloudSource(List<String> log) {
            this.log = log;
        }

        @Override
        public void fetchScores(String uid, FetchCallback cb) {
            cb.onSuccess(new ArrayList<>(scores.values()));
        }

        @Override
        public void fetchCertificates(String uid, FetchCallback cb) {
            cb.onSuccess(new ArrayList<>(certs.values()));
        }

        @Override
        public void fetchBadges(String uid, FetchCallback cb) {
            cb.onSuccess(new ArrayList<>(badges.values()));
        }

        @Override
        public CloudListenerHandle listenScores(String uid, FetchCallback cb) {
            activeScoreListeners++;
            cb.onSuccess(new ArrayList<>(scores.values()));
            return () -> activeScoreListeners = Math.max(0, activeScoreListeners - 1);
        }

        @Override
        public CloudListenerHandle listenCertificates(String uid, FetchCallback cb) {
            cb.onSuccess(new ArrayList<>(certs.values()));
            return () -> {
            };
        }

        @Override
        public CloudListenerHandle listenBadges(String uid, FetchCallback cb) {
            cb.onSuccess(new ArrayList<>(badges.values()));
            return () -> {
            };
        }

        @Override
        public void saveScore(String uid, String docId, Map<String, Object> fields,
                              OperationCallback cb) {
            scores.put(docId, new HashMap<>(fields));
            cb.onSuccess();
        }

        @Override
        public void saveCertificate(String uid, String docId, Map<String, Object> fields,
                                    OperationCallback cb) {
            certs.put(docId, new HashMap<>(fields));
            cb.onSuccess();
        }

        @Override
        public void saveBadge(String uid, String badgeType, Map<String, Object> fields,
                              OperationCallback cb) {
            badges.put(badgeType, new HashMap<>(fields));
            cb.onSuccess();
        }

        @Override
        public void saveAll(String uid, Map<String, Map<String, Object>> s,
                            Map<String, Map<String, Object>> c,
                            Map<String, Map<String, Object>> b, OperationCallback cb) {
            scores.putAll(s);
            certs.putAll(c);
            badges.putAll(b);
            cb.onSuccess();
        }

        @Override
        public void deleteAll(String uid, OperationCallback cb) {
            log.add("cloud_activity_delete");
            if (failDeleteAll) {
                cb.onError("network error");
                return;
            }
            scores.clear();
            certs.clear();
            badges.clear();
            cb.onSuccess();
        }
    }
}
