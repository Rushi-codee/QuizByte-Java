package com.example.quizbyte.data.question;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.quizbyte.util.SessionManager;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.Executor;

public class CloudFirstQuestionSource implements QuestionSource {

    public static final long SESSION_CACHE_TTL_MS = 2 * 60 * 1000L;
    private static final String TAG = "CloudFirstQuestionSrc";

    public interface SeenStoreGateway {
        Set<String> getSeenIds(String subjectId, Difficulty difficulty);
        void saveSeenIds(String subjectId, Difficulty difficulty, Set<String> ids);
    }

    public interface TimeProvider {
        long nowMillis();
    }

    private static final class CachedPool {
        final List<Question> questions;
        final long cachedAtMillis;

        CachedPool(List<Question> questions, long cachedAtMillis) {
            this.questions = questions;
            this.cachedAtMillis = cachedAtMillis;
        }
    }

    private static final Map<String, CachedPool> SESSION_CACHE = new HashMap<>();

    private final QuestionCloudSource cloudSource;
    private final QuestionSource bundledFallback;
    private final SeenStoreGateway seenGateway;
    private final Executor mainExecutor;
    private final TimeProvider timeProvider;
    private final Random random;

    public CloudFirstQuestionSource(Context context) {
        Context appContext = context.getApplicationContext();
        SessionManager sessionManager = new SessionManager(appContext);
        SeenQuestionStore seenStore = new SeenQuestionStore(appContext);

        this.cloudSource = new FirestoreQuestionSource();
        this.bundledFallback = new BundledQuestionSource(appContext);
        this.seenGateway = new SeenStoreGateway() {
            @Override
            public Set<String> getSeenIds(String subjectId, Difficulty difficulty) {
                return seenStore.getSeenIds(sessionManager.getUserId(), subjectId, difficulty);
            }

            @Override
            public void saveSeenIds(String subjectId, Difficulty difficulty, Set<String> ids) {
                seenStore.saveSeenIds(sessionManager.getUserId(), subjectId, difficulty, ids);
            }
        };
        this.mainExecutor = new Handler(Looper.getMainLooper())::post;
        this.timeProvider = System::currentTimeMillis;
        this.random = new Random();
    }

    public CloudFirstQuestionSource(QuestionCloudSource cloudSource,
                                    QuestionSource bundledFallback,
                                    SeenStoreGateway seenGateway,
                                    Executor mainExecutor,
                                    TimeProvider timeProvider,
                                    Random random) {
        this.cloudSource = cloudSource;
        this.bundledFallback = bundledFallback;
        this.seenGateway = seenGateway;
        this.mainExecutor = mainExecutor;
        this.timeProvider = timeProvider;
        this.random = random;
    }

    public static void clearSessionCache() {
        synchronized (SESSION_CACHE) {
            SESSION_CACHE.clear();
        }
    }

    @Override
    public void getQuestions(String subjectId,
                             Difficulty difficulty,
                             int count,
                             Callback callback) {
        Difficulty safeDifficulty = difficulty != null ? difficulty : Difficulty.MEDIUM;
        String cacheKey = cacheKey(subjectId, safeDifficulty);

        // 0. Reuse in-memory session pool within 2 minutes (e.g. "Try again")
        List<Question> memoryPool = getValidCachedPool(cacheKey);
        if (memoryPool != null) {
            deliverFromPool(memoryPool, subjectId, safeDifficulty, count, callback);
            return;
        }

        // 1. Try Firestore SERVER (8s timeout inside FirestoreQuestionSource)
        cloudSource.fetchPool(subjectId, safeDifficulty,
                QuestionCloudSource.SourcePreference.SERVER,
                new QuestionCloudSource.FetchCallback() {
                    @Override
                    public void onSuccess(List<Map<String, Object>> rawQuestions) {
                        List<Question> pool = QuestionPoolValidator.parseAndValidate(
                                rawQuestions, subjectId);
                        if (QuestionPoolValidator.isUsable(pool)) {
                            putCachedPool(cacheKey, pool);
                            deliverFromPool(pool, subjectId, safeDifficulty, count, callback);
                        } else {
                            tryCacheThenBundled(subjectId, safeDifficulty, count, cacheKey,
                                    callback);
                        }
                    }

                    @Override
                    public void onError(String message) {
                        tryCacheThenBundled(subjectId, safeDifficulty, count, cacheKey, callback);
                    }
                });
    }

    private void tryCacheThenBundled(String subjectId,
                                     Difficulty difficulty,
                                     int count,
                                     String cacheKey,
                                     Callback callback) {
        // 2. Try Firestore local CACHE
        cloudSource.fetchPool(subjectId, difficulty,
                QuestionCloudSource.SourcePreference.CACHE,
                new QuestionCloudSource.FetchCallback() {
                    @Override
                    public void onSuccess(List<Map<String, Object>> rawQuestions) {
                        List<Question> pool = QuestionPoolValidator.parseAndValidate(
                                rawQuestions, subjectId);
                        if (QuestionPoolValidator.isUsable(pool)) {
                            putCachedPool(cacheKey, pool);
                            deliverFromPool(pool, subjectId, difficulty, count, callback);
                        } else {
                            fallbackToBundled(subjectId, difficulty, count, callback);
                        }
                    }

                    @Override
                    public void onError(String message) {
                        fallbackToBundled(subjectId, difficulty, count, callback);
                    }
                });
    }

    private void fallbackToBundled(String subjectId,
                                   Difficulty difficulty,
                                   int count,
                                   Callback callback) {
        try {
            Log.d(TAG, "Falling back to bundled question bank");
        } catch (Exception ignored) {
        }
        bundledFallback.getQuestions(subjectId, difficulty, count, callback);
    }

    private void deliverFromPool(List<Question> pool,
                                 String subjectId,
                                 Difficulty difficulty,
                                 int count,
                                 Callback callback) {
        Set<String> seenIds = seenGateway.getSeenIds(subjectId, difficulty);
        SeenQuestionSelector.SelectionResult selection =
                SeenQuestionSelector.select(pool, seenIds, count, random);
        seenGateway.saveSeenIds(subjectId, difficulty, selection.getUpdatedSeenIds());
        mainExecutor.execute(() -> callback.onSuccess(selection.getSelected()));
    }

    private List<Question> getValidCachedPool(String cacheKey) {
        synchronized (SESSION_CACHE) {
            CachedPool cached = SESSION_CACHE.get(cacheKey);
            if (cached == null) {
                return null;
            }
            long age = timeProvider.nowMillis() - cached.cachedAtMillis;
            if (age >= 0 && age <= SESSION_CACHE_TTL_MS
                    && QuestionPoolValidator.isUsable(cached.questions)) {
                return cached.questions;
            }
            SESSION_CACHE.remove(cacheKey);
            return null;
        }
    }

    private void putCachedPool(String cacheKey, List<Question> pool) {
        synchronized (SESSION_CACHE) {
            SESSION_CACHE.put(cacheKey, new CachedPool(pool, timeProvider.nowMillis()));
        }
    }

    private static String cacheKey(String subjectId, Difficulty difficulty) {
        String safeSubject = subjectId != null ? subjectId : "";
        return safeSubject + "_" + difficulty.getFileSuffix();
    }
}
