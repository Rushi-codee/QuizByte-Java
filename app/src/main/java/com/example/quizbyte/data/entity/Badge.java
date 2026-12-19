package com.example.quizbyte.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "badges",
        foreignKeys = @ForeignKey(
                entity = User.class,
                parentColumns = "id",
                childColumns = "userId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index(value = {"userId", "badgeType"}, unique = true)}
)
public class Badge {

    @PrimaryKey(autoGenerate = true)
    private int id;

    private int userId;
    private String badgeType;
    private long earnedAt;

    public Badge() {
    }

    @Ignore
    public Badge(int userId, String badgeType, long earnedAt) {
        this.userId = userId;
        this.badgeType = badgeType;
        this.earnedAt = earnedAt;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getBadgeType() {
        return badgeType;
    }

    public void setBadgeType(String badgeType) {
        this.badgeType = badgeType;
    }

    public long getEarnedAt() {
        return earnedAt;
    }

    public void setEarnedAt(long earnedAt) {
        this.earnedAt = earnedAt;
    }
}
