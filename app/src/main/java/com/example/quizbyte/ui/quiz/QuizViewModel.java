package com.example.quizbyte.ui.quiz;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.quizbyte.data.question.Difficulty;
import com.example.quizbyte.data.question.Question;
import com.example.quizbyte.data.question.QuestionRepository;
import com.example.quizbyte.data.question.QuestionSource;

import java.util.List;

public class QuizViewModel extends AndroidViewModel {

    public static final int DEFAULT_QUESTION_COUNT = 10;
    public static final int NO_SELECTION = -1;

    private final QuestionRepository questionRepository;
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private final MutableLiveData<List<Question>> questions = new MutableLiveData<>(null);
    private final MutableLiveData<Integer> currentIndex = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> selectedOptionIndex = new MutableLiveData<>(NO_SELECTION);
    private final MutableLiveData<Integer> correctCount = new MutableLiveData<>(0);
    private final MutableLiveData<Boolean> quizFinished = new MutableLiveData<>(false);

    public QuizViewModel(@NonNull Application application) {
        this(application, new QuestionRepository());
    }

    public QuizViewModel(@NonNull Application application, QuestionRepository questionRepository) {
        super(application);
        this.questionRepository = questionRepository;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<String> getError() {
        return error;
    }

    public LiveData<List<Question>> getQuestions() {
        return questions;
    }

    public LiveData<Integer> getCurrentIndex() {
        return currentIndex;
    }

    public LiveData<Integer> getSelectedOptionIndex() {
        return selectedOptionIndex;
    }

    public LiveData<Integer> getCorrectCount() {
        return correctCount;
    }

    public LiveData<Boolean> getQuizFinished() {
        return quizFinished;
    }

    public void loadIfNeeded(String subjectId, String subjectName, Difficulty difficulty) {
        List<Question> existing = questions.getValue();
        if (existing != null && !existing.isEmpty()) {
            return;
        }
        if (Boolean.TRUE.equals(loading.getValue())) {
            return;
        }
        loadQuestions(subjectId, subjectName, difficulty);
    }

    public void loadQuestions(String subjectId, String subjectName, Difficulty difficulty) {
        loading.setValue(true);
        error.setValue(null);
        questions.setValue(null);
        currentIndex.setValue(0);
        selectedOptionIndex.setValue(NO_SELECTION);
        correctCount.setValue(0);
        quizFinished.setValue(false);

        questionRepository.getQuestions(subjectId, subjectName, difficulty, DEFAULT_QUESTION_COUNT,
                new QuestionSource.Callback() {
                    @Override
                    public void onSuccess(List<Question> loaded) {
                        loading.setValue(false);
                        if (loaded == null || loaded.isEmpty()) {
                            error.setValue("No questions available for this subject.");
                            return;
                        }
                        questions.setValue(loaded);
                    }

                    @Override
                    public void onError(String message) {
                        loading.setValue(false);
                        error.setValue(message);
                    }
                });
    }

    public void selectOption(int optionIndex) {
        Integer currentSelection = selectedOptionIndex.getValue();
        if (currentSelection != null && currentSelection != NO_SELECTION) {
            return;
        }
        List<Question> list = questions.getValue();
        Integer idx = currentIndex.getValue();
        if (list == null || idx == null || idx < 0 || idx >= list.size()) {
            return;
        }

        selectedOptionIndex.setValue(optionIndex);
        Question current = list.get(idx);
        if (optionIndex == current.getCorrectIndex()) {
            int previous = correctCount.getValue() != null ? correctCount.getValue() : 0;
            correctCount.setValue(previous + 1);
        }
    }

    public void nextQuestion() {
        List<Question> list = questions.getValue();
        Integer idx = currentIndex.getValue();
        if (list == null || idx == null) {
            return;
        }
        if (idx + 1 >= list.size()) {
            quizFinished.setValue(true);
        } else {
            currentIndex.setValue(idx + 1);
            selectedOptionIndex.setValue(NO_SELECTION);
        }
    }
}
