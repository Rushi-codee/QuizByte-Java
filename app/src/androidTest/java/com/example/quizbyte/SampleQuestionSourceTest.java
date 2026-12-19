package com.example.quizbyte;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.quizbyte.data.question.Question;
import com.example.quizbyte.data.question.QuestionSource;
import com.example.quizbyte.data.question.SampleQuestionSource;
import com.example.quizbyte.data.question.Subject;
import com.example.quizbyte.data.question.SubjectCatalog;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

@RunWith(AndroidJUnit4.class)
public class SampleQuestionSourceTest {

    @Test
    public void allSubjectsHaveValidQuestions() throws InterruptedException {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        SampleQuestionSource source = new SampleQuestionSource(context);
        List<Subject> subjects = SubjectCatalog.getAll();
        assertEquals(13, subjects.size());

        for (Subject subject : subjects) {
            CountDownLatch latch = new CountDownLatch(1);
            AtomicReference<List<Question>> loadedRef = new AtomicReference<>();
            AtomicReference<String> errorRef = new AtomicReference<>();

            source.getQuestions(subject.getId(), 10, new QuestionSource.Callback() {
                @Override
                public void onSuccess(List<Question> questions) {
                    loadedRef.set(questions);
                    latch.countDown();
                }

                @Override
                public void onError(String message) {
                    errorRef.set(message);
                    latch.countDown();
                }
            });

            assertTrue("Timed out loading " + subject.getId(), latch.await(5, TimeUnit.SECONDS));
            assertNull("Unexpected error for " + subject.getId() + ": " + errorRef.get(),
                    errorRef.get());

            List<Question> questions = loadedRef.get();
            assertNotNull(questions);
            assertTrue("Subject " + subject.getId() + " has fewer than 5 questions",
                    questions.size() >= 5);

            for (Question q : questions) {
                assertNotNull(q.getText());
                assertFalse(q.getText().trim().isEmpty());
                assertNotNull(q.getExplanation());
                assertFalse(q.getExplanation().trim().isEmpty());
                assertTrue(q.getCorrectIndex() >= 0 && q.getCorrectIndex() <= 3);

                List<String> options = q.getOptions();
                assertNotNull(options);
                assertEquals(4, options.size());
                Set<String> uniqueOptions = new HashSet<>();
                for (String opt : options) {
                    assertNotNull(opt);
                    assertFalse(opt.trim().isEmpty());
                    uniqueOptions.add(opt.trim());
                }
                assertEquals("Options must be distinct for " + q.getId(), 4, uniqueOptions.size());
            }
        }
    }
}
