package com.example.quizbyte.util;

import static org.junit.Assert.assertEquals;

import com.example.quizbyte.R;

import org.junit.Test;

public class FirebaseAuthErrorMapperTest {

    @Test
    public void mapAuthErrorRes_invalidCredentialsGiveSameGenericMessage() {
        int wrongPass = FirebaseAuthErrorMapper.mapAuthErrorRes(
                FirebaseAuthErrorMapper.CODE_WRONG_PASSWORD, false, false);
        int userNotFound = FirebaseAuthErrorMapper.mapAuthErrorRes(
                FirebaseAuthErrorMapper.CODE_USER_NOT_FOUND, false, false);
        int invalidCred = FirebaseAuthErrorMapper.mapAuthErrorRes(
                FirebaseAuthErrorMapper.CODE_INVALID_CREDENTIAL, false, false);
        int invalidEmail = FirebaseAuthErrorMapper.mapAuthErrorRes(
                FirebaseAuthErrorMapper.CODE_INVALID_EMAIL, false, false);

        assertEquals(R.string.error_invalid_credentials, wrongPass);
        assertEquals(wrongPass, userNotFound);
        assertEquals(wrongPass, invalidCred);
        assertEquals(wrongPass, invalidEmail);
    }

    @Test
    public void mapAuthErrorRes_mapsNetworkRateLimitEmailAndWeakPassword() {
        assertEquals(R.string.error_no_internet,
                FirebaseAuthErrorMapper.mapAuthErrorRes(null, true, false));
        assertEquals(R.string.error_too_many_attempts,
                FirebaseAuthErrorMapper.mapAuthErrorRes(null, false, true));
        assertEquals(R.string.error_too_many_attempts,
                FirebaseAuthErrorMapper.mapAuthErrorRes(
                        FirebaseAuthErrorMapper.CODE_TOO_MANY_REQUESTS, false, false));
        assertEquals(R.string.error_email_already_exists,
                FirebaseAuthErrorMapper.mapAuthErrorRes(
                        FirebaseAuthErrorMapper.CODE_EMAIL_ALREADY_IN_USE, false, false));
        assertEquals(R.string.error_weak_password,
                FirebaseAuthErrorMapper.mapAuthErrorRes(
                        FirebaseAuthErrorMapper.CODE_WEAK_PASSWORD, false, false));
        assertEquals(R.string.error_generic_auth,
                FirebaseAuthErrorMapper.mapAuthErrorRes("UNKNOWN_CODE", false, false));
    }

    @Test
    public void mapReauthErrorRes_mapsWrongCredentialAndNetwork() {
        assertEquals(R.string.error_current_password_incorrect,
                FirebaseAuthErrorMapper.mapReauthErrorRes(
                        FirebaseAuthErrorMapper.CODE_WRONG_PASSWORD,
                        false,
                        false,
                        R.string.error_current_password_incorrect));
        assertEquals(R.string.error_account_password_incorrect,
                FirebaseAuthErrorMapper.mapReauthErrorRes(
                        FirebaseAuthErrorMapper.CODE_INVALID_CREDENTIAL,
                        false,
                        false,
                        R.string.error_account_password_incorrect));
        assertEquals(R.string.error_no_internet,
                FirebaseAuthErrorMapper.mapReauthErrorRes(
                        null, true, false, R.string.error_current_password_incorrect));
    }
}
