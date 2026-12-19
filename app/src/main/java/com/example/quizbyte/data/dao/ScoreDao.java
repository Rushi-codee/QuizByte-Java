package com.example.quizbyte.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.quizbyte.data.entity.Score;

import java.util.List;

@Dao
public interface ScoreDao {

    @Insert
    long insert(Score score);

    @Query("SELECT * FROM scores WHERE userId = :userId ORDER BY takenAt DESC")
    LiveData<List<Score>> getScoresForUser(int userId);

    @Query("SELECT * FROM scores WHERE userId = :userId ORDER BY takenAt DESC")
    List<Score> getScoresForUserSync(int userId);

    @Query("SELECT COALESCE(AVG(percentage), 0.0) FROM scores WHERE userId = :userId")
    double getAverageForUser(int userId);

    @Query("SELECT COUNT(*) FROM scores WHERE userId = :userId")
    int getTotalCountForUser(int userId);

    @Query("SELECT COALESCE(MAX(percentage), 0.0) FROM scores WHERE userId = :userId AND subject = :subject")
    double getBestForSubject(int userId, String subject);
}
