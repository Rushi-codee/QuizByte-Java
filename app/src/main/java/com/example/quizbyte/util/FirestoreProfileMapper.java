package com.example.quizbyte.util;

import com.example.quizbyte.data.entity.User;

import java.util.HashMap;
import java.util.Map;

public final class FirestoreProfileMapper {

    public static final String FIELD_NAME = "name";
    public static final String FIELD_EMAIL = "email";
    public static final String FIELD_COLLEGE = "college";
    public static final String FIELD_BRANCH = "branch";
    public static final String FIELD_YEAR_OF_STUDY = "yearOfStudy";
    public static final String FIELD_COUNTRY = "country";
    public static final String FIELD_PHONE = "phone";
    public static final String FIELD_INTERESTS = "interests";
    public static final String FIELD_BIO = "bio";
    public static final String FIELD_GITHUB_URL = "githubUrl";
    public static final String FIELD_LINKEDIN_URL = "linkedinUrl";
    public static final String FIELD_CREATED_AT = "createdAt";
    public static final String FIELD_UPDATED_AT = "updatedAt";

    private FirestoreProfileMapper() {
    }

    public static Map<String, Object> toMap(User user, long updatedAtMillis) {
        Map<String, Object> map = new HashMap<>();
        long createdAt = user != null && user.getCreatedAt() > 0
                ? user.getCreatedAt()
                : updatedAtMillis;

        map.put(FIELD_NAME, nonNull(user != null ? user.getName() : null));
        map.put(FIELD_EMAIL, Validator.normalizeEmail(user != null ? user.getEmail() : null));
        map.put(FIELD_COLLEGE, nonNull(user != null ? user.getCollege() : null));
        map.put(FIELD_BRANCH, nonNull(user != null ? user.getBranch() : null));
        map.put(FIELD_YEAR_OF_STUDY, nonNull(user != null ? user.getYearOfStudy() : null));
        map.put(FIELD_COUNTRY, nonNull(user != null ? user.getCountry() : null));
        map.put(FIELD_PHONE, nonNull(user != null ? user.getPhone() : null));
        map.put(FIELD_INTERESTS, nonNull(user != null ? user.getInterests() : null));
        map.put(FIELD_BIO, nonNull(user != null ? user.getBio() : null));
        map.put(FIELD_GITHUB_URL, nonNull(user != null ? user.getGithubUrl() : null));
        map.put(FIELD_LINKEDIN_URL, nonNull(user != null ? user.getLinkedinUrl() : null));
        map.put(FIELD_CREATED_AT, createdAt);
        map.put(FIELD_UPDATED_AT, updatedAtMillis);
        return map;
    }

    public static void applyToUser(Map<String, Object> data, User target, String firebaseEmail) {
        if (data == null || target == null) {
            return;
        }
        String name = stringOrNull(data.get(FIELD_NAME));
        if (name != null) {
            target.setName(name);
        }
        String normalizedFirebaseEmail = Validator.normalizeEmail(firebaseEmail);
        if (!normalizedFirebaseEmail.isEmpty()) {
            target.setEmail(normalizedFirebaseEmail);
        } else {
            String cloudEmail = Validator.normalizeEmail(stringOrNull(data.get(FIELD_EMAIL)));
            if (!cloudEmail.isEmpty()) {
                target.setEmail(cloudEmail);
            }
        }
        target.setCollege(stringOrNull(data.get(FIELD_COLLEGE)));
        target.setBranch(stringOrNull(data.get(FIELD_BRANCH)));
        target.setYearOfStudy(stringOrNull(data.get(FIELD_YEAR_OF_STUDY)));
        target.setCountry(stringOrNull(data.get(FIELD_COUNTRY)));
        target.setPhone(stringOrNull(data.get(FIELD_PHONE)));
        target.setInterests(Validator.normalizeInterests(stringOrNull(data.get(FIELD_INTERESTS))));
        target.setBio(stringOrNull(data.get(FIELD_BIO)));
        target.setGithubUrl(stringOrNull(data.get(FIELD_GITHUB_URL)));
        target.setLinkedinUrl(stringOrNull(data.get(FIELD_LINKEDIN_URL)));

        Object createdObj = data.get(FIELD_CREATED_AT);
        if (createdObj instanceof Number) {
            long createdAt = ((Number) createdObj).longValue();
            if (createdAt > 0) {
                target.setCreatedAt(createdAt);
            }
        }
    }

    private static String nonNull(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? "" : trimmed;
    }

    private static String stringOrNull(Object value) {
        if (value == null) {
            return null;
        }
        return Validator.trimToNull(String.valueOf(value));
    }
}
