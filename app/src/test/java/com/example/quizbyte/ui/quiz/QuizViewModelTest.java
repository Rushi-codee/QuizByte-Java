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

    @Test
    public void answerCountingAndQuizFlow() {
        List<Question> fakeQuestions = Arrays.asList(
                new Question("q1", "java", "Q1?",
                        Arrays.asList("A1", "B1", "C1", "D1"), 1, "Exp 1"),
                new Question("q2", "java", "Q2?",
                        Arrays.asList("A2", "B2", "C2", "D2"), 2, "Exp 2")
        );

        QuestionSource fakeSource = (subjectId, subjectName, difficulty, count, callback) ->
                callback.onSuccess(fakeQuestions);

        QuizViewModel vm = new QuizViewModel(
                new Application(), new QuestionRepository(fakeSource));
        vm.loadQuestions("java", "Java", Difficulty.MEDIUM);

        assertEquals(Integer.valueOf(0), vm.getCurrentIndex().getValue());
        assertEquals(Integer.valueOf(0), vm.getCorrectCount().getValue());

        // Select correct answer (index 1)
        vm.selectOption(1);
        assertEquals(Integer.valueOf(1), vm.getCorrectCount().getValue());
        assertEquals(Integer.valueOf(1), vm.getSelectedOptionIndex().getValue());

        // Second tap on same question is ignored
        vm.selectOption(0);
        assertEquals(Integer.valueOf(1), vm.getSelectedOptionIndex().getValue());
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
    public void optionShufflingKeepsCorrectIndexPointingToCorrectAnswer() {
        List<String> originalOptions = Arrays.asList("Alpha", "Beta", "Gamma", "Delta");
        int originalCorrectIndex = 2; // "Gamma"
        Question original = new Question(
                "q1", "java", "Pick Gamma?", originalOptions, originalCorrectIndex, "Gamma is right");

        for (long seed = 0; seed < 50; seed++) {
            Question shuffled = original.withShuffledOptions(new Random(seed));
            assertEquals(4, shuffled.getOptions().size());
            assertEquals(new HashSet<>(originalOptions), new HashSet<>(shuffled.getOptions()));
            assertEquals("Gamma", shuffled.getOptions().get(shuffled.getCorrectIndex()));
        }
    }
}
