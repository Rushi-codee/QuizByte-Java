package com.example.quizbyte.data.question;

public class Subject {

    private final String id;
    private final String displayName;
    private final String description;
    private final int iconResId;

    public Subject(String id, String displayName, String description, int iconResId) {
        this.id = id;
        this.displayName = displayName;
        this.description = description;
        this.iconResId = iconResId;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public int getIconResId() {
        return iconResId;
    }
}
