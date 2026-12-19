package com.example.quizbyte;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.quizbyte.data.AppDatabase;
import com.example.quizbyte.data.dao.BadgeDao;
import com.example.quizbyte.data.dao.CertificateDao;
import com.example.quizbyte.data.dao.ScoreDao;
import com.example.quizbyte.data.dao.UserDao;
import com.example.quizbyte.data.entity.Badge;
import com.example.quizbyte.data.entity.Certificate;
import com.example.quizbyte.data.entity.Score;
import com.example.quizbyte.data.entity.User;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

@RunWith(AndroidJUnit4.class)
public class AppDatabaseTest {

    private AppDatabase db;
    private UserDao userDao;
    private ScoreDao scoreDao;
    private CertificateDao certificateDao;
    private BadgeDao badgeDao;

    @Before
    public void createDb() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        userDao = db.userDao();
        scoreDao = db.scoreDao();
        certificateDao = db.certificateDao();
        badgeDao = db.badgeDao();
    }

    @After
    public void closeDb() {
        db.close();
    }

    @Test
    public void insertUserAndReadByEmail() {
        User user = new User("Alice", "alice@example.com", "hash123", "salt123", 1000L);
        long id = userDao.insert(user);
        assertTrue(id > 0);

        User loaded = userDao.getByEmail("alice@example.com");
        assertNotNull(loaded);
        assertEquals("Alice", loaded.getName());
        assertEquals("alice@example.com", loaded.getEmail());
        assertEquals(1, userDao.countByEmail("alice@example.com"));
    }

    @Test
    public void duplicateEmailInsertFails() {
        userDao.insert(new User("Alice", "dup@example.com", "hash1", "salt1", 1000L));
        try {
            userDao.insert(new User("Bob", "dup@example.com", "hash2", "salt2", 2000L));
            fail("Expected SQLiteConstraintException for duplicate email");
        } catch (SQLiteConstraintException expected) {
            // Expected due to UNIQUE index on users.email
        }
    }

    @Test
    public void insertScoreAndCertificateAndReadBack() throws InterruptedException {
        int userId = (int) userDao.insert(new User("Charlie", "charlie@example.com", "h", "s", 1000L));

        scoreDao.insert(new Score(userId, "Java", 8, 10, 80.0, 2000L));
        certificateDao.insert(new Certificate(userId, "Java", 80.0, 2000L));

        List<Score> scores = getOrAwaitValue(scoreDao.getScoresForUser(userId));
        assertEquals(1, scores.size());
        assertEquals("Java", scores.get(0).getSubject());
        assertEquals(80.0, scores.get(0).getPercentage(), 0.001);

        List<Certificate> certs = getOrAwaitValue(certificateDao.getCertificatesForUser(userId));
        assertEquals(1, certs.size());
        assertEquals("Java", certs.get(0).getSubject());
        assertEquals(80.0, certs.get(0).getPercentage(), 0.001);
    }

    @Test
    public void sameBadgeForSameUserStoredOnce() throws InterruptedException {
        int userId = (int) userDao.insert(new User("Dana", "dana@example.com", "h", "s", 1000L));

        long first = badgeDao.insert(new Badge(userId, "FIRST_QUIZ", 1000L));
        long second = badgeDao.insert(new Badge(userId, "FIRST_QUIZ", 2000L));

        assertTrue(first > 0);
        assertEquals(-1L, second);
        assertTrue(badgeDao.hasBadge(userId, "FIRST_QUIZ"));

        List<Badge> badges = getOrAwaitValue(badgeDao.getBadgesForUser(userId));
        assertEquals(1, badges.size());
    }

    @Test
    public void deletingUserCascadesToScoresCertificatesAndBadges() throws InterruptedException {
        int userId = (int) userDao.insert(new User("Eve", "eve@example.com", "h", "s", 1000L));
        User inserted = userDao.getByEmail("eve@example.com");
        assertNotNull(inserted);

        scoreDao.insert(new Score(userId, "OOP", 9, 10, 90.0, 2000L));
        certificateDao.insert(new Certificate(userId, "OOP", 90.0, 2000L));
        badgeDao.insert(new Badge(userId, "STREAK_3", 2000L));

        userDao.delete(inserted);

        assertEquals(0, scoreDao.getTotalCountForUser(userId));
        assertFalse(badgeDao.hasBadge(userId, "STREAK_3"));
        assertTrue(getOrAwaitValue(scoreDao.getScoresForUser(userId)).isEmpty());
        assertTrue(getOrAwaitValue(certificateDao.getCertificatesForUser(userId)).isEmpty());
        assertTrue(getOrAwaitValue(badgeDao.getBadgesForUser(userId)).isEmpty());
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
