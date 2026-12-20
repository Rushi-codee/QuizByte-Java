package com.example.quizbyte.ui.auth;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.quizbyte.data.repository.AuthRepository;

public class AuthViewModel extends AndroidViewModel {

    public static final class AuthResult {
        private final boolean success;
        private final String uid;
        private final String errorMessage;

        private AuthResult(boolean success, String uid, String errorMessage) {
            this.success = success;
            this.uid = uid;
            this.errorMessage = errorMessage;
        }

        public static AuthResult success(String uid) {
            return new AuthResult(true, uid, null);
        }

        public static AuthResult error(String message) {
            return new AuthResult(false, null, message);
        }

        public boolean isSuccess() {
            return success;
        }

        public String getUid() {
            return uid;
        }

        public String getErrorMessage() {
            return errorMessage;
        }
    }

    private final AuthRepository authRepository;
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<Event<AuthResult>> authResult = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> passwordResetSent = new MutableLiveData<>();

    public AuthViewModel(@NonNull Application application) {
        super(application);
        this.authRepository = new AuthRepository(application);
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<Event<AuthResult>> getAuthResult() {
        return authResult;
    }

    public LiveData<Event<Boolean>> getPasswordResetSent() {
        return passwordResetSent;
    }

    public void sendPasswordReset(String email) {
        authRepository.sendPasswordReset(email,
                () -> passwordResetSent.setValue(new Event<>(true)));
    }

    public void login(String email, String password) {
        if (Boolean.TRUE.equals(loading.getValue())) {
            return;
        }
        loading.setValue(true);
        authRepository.login(email, password, new AuthRepository.AuthCallback() {
            @Override
            public void onSuccess(String uid) {
                loading.setValue(false);
                authResult.setValue(new Event<>(AuthResult.success(uid)));
            }

            @Override
            public void onError(String message) {
                loading.setValue(false);
                authResult.setValue(new Event<>(AuthResult.error(message)));
            }
        });
    }

    public void register(String name, String email, String password) {
        register(name, email, password, null, null, null);
    }

    public void register(String name,
                         String email,
                         String password,
                         String college,
                         String yearOfStudy,
                         String country) {
        if (Boolean.TRUE.equals(loading.getValue())) {
            return;
        }
        loading.setValue(true);
        authRepository.register(name, email, password, college, yearOfStudy, country,
                new AuthRepository.AuthCallback() {
                    @Override
                    public void onSuccess(String uid) {
                        loading.setValue(false);
                        authResult.setValue(new Event<>(AuthResult.success(uid)));
                    }

                    @Override
                    public void onError(String message) {
                        loading.setValue(false);
                        authResult.setValue(new Event<>(AuthResult.error(message)));
                    }
                });
    }
}
