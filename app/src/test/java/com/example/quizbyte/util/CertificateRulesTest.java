package com.example.quizbyte.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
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
    public void formatCertificateIdZeroPadsToSixDigits() {
        assertEquals("QB-000001", CertificateRules.formatCertificateId(1));
        assertEquals("QB-000123", CertificateRules.formatCertificateId(123));
        assertEquals("QB-999999", CertificateRules.formatCertificateId(999999));
    }
}
