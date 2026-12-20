package com.example.quizbyte.util;

import androidx.annotation.StringRes;

import com.example.quizbyte.R;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuthException;

public final class FirebaseAuthErrorMapper {

    public static final String CODE_WRONG_PASSWORD = "ERROR_WRONG_PASSWORD";
    public static final String CODE_USER_NOT_FOUND = "ERROR_USER_NOT_FOUND";
    public static final String CODE_INVALID_CREDENTIAL = "ERROR_INVALID_CREDENTIAL";
    public static final String CODE_INVALID_EMAIL = "ERROR_INVALID_EMAIL";
    public static final String CODE_EMAIL_ALREADY_IN_USE = "ERROR_EMAIL_ALREADY_IN_USE";
    public static final String CODE_WEAK_PASSWORD = "ERROR_WEAK_PASSWORD";
    public static final String CODE_TOO_MANY_REQUESTS = "ERROR_TOO_MANY_REQUESTS";
    public static final String CODE_USER_MISMATCH = "ERROR_USER_MISMATCH";

    private FirebaseAuthErrorMapper() {
    }

    @StringRes
    public static int mapAuthErrorRes(String errorCode,
                                      boolean isNetworkError,
                                      boolean isTooManyRequests) {
        if (isNetworkError) {
            return R.string.error_no_internet;
        }
        if (isTooManyRequests || CODE_TOO_MANY_REQUESTS.equals(errorCode)) {
            return R.string.error_too_many_attempts;
        }
        if (errorCode == null) {
            return R.string.error_generic_auth;
        }
        switch (errorCode) {
            case CODE_WRONG_PASSWORD:
            case CODE_USER_NOT_FOUND:
            case CODE_INVALID_CREDENTIAL:
            case CODE_INVALID_EMAIL:
            case CODE_USER_MISMATCH:
                return R.string.error_invalid_credentials;
            case CODE_EMAIL_ALREADY_IN_USE:
                return R.string.error_email_already_exists;
            case CODE_WEAK_PASSWORD:
                return R.string.error_weak_password;
            default:
                return R.string.error_generic_auth;
        }
    }

    @StringRes
    public static int mapReauthErrorRes(String errorCode,
                                        boolean isNetworkError,
                                        boolean isTooManyRequests,
                                        @StringRes int invalidCredentialRes) {
        if (isNetworkError) {
            return R.string.error_no_internet;
        }
        if (isTooManyRequests || CODE_TOO_MANY_REQUESTS.equals(errorCode)) {
            return R.string.error_too_many_attempts;
        }
        if (CODE_WRONG_PASSWORD.equals(errorCode)
                || CODE_INVALID_CREDENTIAL.equals(errorCode)
                || CODE_USER_MISMATCH.equals(errorCode)) {
            return invalidCredentialRes;
        }
        if (CODE_WEAK_PASSWORD.equals(errorCode)) {
            return R.string.error_weak_password;
        }
        return R.string.error_generic_auth;
    }

    @StringRes
    public static int mapException(Exception exception) {
        boolean isNetwork = exception instanceof FirebaseNetworkException;
        boolean isTooMany = exception instanceof FirebaseTooManyRequestsException;
        String code = exception instanceof FirebaseAuthException
                ? ((FirebaseAuthException) exception).getErrorCode()
                : null;
        return mapAuthErrorRes(code, isNetwork, isTooMany);
    }

    @StringRes
    public static int mapReauthException(Exception exception, @StringRes int invalidCredentialRes) {
        boolean isNetwork = exception instanceof FirebaseNetworkException;
        boolean isTooMany = exception instanceof FirebaseTooManyRequestsException;
        String code = exception instanceof FirebaseAuthException
                ? ((FirebaseAuthException) exception).getErrorCode()
                : null;
        return mapReauthErrorRes(code, isNetwork, isTooMany, invalidCredentialRes);
    }
}
