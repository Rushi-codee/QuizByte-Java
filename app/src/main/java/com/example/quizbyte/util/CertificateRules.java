package com.example.quizbyte.util;

import java.util.Locale;

public final class CertificateRules {

    public static final double PASSING_PERCENTAGE = 60.0;

    private CertificateRules() {
    }

    public static boolean isEligible(double percentage) {
        return percentage >= PASSING_PERCENTAGE;
    }

    public static String formatCertificateId(int id) {
        return String.format(Locale.US, "QB-%06d", Math.max(id, 0));
    }
}
