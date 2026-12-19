package com.example.quizbyte;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.quizbyte.data.AppDatabase;
import com.example.quizbyte.data.entity.Certificate;
import com.example.quizbyte.data.entity.User;
import com.example.quizbyte.data.repository.CertificateRepository;
import com.example.quizbyte.util.CertificatePdfGenerator;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

@RunWith(AndroidJUnit4.class)
public class CertificateTests {

    private Context context;
    private AppDatabase db;
    private CertificateRepository repository;
    private int user1Id;
    private int user2Id;
    private File generatedFile;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        repository = new CertificateRepository(db.certificateDao());

        user1Id = (int) db.userDao().insert(
                new User("Alice", "alice@example.com", "h1", "s1", 1000L));
        user2Id = (int) db.userDao().insert(
                new User("Bob", "bob@example.com", "h2", "s2", 1000L));
    }

    @After
    public void tearDown() {
        if (generatedFile != null && generatedFile.exists()) {
            //noinspection ResultOfMethodCallIgnored
            generatedFile.delete();
        }
        db.close();
    }

    @Test
    public void issueIfEligibleCreatesAt60AndNoneAt59() throws InterruptedException {
        Certificate below = issueBlocking(user1Id, "Java", 59.0);
        assertNull(below);

        Certificate passing = issueBlocking(user1Id, "Java", 60.0);
        assertNotNull(passing);
        assertTrue(passing.getId() > 0);
        assertEquals("Java", passing.getSubject());
    }

    @Test
    public void userCannotLoadAnotherUsersCertificate() throws InterruptedException {
        Certificate user1Cert = issueBlocking(user1Id, "Python", 90.0);
        assertNotNull(user1Cert);

        Certificate loadedByOwner =
                repository.getCertificateByIdForUserSync(user1Cert.getId(), user1Id);
        assertNotNull(loadedByOwner);

        Certificate loadedByOther =
                repository.getCertificateByIdForUserSync(user1Cert.getId(), user2Id);
        assertNull(loadedByOther);
    }

    @Test
    public void pdfGeneratorCreatesValidPdfFile() throws InterruptedException, IOException {
        Certificate cert = issueBlocking(user1Id, "Kotlin", 85.0);
        assertNotNull(cert);

        generatedFile = CertificatePdfGenerator.generate(context, "Alice Example", cert);
        assertNotNull(generatedFile);
        assertTrue(generatedFile.exists());
        assertTrue(generatedFile.length() > 0);

        byte[] header = new byte[4];
        try (FileInputStream fis = new FileInputStream(generatedFile)) {
            int read = fis.read(header);
            assertEquals(4, read);
        }
        assertEquals("%PDF", new String(header, StandardCharsets.US_ASCII));
    }

    private Certificate issueBlocking(int userId, String subject, double percentage)
            throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Certificate> certRef = new AtomicReference<>();
        AtomicReference<String> errorRef = new AtomicReference<>();

        repository.issueIfEligible(userId, subject, percentage,
                new CertificateRepository.IssueCallback() {
                    @Override
                    public void onResult(Certificate certificate) {
                        certRef.set(certificate);
                        latch.countDown();
                    }

                    @Override
                    public void onError(String message) {
                        errorRef.set(message);
                        latch.countDown();
                    }
                });

        assertTrue("issueIfEligible timed out", latch.await(5, TimeUnit.SECONDS));
        assertNull(errorRef.get());
        return certRef.get();
    }
}
