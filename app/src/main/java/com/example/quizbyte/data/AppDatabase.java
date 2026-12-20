package com.example.quizbyte.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.quizbyte.data.dao.BadgeDao;
import com.example.quizbyte.data.dao.CertificateDao;
import com.example.quizbyte.data.dao.ScoreDao;
import com.example.quizbyte.data.dao.UserDao;
import com.example.quizbyte.data.entity.Badge;
import com.example.quizbyte.data.entity.Certificate;
import com.example.quizbyte.data.entity.Score;
import com.example.quizbyte.data.entity.User;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(
        entities = {User.class, Score.class, Certificate.class, Badge.class},
        version = 2,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    private static final String DATABASE_NAME = "quizbyte.db";
    private static volatile AppDatabase instance;

    public static final ExecutorService databaseWriteExecutor =
            Executors.newFixedThreadPool(4);

    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE users ADD COLUMN college TEXT");
            db.execSQL("ALTER TABLE users ADD COLUMN branch TEXT");
            db.execSQL("ALTER TABLE users ADD COLUMN yearOfStudy TEXT");
            db.execSQL("ALTER TABLE users ADD COLUMN country TEXT");
            db.execSQL("ALTER TABLE users ADD COLUMN phone TEXT");
            db.execSQL("ALTER TABLE users ADD COLUMN interests TEXT");
            db.execSQL("ALTER TABLE users ADD COLUMN bio TEXT");
            db.execSQL("ALTER TABLE users ADD COLUMN photoPath TEXT");
            db.execSQL("ALTER TABLE users ADD COLUMN githubUrl TEXT");
            db.execSQL("ALTER TABLE users ADD COLUMN linkedinUrl TEXT");
            db.execSQL("ALTER TABLE scores ADD COLUMN difficulty TEXT");
        }
    };

    public abstract UserDao userDao();

    public abstract ScoreDao scoreDao();

    public abstract CertificateDao certificateDao();

    public abstract BadgeDao badgeDao();

    public static AppDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    DATABASE_NAME
                            )
                            .addMigrations(MIGRATION_1_2)
                            .build();
                }
            }
        }
        return instance;
    }
}
