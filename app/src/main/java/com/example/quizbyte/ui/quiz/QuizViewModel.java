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
import com.example.quizbyte.data.question.ai.AiResponseParser;
import com.example.quizbyte.ui.auth.Event;

import java.util.List;

public class QuizViewModel extends AndroidViewModel {

    public static final int FIRST_BATCH_COUNT = 3;
    public static final int DEFAULT_QUESTION_COUNT = 10;
    public static final int NO_SELECTION = -1;

    private final QuestionRepository questionRepository;
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> waitingForMore = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private final MutableLiveData<List<Question>> questions = new MutableLiveData<>(null);
    private final MutableLiveData<Integer> currentIndex = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> selectedOptionIndex = new MutableLiveData<>(NO_SELECTION);
    private final MutableLiveData<Integer> correctCount = new MutableLiveData<>(0);
    private final MutableLiveData<Boolean> quizFinished = new MutableLiveData<>(false);
    private final MutableLiveData<Event<Boolean>> partialLoadNotice = new MutableLiveData<>();

    private boolean loadingSecondBatch = false;
    private boolean secondBatchFailed = false;
    private boolean cleared = false;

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

    public LiveData<Boolean> getWaitingForMore() {
        return waitingForMore;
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

    public LiveData<Event<Boolean>> getPartialLoadNotice() {
        return partialLoadNotice;
    }

    public boolean isExpectingMoreQuestions() {
        return loadingSecondBatch;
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
        cleared = false;
        loadingSecondBatch = false;
        secondBatchFailed = false;
        loading.setValue(true);
        waitingForMore.setValue(false);
        error.setValue(null);
        questions.setValue(null);
        currentIndex.setValue(0);
        selectedOptionIndex.setValue(NO_SELECTION);
        correctCount.setValue(0);
        quizFinished.setValue(false);

        questionRepository.getQuestions(subjectId, subjectName, difficulty, FIRST_BATCH_COUNT,
                new QuestionSource.Callback() {
                    @Override
                    public void onSuccess(List<Question> loaded) {
                        if (cleared) {
                            return;
                        }
                        loading.setValue(false);
                        if (loaded == null || loaded.isEmpty()) {
                            error.setValue("No questions available for this subject.");
                            return;
                        }
                        List<Question> initial = AiResponseParser.mergeUnique(null, loaded);
                        questions.setValue(initial);

                        int remaining = DEFAULT_QUESTION_COUNT - initial.size();
                        if (remaining > 0) {
                            loadSecondBatch(subjectId, subjectName, difficulty, remaining, false);
                        }
                    }

                    @Override
                    public void onError(String message) {
                        if (cleared) {
                            return;
                        }
                        loading.setValue(false);
                        error.setValue(message);
                    }
                });
    }

    private void loadSecondBatch(String subjectId,
                                 String subjectName,
                                 Difficulty difficulty,
                                 int remaining,
                                 boolean isQuietRetry) {
        loadingSecondBatch = true;
        questionRepository.getQuestions(subjectId, subjectName, difficulty, remaining,
                new QuestionSource.Callback() {
                    @Override
                    public void onSuccess(List<Question> loaded) {
                        if (cleared) {
                            return;
                        }
                        loadingSecondBatch = false;
                        List<Question> current = questions.getValue();
                        int previousSize = current != null ? current.size() : 0;
                        List<Question> merged = AiResponseParser.mergeUnique(current, loaded);
                        questions.setValue(merged);

                        if (Boolean.TRUE.equals(waitingForMore.getValue())) {
                            waitingForMore.setValue(false);
                            if (merged.size() > previousSize) {
                                currentIndex.setValue(previousSize);
                                selectedOptionIndex.setValue(NO_SELECTION);
                            } else {
                                secondBatchFailed = true;
                                partialLoadNotice.setValue(new Event<>(true));
                                quizFinished.setValue(true);
                            }
                        }
                    }

                    @Override
                    public void onError(String message) {
                        if (cleared) {
                            return;
                        }
                        if (!isQuietRetry) {
                            loadSecondBatch(subjectId, subjectName, difficulty, remaining, true);
                            return;
                        }
                        loadingSecondBatch = false;
                        secondBatchFailed = true;
                        partialLoadNotice.setValue(new Event<>(true));
                        if (Boolean.TRUE.equals(waitingForMore.getValue())) {
                            waitingForMore.setValue(false);
                            quizFinished.setValue(true);
                        }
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
        if (idx + 1 < list.size()) {
            currentIndex.setValue(idx + 1);
            selectedOptionIndex.setValue(NO_SELECTION);
        } else if (loadingSecondBatch && !secondBatchFailed) {
            waitingForMore.setValue(true);
        } else {
            quizFinished.setValue(true);
        }
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        cleared = true;
        questionRepository.cancelAll();
    }
}
