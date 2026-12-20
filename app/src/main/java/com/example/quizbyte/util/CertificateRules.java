package com.example.quizbyte.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

public final class CertificateRules {

    public static final double PASS_PERCENTAGE = 60.0;

    private CertificateRules() {
    }

    public static boolean isEligible(double percentage) {
        return percentage >= PASS_PERCENTAGE;
    }

    /**
     * Derives a deterministic "QB-xxxxxx" certificate number from the certificate document id
     * so the certificate number is identical across all devices.
     */
    public static String formatCertificateId(String docId) {
        String safe = docId == null ? "" : docId.trim();
        long numeric;
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(safe.getBytes(StandardCharsets.UTF_8));
            numeric = ((long) (digest[0] & 0xFF) << 24)
                    | ((long) (digest[1] & 0xFF) << 16)
                    | ((long) (digest[2] & 0xFF) << 8)
                    | ((long) (digest[3] & 0xFF));
        } catch (NoSuchAlgorithmException e) {
            numeric = Math.abs((long) safe.hashCode());
        }
        long sixDigits = numeric % 1_000_000L;
        return String.format(Locale.US, "QB-%06d", sixDigits);
    }
}
