package com.example.quizbyte.data.entity;

public class Badge {

    private String badgeType;
    private long earnedAt;

    public Badge() {
    }

    public Badge(String badgeType, long earnedAt) {
        this.badgeType = badgeType;
        this.earnedAt = earnedAt;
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
