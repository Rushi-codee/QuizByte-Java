package com.example.quizbyte.util;

import static org.junit.Assert.assertEquals;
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

    @Test
    public void validateCollegeAndBranch_cases() {
        assertNull(Validator.validateCollege(null, null));
        assertNull(Validator.validateCollege(null, "   "));
        assertNull(Validator.validateCollege(null, "A".repeat(100)));
        assertNotNull(Validator.validateCollege(null, "A".repeat(101)));

        assertNull(Validator.validateBranch(null, null));
        assertNull(Validator.validateBranch(null, "Computer Science"));
        assertNull(Validator.validateBranch(null, "B".repeat(60)));
        assertNotNull(Validator.validateBranch(null, "B".repeat(61)));
    }

    @Test
    public void validateYearAndCountry_cases() {
        assertNull(Validator.validateYearOfStudy(null, null));
        assertNull(Validator.validateYearOfStudy(null, "3rd year"));
        assertNull(Validator.validateYearOfStudy(null, "Working professional"));
        assertNotNull(Validator.validateYearOfStudy(null, "10th year"));

        assertNull(Validator.validateCountry(null, ""));
        assertNull(Validator.validateCountry(null, "India"));
        assertNull(Validator.validateCountry(null, "United States"));
        assertNotNull(Validator.validateCountry(null, "Atlantis"));
    }

    @Test
    public void validatePhone_cases() {
        assertNull(Validator.validatePhone(null, null));
        assertNull(Validator.validatePhone(null, "  "));
        assertNull(Validator.validatePhone(null, "+919876543210"));
        assertNull(Validator.validatePhone(null, "1234567"));
        assertNotNull(Validator.validatePhone(null, "123456"));
        assertNotNull(Validator.validatePhone(null, "+1234567890123456"));
        assertNotNull(Validator.validatePhone(null, "987-654-3210"));
    }

    @Test
    public void validateInterestsAndBio_cases() {
        assertNull(Validator.validateInterests(null, null));
        assertNull(Validator.validateInterests(null, "Java, Python, SQL, Go, Rust"));
        assertEquals("Java, Python", Validator.normalizeInterests("  Java ,  Python , "));
        assertNotNull(Validator.validateInterests(null, "a, b, c, d, e, f"));
        assertNotNull(Validator.validateInterests(null, "A".repeat(21)));

        assertNull(Validator.validateBio(null, null));
        assertNull(Validator.validateBio(null, "B".repeat(200)));
        assertNotNull(Validator.validateBio(null, "B".repeat(201)));
    }

    @Test
    public void validateUrls_cases() {
        assertNull(Validator.validateGithubUrl(null, null));
        assertNull(Validator.validateGithubUrl(null, "https://github.com/octocat"));
        assertNotNull(Validator.validateGithubUrl(null, "http://github.com/octocat"));
        assertNotNull(Validator.validateGithubUrl(null, "https://gitlab.com/octocat"));
        assertNotNull(Validator.validateGithubUrl(null, "https://github.com/" + "a".repeat(90)));

        assertNull(Validator.validateLinkedinUrl(null, ""));
        assertNull(Validator.validateLinkedinUrl(null, "https://www.linkedin.com/in/ada"));
        assertNull(Validator.validateLinkedinUrl(null, "https://linkedin.com/in/ada"));
        assertNotNull(Validator.validateLinkedinUrl(null, "http://linkedin.com/in/ada"));
        assertNotNull(Validator.validateLinkedinUrl(null, "https://example.com/in/ada"));
    }
}
