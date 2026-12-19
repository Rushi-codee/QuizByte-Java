package com.example.quizbyte.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;

import org.junit.Test;

public class PasswordHasherTest {

    @Test
    public void samePasswordAndSaltProduceSameHash() {
        String salt = PasswordHasher.generateSalt();
        String hash1 = PasswordHasher.hash("MySecret123!", salt);
        String hash2 = PasswordHasher.hash("MySecret123!", salt);

        assertNotNull(hash1);
        assertFalse(hash1.isEmpty());
        assertEquals(hash1, hash2);
    }

    @Test
    public void differentSaltProducesDifferentHash() {
        String salt1 = PasswordHasher.generateSalt();
        String salt2 = PasswordHasher.generateSalt();

        String hash1 = PasswordHasher.hash("MySecret123!", salt1);
        String hash2 = PasswordHasher.hash("MySecret123!", salt2);

        assertNotEquals(salt1, salt2);
        assertNotEquals(hash1, hash2);
    }

    @Test
    public void hashDiffersFromPlainPassword() {
        String plain = "MySecret123!";
        String salt = PasswordHasher.generateSalt();
        String hashed = PasswordHasher.hash(plain, salt);

        assertNotEquals(plain, hashed);
    }
}
