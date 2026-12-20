package com.example.quizbyte;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.quizbyte.data.AppDatabase;
import com.example.quizbyte.data.entity.Badge;
import com.example.quizbyte.data.entity.Certificate;
import com.example.quizbyte.data.entity.Score;
import com.example.quizbyte.data.entity.User;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

@RunWith(AndroidJUnit4.class)
public class AppDatabaseMigrationTest {

    private static final String TEST_DB_NAME = "migration_test_quizbyte.db";

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        context.deleteDatabase(TEST_DB_NAME);
    }

    @After
    public void tearDown() {
        context.deleteDatabase(TEST_DB_NAME);
    }

    @Test
    public void migrate1To2_preservesExistingDataAndSetsNewColumnsNull() {
        // 1. Create a v1 database using SQLiteOpenHelper matching the original Room v1 schema.
        V1DatabaseHelper v1Helper = new V1DatabaseHelper(context, TEST_DB_NAME);
        SQLiteDatabase db = v1Helper.getWritableDatabase();
        db.execSQL("INSERT INTO users (id, name, email, passwordHash, salt, createdAt) "
                + "VALUES (1, 'Ada Lovelace', 'ada@example.com', 'hash123', 'salt123', 1700000000000)");
        db.execSQL("INSERT INTO scores (id, userId, subject, correctAnswers, totalQuestions, percentage, takenAt) "
                + "VALUES (10, 1, 'Python', 8, 10, 80.0, 1700000100000)");
        db.execSQL("INSERT INTO certificates (id, userId, subject, percentage, issuedAt) "
                + "VALUES (20, 1, 'Python', 80.0, 1700000100000)");
        db.execSQL("INSERT INTO badges (id, userId, badgeType, earnedAt) "
                + "VALUES (30, 1, 'FIRST_QUIZ', 1700000100000)");
        db.close();
        v1Helper.close();

        // 2. Open the database with Room v2 and MIGRATION_1_2.
        AppDatabase roomDb = Room.databaseBuilder(context, AppDatabase.class, TEST_DB_NAME)
                .addMigrations(AppDatabase.MIGRATION_1_2)
                .allowMainThreadQueries()
                .build();

        try {
            User user = roomDb.userDao().getByEmail("ada@example.com");
            assertNotNull(user);
            assertEquals("Ada Lovelace", user.getName());
            assertEquals(1700000000000L, user.getCreatedAt());
            assertNull(user.getCollege());
            assertNull(user.getBranch());
            assertNull(user.getYearOfStudy());
            assertNull(user.getCountry());
            assertNull(user.getPhone());
            assertNull(user.getInterests());
            assertNull(user.getBio());
            assertNull(user.getPhotoPath());
            assertNull(user.getGithubUrl());
            assertNull(user.getLinkedinUrl());

            List<Score> scores = roomDb.scoreDao().getScoresForUserSync(user.getId());
            assertEquals(1, scores.size());
            assertEquals("Python", scores.get(0).getSubject());
            assertEquals(8, scores.get(0).getCorrectAnswers());
            assertEquals(10, scores.get(0).getTotalQuestions());
            assertEquals(80.0, scores.get(0).getPercentage(), 0.001);
            assertNull(scores.get(0).getDifficulty());

            List<Certificate> certificates =
                    roomDb.certificateDao().getCertificatesForUserSync(user.getId());
            assertEquals(1, certificates.size());
            assertEquals("Python", certificates.get(0).getSubject());
            assertEquals(80.0, certificates.get(0).getPercentage(), 0.001);

            assertTrue(roomDb.badgeDao().hasBadge(user.getId(), "FIRST_QUIZ"));
        } finally {
            roomDb.close();
        }
    }

    private static class V1DatabaseHelper extends SQLiteOpenHelper {

        V1DatabaseHelper(Context context, String name) {
            super(context, name, null, 1);
        }

        @Override
        public void onCreate(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `users` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "`name` TEXT NOT NULL, "
                    + "`email` TEXT NOT NULL, "
                    + "`passwordHash` TEXT NOT NULL, "
                    + "`salt` TEXT NOT NULL, "
                    + "`createdAt` INTEGER NOT NULL)");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_users_email` ON `users` (`email`)");

            db.execSQL("CREATE TABLE IF NOT EXISTS `scores` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "`userId` INTEGER NOT NULL, "
                    + "`subject` TEXT, "
                    + "`correctAnswers` INTEGER NOT NULL, "
                    + "`totalQuestions` INTEGER NOT NULL, "
                    + "`percentage` REAL NOT NULL, "
                    + "`takenAt` INTEGER NOT NULL, "
                    + "FOREIGN KEY(`userId`) REFERENCES `users`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_scores_userId` ON `scores` (`userId`)");

            db.execSQL("CREATE TABLE IF NOT EXISTS `certificates` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "`userId` INTEGER NOT NULL, "
                    + "`subject` TEXT, "
                    + "`percentage` REAL NOT NULL, "
                    + "`issuedAt` INTEGER NOT NULL, "
                    + "FOREIGN KEY(`userId`) REFERENCES `users`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificates_userId` ON `certificates` (`userId`)");

            db.execSQL("CREATE TABLE IF NOT EXISTS `badges` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "`userId` INTEGER NOT NULL, "
                    + "`badgeType` TEXT, "
                    + "`earnedAt` INTEGER NOT NULL, "
                    + "FOREIGN KEY(`userId`) REFERENCES `users`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_badges_userId_badgeType` "
                    + "ON `badges` (`userId`, `badgeType`)");
        }

        @Override
        public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        }
    }
}
