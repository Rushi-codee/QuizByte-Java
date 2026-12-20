package com.example.quizbyte.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import com.example.quizbyte.data.entity.User;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class FirestoreProfileMapperTest {

    @Test
    public void toMap_containsExactFieldsWithNoNullValuesAndNoForbiddenFields() {
        User user = new User("Ada Lovelace", "Ada@Example.com", "hash", "salt", 1700000000000L);
        user.setId(7);
        user.setPhotoPath("/data/user/0/com.example.quizbyte/files/profile/7.jpg");
        user.setCollege(null);
        user.setBranch("  CS  ");
        user.setInterests("Java, Python");

        Map<String, Object> map = FirestoreProfileMapper.toMap(user, 1700000005000L);

        Set<String> expectedKeys = new HashSet<>(Arrays.asList(
                "name", "email", "college", "branch", "yearOfStudy", "country",
                "phone", "interests", "bio", "githubUrl", "linkedinUrl",
                "createdAt", "updatedAt"
        ));
        assertEquals(expectedKeys, map.keySet());

        for (Map.Entry<String, Object> entry : map.entrySet()) {
            assertNotNull("Value must not be null for " + entry.getKey(), entry.getValue());
        }

        assertEquals("Ada Lovelace", map.get("name"));
        assertEquals("ada@example.com", map.get("email"));
        assertEquals("", map.get("college"));
        assertEquals("CS", map.get("branch"));
        assertEquals("Java, Python", map.get("interests"));
        assertEquals(1700000000000L, map.get("createdAt"));
        assertEquals(1700000005000L, map.get("updatedAt"));

        assertFalse(map.containsKey("photoPath"));
        assertFalse(map.containsKey("passwordHash"));
        assertFalse(map.containsKey("salt"));
        assertFalse(map.containsKey("id"));
    }

    @Test
    public void applyToUser_updatesProfileFieldsWithoutTouchingPhotoPath() {
        User user = new User("Old Name", "old@example.com", "hash", "salt", 1000L);
        user.setPhotoPath("/local/photo/1.jpg");

        Map<String, Object> cloud = FirestoreProfileMapper.toMap(
                new User("Grace Hopper", "grace@example.com", "x", "y", 2000L), 3000L);
        cloud.put("college", "Yale");
        cloud.put("branch", "");
        cloud.put("githubUrl", "https://github.com/grace");

        FirestoreProfileMapper.applyToUser(cloud, user, "grace@example.com");

        assertEquals("Grace Hopper", user.getName());
        assertEquals("grace@example.com", user.getEmail());
        assertEquals("Yale", user.getCollege());
        assertNull(user.getBranch());
        assertEquals("https://github.com/grace", user.getGithubUrl());
        assertEquals("/local/photo/1.jpg", user.getPhotoPath());
        assertEquals(2000L, user.getCreatedAt());
    }
}
