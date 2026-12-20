package com.example.quizbyte.data.entity;

public class Certificate {

    private String id;
    private String subject;
    private double percentage;
    private long issuedAt;

    public Certificate() {
    }

    public Certificate(String subject, double percentage, long issuedAt) {
        this.subject = subject;
        this.percentage = percentage;
        this.issuedAt = issuedAt;
    }

    public Certificate(String id, String subject, double percentage, long issuedAt) {
        this.id = id;
        this.subject = subject;
        this.percentage = percentage;
        this.issuedAt = issuedAt;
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

    public double getPercentage() {
        return percentage;
    }

    public void setPercentage(double percentage) {
        this.percentage = percentage;
    }

    public long getIssuedAt() {
        return issuedAt;
    }

    public void setIssuedAt(long issuedAt) {
        this.issuedAt = issuedAt;
    }
}
