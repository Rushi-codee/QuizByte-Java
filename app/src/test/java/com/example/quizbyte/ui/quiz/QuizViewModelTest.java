package com.example.quizbyte.ui.quiz;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import com.example.quizbyte.data.question.Difficulty;
import com.example.quizbyte.data.question.Question;
import com.example.quizbyte.data.question.QuestionRepository;
import com.example.quizbyte.data.question.QuestionSource;

import org.junit.Rule;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

public class QuizViewModelTest {

    @Rule
    public InstantTaskExecutorRule instantTaskExecutorRule = new InstantTaskExecutorRule();

    private static final class FakeClock implements TimerState.Clock {
        long nowMs = 1_000L;

        @Override
        public long elapsedRealtime() {
            return nowMs;
        }
    }

    private static final QuizViewModel.TickScheduler NO_OP_SCHEDULER =
            new QuizViewModel.TickScheduler() {
                @Override
                public void schedule(Runnable runnable, long delayMs) {
                }

                @Override
                public void cancel(Runnable runnable) {
                }
            };

    @Test
    public void answerCountingAndQuizFlow() {
        List<Question> fakeQuestions = Arrays.asList(
                new Question("q1", "python", "Q1?",
                        Arrays.asList("A1", "B1", "C1", "D1"), 1, "Exp 1"),
                new Question("q2", "python", "Q2?",
                        Arrays.asList("A2", "B2", "C2", "D2"), 2, "Exp 2")
        );

        QuestionSource fakeSource = (subjectId, difficulty, count, callback) ->
                callback.onSuccess(fakeQuestions);

        FakeClock clock = new FakeClock();
        QuizViewModel vm = new QuizViewModel(
                new Application(), new QuestionRepository(fakeSource), clock, NO_OP_SCHEDULER);
        vm.loadQuestions("python", Difficulty.MEDIUM);

        assertEquals(Integer.valueOf(0), vm.getCurrentIndex().getValue());
        assertEquals(Integer.valueOf(0), vm.getCorrectCount().getValue());

        // Select correct answer (index 1)
        vm.selectOption(1);
        assertEquals(Integer.valueOf(1), vm.getCorrectCount().getValue());
        assertEquals(Integer.valueOf(1), vm.getSelectedOptionIndex().getValue());

        // Subsequent timeout tick must NOT mark unanswered or alter score
        clock.nowMs += 20_000L;
        vm.onTimerTick();
        assertEquals(Integer.valueOf(0), vm.getUnansweredCount().getValue());
        assertEquals(Integer.valueOf(1), vm.getCorrectCount().getValue());

        // Advance to question 2
        vm.nextQuestion();
        assertEquals(Integer.valueOf(1), vm.getCurrentIndex().getValue());
        assertEquals(Integer.valueOf(QuizViewModel.NO_SELECTION),
                vm.getSelectedOptionIndex().getValue());
        assertFalse(Boolean.TRUE.equals(vm.getQuizFinished().getValue()));

        // Select wrong answer (index 0, correct is 2)
        vm.selectOption(0);
        assertEquals(Integer.valueOf(1), vm.getCorrectCount().getValue());

        // Finish quiz
        vm.nextQuestion();
        assertTrue(Boolean.TRUE.equals(vm.getQuizFinished().getValue()));
    }

    @Test
    public void timeoutMarksUnansweredAndPreventsSubsequentAnswerScoring() {
        List<Question> fakeQuestions = Arrays.asList(
                new Question("q1", "python", "Q1?",
                        Arrays.asList("A1", "B1", "C1", "D1"), 1, "Exp 1")
        );
        QuestionSource fakeSource = (subjectId, difficulty, count, callback) ->
                callback.onSuccess(fakeQuestions);

        FakeClock clock = new FakeClock();
        QuizViewModel vm = new QuizViewModel(
                new Application(), new QuestionRepository(fakeSource), clock, NO_OP_SCHEDULER);
        vm.loadQuestions("python", Difficulty.EASY);

        // Advance past 15s timer
        clock.nowMs += 15_000L;
        vm.onTimerTick();

        assertTrue(Boolean.TRUE.equals(vm.getTimedOut().getValue()));
        assertEquals(Integer.valueOf(QuizViewModel.TIMED_OUT),
                vm.getSelectedOptionIndex().getValue());
        assertEquals(Integer.valueOf(1), vm.getUnansweredCount().getValue());
        assertEquals(Integer.valueOf(0), vm.getCorrectCount().getValue());

        // Tapping the correct option after timeout must be ignored
        vm.selectOption(1);
        assertEquals(Integer.valueOf(0), vm.getCorrectCount().getValue());
        assertEquals(Integer.valueOf(1), vm.getUnansweredCount().getValue());
    }

    @Test
    public void optionShufflingKeepsCorrectIndexPointingToCorrectAnswer() {
        List<String> originalOptions = Arrays.asList("Alpha", "Beta", "Gamma", "Delta");
        int originalCorrectIndex = 2;
        Question original = new Question(
                "q1", "python", "Pick Gamma?", originalOptions, originalCorrectIndex, "Gamma is right");

        for (long seed = 0; seed < 50; seed++) {
            Question shuffled = original.withShuffledOptions(new Random(seed));
            assertEquals(4, shuffled.getOptions().size());
            assertEquals(new HashSet<>(originalOptions), new HashSet<>(shuffled.getOptions()));
            assertEquals("Gamma", shuffled.getOptions().get(shuffled.getCorrectIndex()));
        }
    }
}
