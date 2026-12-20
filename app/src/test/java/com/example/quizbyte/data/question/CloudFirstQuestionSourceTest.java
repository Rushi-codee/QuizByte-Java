package com.example.quizbyte.data.question;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.Executor;

public class CloudFirstQuestionSourceTest {

    private static final Executor DIRECT = Runnable::run;

    private FakeQuestionCloudSource cloudSource;
    private FakeBundledSource bundledSource;
    private InMemorySeenGateway seenGateway;
    private long fakeNow = 1_000_000L;
    private CloudFirstQuestionSource source;

    @Before
    public void setUp() {
        CloudFirstQuestionSource.clearSessionCache();
        cloudSource = new FakeQuestionCloudSource();
        bundledSource = new FakeBundledSource();
        seenGateway = new InMemorySeenGateway();
        source = new CloudFirstQuestionSource(
                cloudSource,
                bundledSource,
                seenGateway,
                DIRECT,
                () -> fakeNow,
                new Random(42)
        );
    }

    @Test
    public void serverSuccess_returnsQuestionsWithoutCallingCacheOrBundled() {
        cloudSource.serverPools.put("python_easy", rawPool("srv", 12));

        List<Question> result = fetchSync("python", Difficulty.EASY, 10);
        assertEquals(10, result.size());
        assertTrue(result.get(0).getId().startsWith("srv-"));
        assertEquals(1, cloudSource.serverCalls);
        assertEquals(0, cloudSource.cacheCalls);
        assertEquals(0, bundledSource.calls);
    }

    @Test
    public void serverFailure_fallsBackToCache() {
        cloudSource.failServer = true;
        cloudSource.cachePools.put("python_easy", rawPool("cache", 7));

        List<Question> result = fetchSync("python", Difficulty.EASY, 10);
        assertEquals(7, result.size());
        assertTrue(result.get(0).getId().startsWith("cache-"));
        assertEquals(1, cloudSource.serverCalls);
        assertEquals(1, cloudSource.cacheCalls);
        assertEquals(0, bundledSource.calls);
    }

    @Test
    public void serverAndCacheFail_fallsBackToBundled() {
        cloudSource.failServer = true;
        cloudSource.failCache = true;
        bundledSource.pool = validQuestions("bundled", 10);

        List<Question> result = fetchSync("python", Difficulty.EASY, 10);
        assertEquals(10, result.size());
        assertTrue(result.get(0).getId().startsWith("bundled-"));
        assertEquals(1, cloudSource.serverCalls);
        assertEquals(1, cloudSource.cacheCalls);
        assertEquals(1, bundledSource.calls);
    }

    @Test
    public void unusableServerPool_fallsBackToCacheThenBundled() {
        // Only 4 valid questions on server (< 5) -> unusable
        cloudSource.serverPools.put("java_medium", rawPool("tiny", 4));
        // Cache has 6 valid + 1 invalid -> usable (6)
        List<Map<String, Object>> cacheRaw = rawPool("valid", 6);
        Map<String, Object> bad = new HashMap<>();
        bad.put("id", "bad");
        bad.put("text", "");
        cacheRaw.add(bad);
        cloudSource.cachePools.put("java_medium", cacheRaw);

        List<Question> result = fetchSync("java", Difficulty.MEDIUM, 10);
        assertEquals(6, result.size());
        for (Question q : result) {
            assertTrue(q.getId().startsWith("valid-"));
        }
        assertEquals(0, bundledSource.calls);
    }

    @Test
    public void seenIds_picksNewlyAddedUnseenIdsFirst() {
        List<Map<String, Object>> pool = rawPool("q", 7);
        cloudSource.serverPools.put("go_hard", pool);
        // Mark q-0..q-4 as already seen; q-5 and q-6 are newly added unseen
        Set<String> seen = new HashSet<>(Arrays.asList("q-0", "q-1", "q-2", "q-3", "q-4"));
        seenGateway.store.put("go_HARD", seen);

        List<Question> result = fetchSync("go", Difficulty.HARD, 5);
        assertEquals(5, result.size());
        Set<String> selectedIds = new HashSet<>();
        for (Question q : result) {
            selectedIds.add(q.getId());
        }
        assertTrue(selectedIds.contains("q-5"));
        assertTrue(selectedIds.contains("q-6"));
    }

    @Test
    public void sessionMemoryReuse_avoidsSecondFetchWithinTwoMinutes() {
        cloudSource.serverPools.put("rust_easy", rawPool("srv", 10));

        fetchSync("rust", Difficulty.EASY, 10);
        assertEquals(1, cloudSource.serverCalls);

        // 1 minute later -> reuses session cache
        fakeNow += 60_000L;
        fetchSync("rust", Difficulty.EASY, 10);
        assertEquals(1, cloudSource.serverCalls);

        // 3 minutes later (> 2 min TTL) -> fetches again
        fakeNow += 180_000L;
        fetchSync("rust", Difficulty.EASY, 10);
        assertEquals(2, cloudSource.serverCalls);
    }

    private List<Question> fetchSync(String subjectId, Difficulty difficulty, int count) {
        final List<Question> out = new ArrayList<>();
        source.getQuestions(subjectId, difficulty, count, new QuestionSource.Callback() {
            @Override
            public void onSuccess(List<Question> questions) {
                out.addAll(questions);
            }

            @Override
            public void onError(String message) {
            }
        });
        return out;
    }

    private static List<Map<String, Object>> rawPool(String prefix, int count) {
        List<Map<String, Object>> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", prefix + "-" + i);
            m.put("text", "Question " + i);
            m.put("options", Arrays.asList("Opt A", "Opt B", "Opt C", "Opt D"));
            m.put("correctIndex", i % 4);
            m.put("explanation", "Because " + i);
            list.add(m);
        }
        return list;
    }

    private static List<Question> validQuestions(String prefix, int count) {
        List<Question> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(new Question(
                    prefix + "-" + i,
                    "subject",
                    "Q " + i,
                    Arrays.asList("A", "B", "C", "D"),
                    i % 4,
                    "Exp " + i));
        }
        return list;
    }

    private static class FakeQuestionCloudSource implements QuestionCloudSource {
        final Map<String, List<Map<String, Object>>> serverPools = new HashMap<>();
        final Map<String, List<Map<String, Object>>> cachePools = new HashMap<>();
        boolean failServer = false;
        boolean failCache = false;
        int serverCalls = 0;
        int cacheCalls = 0;

        @Override
        public void fetchPool(String subjectId,
                              Difficulty difficulty,
                              SourcePreference sourcePreference,
                              FetchCallback callback) {
            String key = FirestoreQuestionSource.documentIdFor(subjectId, difficulty);
            if (sourcePreference == SourcePreference.SERVER) {
                serverCalls++;
                if (failServer || !serverPools.containsKey(key)) {
                    callback.onError("server failed");
                } else {
                    callback.onSuccess(serverPools.get(key));
                }
            } else {
                cacheCalls++;
                if (failCache || !cachePools.containsKey(key)) {
                    callback.onError("cache failed");
                } else {
                    callback.onSuccess(cachePools.get(key));
                }
            }
        }
    }

    private static class FakeBundledSource implements QuestionSource {
        List<Question> pool = new ArrayList<>();
        int calls = 0;

        @Override
        public void getQuestions(String subjectId, Difficulty difficulty, int count,
                                 Callback callback) {
            calls++;
            callback.onSuccess(pool.subList(0, Math.min(count, pool.size())));
        }
    }

    private static class InMemorySeenGateway implements CloudFirstQuestionSource.SeenStoreGateway {
        final Map<String, Set<String>> store = new HashMap<>();

        @Override
        public Set<String> getSeenIds(String subjectId, Difficulty difficulty) {
            Set<String> s = store.get(subjectId + "_" + difficulty.name());
            return s != null ? new HashSet<>(s) : new HashSet<>();
        }

        @Override
        public void saveSeenIds(String subjectId, Difficulty difficulty, Set<String> ids) {
            store.put(subjectId + "_" + difficulty.name(), new HashSet<>(ids));
        }
    }
}
