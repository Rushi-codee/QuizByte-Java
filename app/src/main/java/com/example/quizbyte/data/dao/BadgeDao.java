package com.example.quizbyte.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.quizbyte.data.entity.Badge;

import java.util.List;

@Dao
public interface BadgeDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long insert(Badge badge);

    @Query("SELECT * FROM badges WHERE userId = :userId ORDER BY earnedAt DESC")
    LiveData<List<Badge>> getBadgesForUser(int userId);

    @Query("SELECT * FROM badges WHERE userId = :userId ORDER BY earnedAt DESC")
    List<Badge> getBadgesForUserSync(int userId);

    @Query("SELECT COUNT(*) > 0 FROM badges WHERE userId = :userId AND badgeType = :badgeType")
    boolean hasBadge(int userId, String badgeType);
}
