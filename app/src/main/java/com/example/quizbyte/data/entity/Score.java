package com.example.quizbyte.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "scores",
        foreignKeys = @ForeignKey(
                entity = User.class,
                parentColumns = "id",
                childColumns = "userId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index(value = {"userId"})}
)
public class Score {

    @PrimaryKey(autoGenerate = true)
    private int id;

    private int userId;
    private String subject;
    private int correctAnswers;
    private int totalQuestions;
    private double percentage;
    private long takenAt;
    private String difficulty;

    public Score() {
    }

    @Ignore
    public Score(int userId,
                 String subject,
                 int correctAnswers,
                 int totalQuestions,
                 double percentage,
                 long takenAt) {
        this(userId, subject, correctAnswers, totalQuestions, percentage, takenAt, null);
    }

    @Ignore
    public Score(int userId,
                 String subject,
                 int correctAnswers,
                 int totalQuestions,
                 double percentage,
                 long takenAt,
                 String difficulty) {
        this.userId = userId;
        this.subject = subject;
        this.correctAnswers = correctAnswers;
        this.totalQuestions = totalQuestions;
        this.percentage = percentage;
        this.takenAt = takenAt;
        this.difficulty = difficulty;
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

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public int getCorrectAnswers() {
        return correctAnswers;
    }

    public void setCorrectAnswers(int correctAnswers) {
        this.correctAnswers = correctAnswers;
    }

    public int getTotalQuestions() {
        return totalQuestions;
    }

    public void setTotalQuestions(int totalQuestions) {
        this.totalQuestions = totalQuestions;
    }

    public double getPercentage() {
        return percentage;
    }

    public void setPercentage(double percentage) {
        this.percentage = percentage;
    }

    public long getTakenAt() {
        return takenAt;
    }

    public void setTakenAt(long takenAt) {
        this.takenAt = takenAt;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }
}
