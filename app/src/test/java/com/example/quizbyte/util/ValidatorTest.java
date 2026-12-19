package com.example.quizbyte.util;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class ValidatorTest {

    @Test
    public void validateName_validCases() {
        assertNull(Validator.validateName(null, "Al"));
        assertNull(Validator.validateName(null, "  Ada Lovelace  "));
        assertNull(Validator.validateName(null, "A".repeat(50)));
    }

    @Test
    public void validateName_invalidCases() {
        assertNotNull(Validator.validateName(null, null));
        assertNotNull(Validator.validateName(null, "   "));
        assertNotNull(Validator.validateName(null, "A"));
        assertNotNull(Validator.validateName(null, "A".repeat(51)));
    }

    @Test
    public void validateEmail_validCases() {
        assertNull(Validator.validateEmail(null, "user@example.com"));
        assertNull(Validator.validateEmail(null, "  User.Name+1@Sub.Domain.org  "));
    }

    @Test
    public void validateEmail_invalidCases() {
        assertNotNull(Validator.validateEmail(null, null));
        assertNotNull(Validator.validateEmail(null, ""));
        assertNotNull(Validator.validateEmail(null, "not-an-email"));
        assertNotNull(Validator.validateEmail(null, "user@"));
        assertNotNull(Validator.validateEmail(null, "@example.com"));
    }

    @Test
    public void validatePassword_validCases() {
        assertNull(Validator.validatePassword(null, "secret12"));
        assertNull(Validator.validatePassword(null, "Passw0rd!"));
    }

    @Test
    public void validatePassword_invalidCases() {
        assertNotNull(Validator.validatePassword(null, null));
        assertNotNull(Validator.validatePassword(null, ""));
        assertNotNull(Validator.validatePassword(null, "abc123"));
        assertNotNull(Validator.validatePassword(null, "onlyletters"));
        assertNotNull(Validator.validatePassword(null, "12345678"));
    }

    @Test
    public void passwordsMatch_cases() {
        assertNull(Validator.passwordsMatch(null, "Passw0rd", "Passw0rd"));
        assertNotNull(Validator.passwordsMatch(null, "Passw0rd", ""));
        assertNotNull(Validator.passwordsMatch(null, "Passw0rd", "Different1"));
    }
}
