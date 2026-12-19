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

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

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
        authRepository = new AuthRepository(context, db.userDao());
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
