package com.example.quizbyte.util;

import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Arrays;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class PasswordHasher {

    private static final int SALT_BYTES = 16;
    private static final int ITERATIONS = 10_000;
    private static final int KEY_LENGTH_BITS = 256;
    private static final String ALGORITHM = "PBKDF2WithHmacSHA1";
    private static final char[] BASE64_CHARS =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/".toCharArray();

    private PasswordHasher() {
    }

    public static String generateSalt() {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        return encodeBase64(salt);
    }

    public static String hash(String password, String salt) {
        if (password == null) {
            throw new IllegalArgumentException("Password must not be null");
        }
        if (salt == null || salt.isEmpty()) {
            throw new IllegalArgumentException("Salt must not be null or empty");
        }

        char[] passwordChars = password.toCharArray();
        byte[] saltBytes = decodeBase64(salt);
        PBEKeySpec spec = new PBEKeySpec(passwordChars, saltBytes, ITERATIONS, KEY_LENGTH_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);
            byte[] derived = factory.generateSecret(spec).getEncoded();
            return encodeBase64(derived);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Failed to hash password", e);
        } finally {
            spec.clearPassword();
            Arrays.fill(passwordChars, '\0');
        }
    }

    private static String encodeBase64(byte[] data) {
        StringBuilder out = new StringBuilder(((data.length + 2) / 3) * 4);
        for (int i = 0; i < data.length; i += 3) {
            int b0 = data[i] & 0xFF;
            int b1 = (i + 1 < data.length) ? (data[i + 1] & 0xFF) : 0;
            int b2 = (i + 2 < data.length) ? (data[i + 2] & 0xFF) : 0;

            out.append(BASE64_CHARS[b0 >> 2]);
            out.append(BASE64_CHARS[((b0 & 0x03) << 4) | (b1 >> 4)]);
            out.append((i + 1 < data.length) ? BASE64_CHARS[((b1 & 0x0F) << 2) | (b2 >> 6)] : '=');
            out.append((i + 2 < data.length) ? BASE64_CHARS[b2 & 0x3F] : '=');
        }
        return out.toString();
    }

    private static byte[] decodeBase64(String input) {
        String s = input.trim();
        if (s.length() % 4 != 0) {
            throw new IllegalArgumentException("Invalid Base64 salt length");
        }
        int padding = 0;
        if (s.endsWith("==")) {
            padding = 2;
        } else if (s.endsWith("=")) {
            padding = 1;
        }
        byte[] out = new byte[(s.length() * 3) / 4 - padding];
        int outIdx = 0;
        for (int i = 0; i < s.length(); i += 4) {
            int c0 = base64Index(s.charAt(i));
            int c1 = base64Index(s.charAt(i + 1));
            char ch2 = s.charAt(i + 2);
            char ch3 = s.charAt(i + 3);
            int c2 = (ch2 == '=') ? 0 : base64Index(ch2);
            int c3 = (ch3 == '=') ? 0 : base64Index(ch3);

            int triple = (c0 << 18) | (c1 << 12) | (c2 << 6) | c3;
            out[outIdx++] = (byte) ((triple >> 16) & 0xFF);
            if (ch2 != '=') {
                out[outIdx++] = (byte) ((triple >> 8) & 0xFF);
            }
            if (ch3 != '=') {
                out[outIdx++] = (byte) (triple & 0xFF);
            }
        }
        return out;
    }

    private static int base64Index(char c) {
        if (c >= 'A' && c <= 'Z') {
            return c - 'A';
        }
        if (c >= 'a' && c <= 'z') {
            return c - 'a' + 26;
        }
        if (c >= '0' && c <= '9') {
            return c - '0' + 52;
        }
        if (c == '+') {
            return 62;
        }
        if (c == '/') {
            return 63;
        }
        throw new IllegalArgumentException("Invalid Base64 character: " + c);
    }
}
