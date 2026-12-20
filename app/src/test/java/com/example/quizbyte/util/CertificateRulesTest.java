package com.example.quizbyte.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CertificateRulesTest {

    @Test
    public void eligibilityThreshold() {
        assertFalse(CertificateRules.isEligible(59.9));
        assertTrue(CertificateRules.isEligible(60.0));
        assertTrue(CertificateRules.isEligible(100.0));
    }

    @Test
    public void formatCertificateIdIsDeterministicSixDigits() {
        String id1 = CertificateRules.formatCertificateId("c1700000000000_ab12cd34");
        String id1Repeat = CertificateRules.formatCertificateId("c1700000000000_ab12cd34");
        String id2 = CertificateRules.formatCertificateId("c1700000000001_ef56ab78");

        assertTrue(id1.matches("QB-\\d{6}"));
        assertEquals(id1, id1Repeat);
        assertNotEquals(id1, id2);
    }
}
