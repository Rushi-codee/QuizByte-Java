package com.example.quizbyte.ui.quiz;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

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

    public interface TickScheduler {
        void schedule(Runnable runnable, long delayMs);
        void cancel(Runnable runnable);
    }

    public static final int DEFAULT_QUESTION_COUNT = 10;
    public static final int NO_SELECTION = -1;
    public static final int TIMED_OUT = -2;
    private static final long TICK_INTERVAL_MS = 200L;

    private final QuestionRepository questionRepository;
    private final TimerState timerState;
    private final TickScheduler tickScheduler;
    private final Runnable tickRunnable = this::onTimerTick;

    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private final MutableLiveData<List<Question>> questions = new MutableLiveData<>(null);
    private final MutableLiveData<Integer> currentIndex = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> selectedOptionIndex = new MutableLiveData<>(NO_SELECTION);
    private final MutableLiveData<Integer> correctCount = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> unansweredCount = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> remainingSeconds = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> totalTimerSeconds = new MutableLiveData<>(0);
    private final MutableLiveData<Boolean> timerWarning = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> timedOut = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> quizFinished = new MutableLiveData<>(false);

    private Difficulty activeDifficulty = Difficulty.MEDIUM;

    public QuizViewModel(@NonNull Application application) {
        this(
                application,
                new QuestionRepository(application),
                SystemClock::elapsedRealtime,
                new MainHandlerScheduler()
        );
    }

    public QuizViewModel(@NonNull Application application,
                         QuestionRepository questionRepository,
                         TimerState.Clock clock,
                         TickScheduler tickScheduler) {
        super(application);
        this.questionRepository = questionRepository;
        this.timerState = new TimerState(clock);
        this.tickScheduler = tickScheduler;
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

    public LiveData<Integer> getUnansweredCount() {
        return unansweredCount;
    }

    public LiveData<Integer> getRemainingSeconds() {
        return remainingSeconds;
    }

    public LiveData<Integer> getTotalTimerSeconds() {
        return totalTimerSeconds;
    }

    public LiveData<Boolean> getTimerWarning() {
        return timerWarning;
    }

    public LiveData<Boolean> getTimedOut() {
        return timedOut;
    }

    public LiveData<Boolean> getQuizFinished() {
        return quizFinished;
    }

    public void loadIfNeeded(String subjectId, Difficulty difficulty) {
        List<Question> existing = questions.getValue();
        if (existing != null && !existing.isEmpty()) {
            return;
        }
        if (Boolean.TRUE.equals(loading.getValue())) {
            return;
        }
        loadQuestions(subjectId, difficulty);
    }

    public void loadQuestions(String subjectId, Difficulty difficulty) {
        this.activeDifficulty = difficulty != null ? difficulty : Difficulty.MEDIUM;
        timerState.stop();
        tickScheduler.cancel(tickRunnable);

        loading.setValue(true);
        error.setValue(null);
        questions.setValue(null);
        currentIndex.setValue(0);
        selectedOptionIndex.setValue(NO_SELECTION);
        correctCount.setValue(0);
        unansweredCount.setValue(0);
        timedOut.setValue(false);
        quizFinished.setValue(false);
        totalTimerSeconds.setValue(activeDifficulty.getTimerSeconds());
        remainingSeconds.setValue(activeDifficulty.getTimerSeconds());
        timerWarning.setValue(false);

        questionRepository.getQuestions(subjectId, activeDifficulty, DEFAULT_QUESTION_COUNT,
                new QuestionSource.Callback() {
                    @Override
                    public void onSuccess(List<Question> loaded) {
                        loading.setValue(false);
                        if (loaded == null || loaded.isEmpty()) {
                            error.setValue("No questions available for this subject.");
                            return;
                        }
                        questions.setValue(loaded);
                        startTimerForCurrentQuestion();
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

        timerState.stop();
        tickScheduler.cancel(tickRunnable);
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
            timerState.stop();
            tickScheduler.cancel(tickRunnable);
            quizFinished.setValue(true);
        } else {
            currentIndex.setValue(idx + 1);
            selectedOptionIndex.setValue(NO_SELECTION);
            timedOut.setValue(false);
            startTimerForCurrentQuestion();
        }
    }

    public void pauseTimer() {
        if (!isQuestionActive()) {
            return;
        }
        timerState.pause();
        tickScheduler.cancel(tickRunnable);
    }

    public void resumeTimer() {
        if (!isQuestionActive()) {
            return;
        }
        timerState.resume();
        if (timerState.isRunning()) {
            remainingSeconds.setValue(timerState.getRemainingSeconds());
            timerWarning.setValue(timerState.isWarning(activeDifficulty.getWarningThresholdSeconds()));
            tickScheduler.cancel(tickRunnable);
            tickScheduler.schedule(tickRunnable, TICK_INTERVAL_MS);
        }
    }

    public void onTimerTick() {
        if (!isQuestionActive()) {
            tickScheduler.cancel(tickRunnable);
            return;
        }
        if (timerState.checkExpired()) {
            tickScheduler.cancel(tickRunnable);
            remainingSeconds.setValue(0);
            timerWarning.setValue(true);
            selectedOptionIndex.setValue(TIMED_OUT);
            timedOut.setValue(true);
            int prevUnanswered = unansweredCount.getValue() != null ? unansweredCount.getValue() : 0;
            unansweredCount.setValue(prevUnanswered + 1);
        } else {
            remainingSeconds.setValue(timerState.getRemainingSeconds());
            timerWarning.setValue(timerState.isWarning(activeDifficulty.getWarningThresholdSeconds()));
            tickScheduler.schedule(tickRunnable, TICK_INTERVAL_MS);
        }
    }

    private void startTimerForCurrentQuestion() {
        int seconds = activeDifficulty.getTimerSeconds();
        totalTimerSeconds.setValue(seconds);
        remainingSeconds.setValue(seconds);
        timerState.start(seconds);
        timerWarning.setValue(timerState.isWarning(activeDifficulty.getWarningThresholdSeconds()));
        tickScheduler.cancel(tickRunnable);
        tickScheduler.schedule(tickRunnable, TICK_INTERVAL_MS);
    }

    private boolean isQuestionActive() {
        List<Question> list = questions.getValue();
        Integer sel = selectedOptionIndex.getValue();
        return list != null && !list.isEmpty()
                && !Boolean.TRUE.equals(quizFinished.getValue())
                && (sel == null || sel == NO_SELECTION);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        timerState.stop();
        tickScheduler.cancel(tickRunnable);
    }

    private static final class MainHandlerScheduler implements TickScheduler {
        private final Handler handler = new Handler(Looper.getMainLooper());

        @Override
        public void schedule(Runnable runnable, long delayMs) {
            handler.postDelayed(runnable, delayMs);
        }

        @Override
        public void cancel(Runnable runnable) {
            handler.removeCallbacks(runnable);
        }
    }
}
