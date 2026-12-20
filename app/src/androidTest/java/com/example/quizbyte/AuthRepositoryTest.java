package com.example.quizbyte;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.quizbyte.data.AppDatabase;
import com.example.quizbyte.data.repository.AuthRepository;
import com.example.quizbyte.data.repository.AuthService;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

@RunWith(AndroidJUnit4.class)
public class AuthRepositoryTest {

    private AppDatabase db;
    private AuthRepository authRepository;

    @Before
    public void setUp() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        authRepository = new AuthRepository(context, db.userDao(), new FakeAuthService());
    }

    private static final class FakeAuthService implements AuthService {
        private final Map<String, String> accounts = new HashMap<>();
        private final Map<String, String> displayNames = new HashMap<>();
        private String currentEmail;

        @Override
        public boolean isSignedIn() {
            return currentEmail != null;
        }

        @Override
        public String getCurrentUserUid() {
            return currentEmail != null ? "uid-" + currentEmail.hashCode() : null;
        }

        @Override
        public String getCurrentUserEmail() {
            return currentEmail;
        }

        @Override
        public String getCurrentUserDisplayName() {
            return currentEmail != null ? displayNames.get(currentEmail) : null;
        }

        @Override
        public void signUp(String name, String email, String password, AuthResultCallback callback) {
            if (accounts.containsKey(email)) {
                callback.onError(R.string.error_email_already_exists);
                return;
            }
            accounts.put(email, password);
            displayNames.put(email, name);
            currentEmail = email;
            callback.onSuccess();
        }

        @Override
        public void signIn(String email, String password, AuthResultCallback callback) {
            String stored = accounts.get(email);
            if (stored == null || !stored.equals(password)) {
                callback.onError(R.string.error_invalid_credentials);
                return;
            }
            currentEmail = email;
            callback.onSuccess();
        }

        @Override
        public void sendPasswordReset(String email, AuthResultCallback callback) {
            callback.onSuccess();
        }

        @Override
        public void changePassword(String currentPassword, String newPassword,
                                   AuthResultCallback callback) {
            if (currentEmail == null || !currentPassword.equals(accounts.get(currentEmail))) {
                callback.onError(R.string.error_current_password_incorrect);
                return;
            }
            accounts.put(currentEmail, newPassword);
            callback.onSuccess();
        }

        @Override
        public void reauthenticate(String password, AuthResultCallback callback) {
            if (currentEmail == null || !password.equals(accounts.get(currentEmail))) {
                callback.onError(R.string.error_account_password_incorrect);
                return;
            }
            callback.onSuccess();
        }

        @Override
        public void deleteCurrentUser(AuthResultCallback callback) {
            if (currentEmail == null) {
                callback.onError(R.string.error_account_delete_failed);
                return;
            }
            accounts.remove(currentEmail);
            displayNames.remove(currentEmail);
            currentEmail = null;
            callback.onSuccess();
        }

        @Override
        public void signOut() {
            currentEmail = null;
        }
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void registerSucceedsAndDuplicateEmailFails() throws InterruptedException {
        AuthOutcome first = registerBlocking("Alice", "Alice@Example.com", "Passw0rd");
        assertTrue(first.success);
        assertTrue(first.userId > 0);

        AuthOutcome duplicate = registerBlocking("Alice Two", "alice@example.com", "Passw0rd");
        assertFalse(duplicate.success);
        assertNotNull(duplicate.errorMessage);
    }

    @Test
    public void loginSucceedsWithRightPassword() throws InterruptedException {
        AuthOutcome reg = registerBlocking("Bob", "bob@example.com", "Secret123");
        assertTrue(reg.success);

        AuthOutcome login = loginBlocking("  BOB@example.com ", "Secret123");
        assertTrue(login.success);
        assertEquals(reg.userId, login.userId);
    }

    @Test
    public void loginWrongPasswordAndUnknownEmailGiveSameMessage() throws InterruptedException {
        AuthOutcome reg = registerBlocking("Carol", "carol@example.com", "Secret123");
        assertTrue(reg.success);

        AuthOutcome wrongPassword = loginBlocking("carol@example.com", "WrongPass1");
        AuthOutcome unknownEmail = loginBlocking("nobody@example.com", "WrongPass1");

        assertFalse(wrongPassword.success);
        assertFalse(unknownEmail.success);
        assertNotNull(wrongPassword.errorMessage);
        assertEquals(wrongPassword.errorMessage, unknownEmail.errorMessage);
    }

    private AuthOutcome registerBlocking(String name, String email, String password)
            throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicBoolean success = new AtomicBoolean(false);
        AtomicInteger userId = new AtomicInteger(-1);
        AtomicReference<String> error = new AtomicReference<>();

        authRepository.register(name, email, password, new AuthRepository.AuthCallback() {
            @Override
            public void onSuccess(int id) {
                success.set(true);
                userId.set(id);
                latch.countDown();
            }

            @Override
            public void onError(String message) {
                error.set(message);
                latch.countDown();
            }
        });

        assertTrue("register timed out", latch.await(5, TimeUnit.SECONDS));
        return new AuthOutcome(success.get(), userId.get(), error.get());
    }

    private AuthOutcome loginBlocking(String email, String password) throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicBoolean success = new AtomicBoolean(false);
        AtomicInteger userId = new AtomicInteger(-1);
        AtomicReference<String> error = new AtomicReference<>();

        authRepository.login(email, password, new AuthRepository.AuthCallback() {
            @Override
            public void onSuccess(int id) {
                success.set(true);
                userId.set(id);
                latch.countDown();
            }

            @Override
            public void onError(String message) {
                error.set(message);
                latch.countDown();
            }
        });

        assertTrue("login timed out", latch.await(5, TimeUnit.SECONDS));
        return new AuthOutcome(success.get(), userId.get(), error.get());
    }

    private static final class AuthOutcome {
        final boolean success;
        final int userId;
        final String errorMessage;

        AuthOutcome(boolean success, int userId, String errorMessage) {
            this.success = success;
            this.userId = userId;
            this.errorMessage = errorMessage;
        }
    }
}
