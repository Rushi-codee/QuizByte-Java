package com.example.quizbyte.ui.quiz;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.quizbyte.data.repository.BadgeRepository;
import com.example.quizbyte.data.repository.ScoreRepository;

import java.util.Collections;
import java.util.List;

public class QuizResultViewModel extends AndroidViewModel {

    private final ScoreRepository scoreRepository;
    private final BadgeRepository badgeRepository;
    private final MutableLiveData<List<String>> newlyAwardedBadges =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<String> saveError = new MutableLiveData<>(null);
    private boolean saveAttempted = false;

    public QuizResultViewModel(@NonNull Application application) {
        super(application);
        this.scoreRepository = new ScoreRepository(application);
        this.badgeRepository = new BadgeRepository(application);
    }

    public LiveData<List<String>> getNewlyAwardedBadges() {
        return newlyAwardedBadges;
    }

    public LiveData<String> getSaveError() {
        return saveError;
    }

    public void saveResultIfNeeded(int userId, String subject, int correct, int total) {
        if (saveAttempted || userId <= 0) {
            return;
        }
        saveAttempted = true;
        String safeSubject = subject != null ? subject : "";

        scoreRepository.saveScore(userId, safeSubject, correct, total,
                new ScoreRepository.SaveCallback() {
                    @Override
                    public void onSuccess(long scoreId) {
                        badgeRepository.evaluateAndAward(userId,
                                new BadgeRepository.EvaluateCallback() {
                                    @Override
                                    public void onResult(List<String> newlyAwarded) {
                                        newlyAwardedBadges.setValue(newlyAwarded);
                                    }

                                    @Override
                                    public void onError(String message) {
                                        saveError.setValue(message);
                                    }
                                });
                    }

                    @Override
                    public void onError(String message) {
                        saveError.setValue(message);
                    }
                });
    }
}
