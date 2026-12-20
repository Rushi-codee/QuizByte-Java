package com.example.quizbyte.data.entity;

public class Score {

    private String id;
    private String subject;
    private int correctAnswers;
    private int totalQuestions;
    private double percentage;
    private long takenAt;
    private String difficulty;

    public Score() {
    }

    public Score(String subject,
                 int correctAnswers,
                 int totalQuestions,
                 double percentage,
                 long takenAt) {
        this(subject, correctAnswers, totalQuestions, percentage, takenAt, null);
    }

    public Score(String subject,
                 int correctAnswers,
                 int totalQuestions,
                 double percentage,
                 long takenAt,
                 String difficulty) {
        this.subject = subject;
        this.correctAnswers = correctAnswers;
        this.totalQuestions = totalQuestions;
        this.percentage = percentage;
        this.takenAt = takenAt;
        this.difficulty = difficulty;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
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
