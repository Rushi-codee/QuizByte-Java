package com.example.quizbyte.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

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
        version = 1,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    private static final String DATABASE_NAME = "quizbyte.db";
    private static volatile AppDatabase instance;

    public static final ExecutorService databaseWriteExecutor =
            Executors.newFixedThreadPool(4);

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
                            .build();
                }
            }
        }
        return instance;
    }
}
