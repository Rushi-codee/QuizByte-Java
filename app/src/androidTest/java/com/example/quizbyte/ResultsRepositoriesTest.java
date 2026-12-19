package com.example.quizbyte;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.quizbyte.data.AppDatabase;
import com.example.quizbyte.data.entity.Badge;
import com.example.quizbyte.data.entity.Score;
import com.example.quizbyte.data.entity.User;
import com.example.quizbyte.data.repository.BadgeRepository;
import com.example.quizbyte.data.repository.ScoreRepository;
import com.example.quizbyte.util.BadgeRules;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

@RunWith(AndroidJUnit4.class)
public class ResultsRepositoriesTest {

    private AppDatabase db;
    private ScoreRepository scoreRepository;
    private BadgeRepository badgeRepository;
    private int user1Id;
    private int user2Id;

    @Before
    public void setUp() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        scoreRepository = new ScoreRepository(db.scoreDao());
        badgeRepository = new BadgeRepository(db.badgeDao(), db.scoreDao());

        user1Id = (int) db.userDao().insert(
                new User("User One", "one@example.com", "h1", "s1", 1000L));
        user2Id = (int) db.userDao().insert(
                new User("User Two", "two@example.com", "h2", "s2", 1000L));
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void scoreRepositorySavesAndComputesListAndAverage() throws InterruptedException {
        saveScoreBlocking(user1Id, "Java", 8, 10);
        saveScoreBlocking(user1Id, "Python", 6, 10);

        List<Score> scores = getOrAwaitValue(scoreRepository.getScoresForUser(user1Id));
        assertNotNull(scores);
        assertEquals(2, scores.size());

        Double avg = getOrAwaitValue(scoreRepository.getAveragePercentage(user1Id));
        assertNotNull(avg);
        assertEquals(70.0, avg, 0.001);
    }

    @Test
    public void badgeRepositoryAwardsOnceAndNeverTwice() throws InterruptedException {
        saveScoreBlocking(user1Id, "Java", 10, 10);

        List<String> firstAward = evaluateBlocking(user1Id);
        assertTrue(firstAward.contains(BadgeRules.FIRST_QUIZ));
        assertTrue(firstAward.contains(BadgeRules.HIGH_SCORER));
        assertTrue(firstAward.contains(BadgeRules.PERFECT_SCORE));

        List<String> secondAward = evaluateBlocking(user1Id);
        assertTrue("Second evaluation must not re-award existing badges", secondAward.isEmpty());

        List<Badge> stored = getOrAwaitValue(badgeRepository.getBadgesForUser(user1Id));
        assertEquals(3, stored.size());
    }

    @Test
    public void scoresAndBadgesAreIsolatedPerUser() throws InterruptedException {
        saveScoreBlocking(user1Id, "Rust", 10, 10);
        evaluateBlocking(user1Id);

        List<Score> user2Scores = getOrAwaitValue(scoreRepository.getScoresForUser(user2Id));
        assertTrue(user2Scores.isEmpty());

        List<Badge> user2Badges = getOrAwaitValue(badgeRepository.getBadgesForUser(user2Id));
        assertTrue(user2Badges.isEmpty());
    }

    private void saveScoreBlocking(int userId, String subject, int correct, int total)
            throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<String> error = new AtomicReference<>();
        scoreRepository.saveScore(userId, subject, correct, total, new ScoreRepository.SaveCallback() {
            @Override
            public void onSuccess(long scoreId) {
                latch.countDown();
            }

            @Override
            public void onError(String message) {
                error.set(message);
                latch.countDown();
            }
        });
        assertTrue("saveScore timed out", latch.await(5, TimeUnit.SECONDS));
        assertNull(error.get());
    }

    private List<String> evaluateBlocking(int userId) throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<List<String>> result = new AtomicReference<>();
        AtomicReference<String> error = new AtomicReference<>();
        badgeRepository.evaluateAndAward(userId, new BadgeRepository.EvaluateCallback() {
            @Override
            public void onResult(List<String> newlyAwarded) {
                result.set(newlyAwarded);
                latch.countDown();
            }

            @Override
            public void onError(String message) {
                error.set(message);
                latch.countDown();
            }
        });
        assertTrue("evaluateAndAward timed out", latch.await(5, TimeUnit.SECONDS));
        assertNull(error.get());
        return result.get();
    }

    private static <T> T getOrAwaitValue(final LiveData<T> liveData) throws InterruptedException {
        final AtomicReference<T> data = new AtomicReference<>();
        final CountDownLatch latch = new CountDownLatch(1);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Observer<T> observer = new Observer<T>() {
                @Override
                public void onChanged(T value) {
                    data.set(value);
                    latch.countDown();
                    liveData.removeObserver(this);
                }
            };
            liveData.observeForever(observer);
        });
        assertTrue("LiveData value was not set in time", latch.await(2, TimeUnit.SECONDS));
        return data.get();
    }
}
