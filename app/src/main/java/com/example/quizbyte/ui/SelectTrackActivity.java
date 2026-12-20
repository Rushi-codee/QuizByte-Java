package com.example.quizbyte.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.quizbyte.R;
import com.example.quizbyte.data.entity.Score;
import com.example.quizbyte.data.question.Difficulty;
import com.example.quizbyte.data.repository.ScoreRepository;
import com.example.quizbyte.databinding.ActivitySelectTrackBinding;
import com.example.quizbyte.util.MotionHelper;
import com.example.quizbyte.util.SessionManager;

import java.util.List;

public class SelectTrackActivity extends AppCompatActivity {

    public static final String EXTRA_SUBJECT_ID = "extra_subject_id";
    public static final String EXTRA_SUBJECT_NAME = "extra_subject_name";

    private ActivitySelectTrackBinding binding;
    private String subjectId;
    private String subjectName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySelectTrackBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootLayout, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        subjectId = getIntent().getStringExtra(EXTRA_SUBJECT_ID);
        subjectName = getIntent().getStringExtra(EXTRA_SUBJECT_NAME);
        String displaySubject = subjectName != null && !subjectName.isEmpty()
                ? subjectName
                : (subjectId != null ? subjectId : "");

        binding.topAppBar.setTitle(getString(R.string.track_title_format, displaySubject));
        binding.topAppBar.setNavigationOnClickListener(v -> finish());

        binding.easyDescText.setText(getString(
                R.string.track_easy_desc, Difficulty.EASY.getTimerSeconds()));
        binding.mediumDescText.setText(getString(
                R.string.track_medium_desc, Difficulty.MEDIUM.getTimerSeconds()));
        binding.hardDescText.setText(getString(
                R.string.track_hard_desc, Difficulty.HARD.getTimerSeconds()));

        MotionHelper.applyPressScale(binding.easyTrackCard);
        MotionHelper.applyPressScale(binding.mediumTrackCard);
        MotionHelper.applyPressScale(binding.hardTrackCard);

        binding.easyTrackCard.setOnClickListener(v -> startQuiz(Difficulty.EASY));
        binding.mediumTrackCard.setOnClickListener(v -> startQuiz(Difficulty.MEDIUM));
        binding.hardTrackCard.setOnClickListener(v -> startQuiz(Difficulty.HARD));

        int userId = new SessionManager(this).getUserId();
        ScoreRepository scoreRepository = new ScoreRepository(this);
        scoreRepository.getScoresForUser(userId).observe(this, scores ->
                renderBestScores(scores, displaySubject));
    }

    private void renderBestScores(List<Score> scores, String displaySubject) {
        bindBest(binding.easyBestText, findBest(scores, displaySubject, Difficulty.EASY.name()));
        bindBest(binding.mediumBestText, findBest(scores, displaySubject, Difficulty.MEDIUM.name()));
        bindBest(binding.hardBestText, findBest(scores, displaySubject, Difficulty.HARD.name()));
    }

    private Double findBest(List<Score> scores, String displaySubject, String difficultyName) {
        if (scores == null) {
            return null;
        }
        Double best = null;
        for (Score s : scores) {
            boolean sameSubject = displaySubject.equals(s.getSubject())
                    || (subjectId != null && subjectId.equals(s.getSubject()));
            if (sameSubject && difficultyName.equals(s.getDifficulty())) {
                if (best == null || s.getPercentage() > best) {
                    best = s.getPercentage();
                }
            }
        }
        return best;
    }

    private void bindBest(TextView view, Double best) {
        if (best != null) {
            view.setText(getString(R.string.track_best_score, Math.round(best)));
            view.setTextColor(ContextCompat.getColor(this, R.color.qb_primary));
        } else {
            view.setText(R.string.track_not_attempted);
            view.setTextColor(ContextCompat.getColor(this, R.color.qb_text_secondary));
        }
    }

    private void startQuiz(Difficulty difficulty) {
        Intent intent = new Intent(this, QuizActivity.class);
        intent.putExtra(QuizActivity.EXTRA_SUBJECT_ID, subjectId);
        intent.putExtra(QuizActivity.EXTRA_SUBJECT_NAME, subjectName);
        intent.putExtra(QuizActivity.EXTRA_DIFFICULTY, difficulty.name());
        startActivity(intent);
    }
}
