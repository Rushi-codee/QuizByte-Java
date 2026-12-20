package com.example.quizbyte.ui;

import android.animation.ValueAnimator;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.quizbyte.R;
import com.example.quizbyte.data.question.Difficulty;
import com.example.quizbyte.databinding.ActivityQuizResultBinding;
import com.example.quizbyte.ui.quiz.QuizResultViewModel;
import com.example.quizbyte.util.BadgeUiHelper;
import com.example.quizbyte.util.MotionHelper;
import com.example.quizbyte.util.SessionManager;
import com.google.android.material.chip.Chip;

import java.util.List;

public class QuizResultActivity extends AppCompatActivity {

    public static final String EXTRA_SUBJECT_ID = "extra_subject_id";
    public static final String EXTRA_SUBJECT_NAME = "extra_subject_name";
    public static final String EXTRA_DIFFICULTY = "extra_difficulty";
    public static final String EXTRA_CORRECT_COUNT = "extra_correct_count";
    public static final String EXTRA_TOTAL_COUNT = "extra_total_count";
    public static final String EXTRA_UNANSWERED_COUNT = "extra_unanswered_count";

    private ActivityQuizResultBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityQuizResultBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootLayout, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        binding.topAppBar.setNavigationOnClickListener(v -> finish());

        String subjectId = getIntent().getStringExtra(EXTRA_SUBJECT_ID);
        String subjectName = getIntent().getStringExtra(EXTRA_SUBJECT_NAME);
        String difficultyRaw = getIntent().getStringExtra(EXTRA_DIFFICULTY);
        int correct = getIntent().getIntExtra(EXTRA_CORRECT_COUNT, 0);
        int total = getIntent().getIntExtra(EXTRA_TOTAL_COUNT, 0);
        int unanswered = getIntent().getIntExtra(EXTRA_UNANSWERED_COUNT, 0);

        int percentage = total > 0 ? Math.round((correct * 100f) / total) : 0;

        binding.resultSubjectText.setText(subjectName != null ? subjectName : "");
        binding.resultScoreText.setText(getString(R.string.result_correct_of_total, correct, total));
        binding.resultUnansweredText.setText(getString(R.string.result_unanswered, unanswered));

        if (difficultyRaw != null) {
            try {
                Difficulty diff = Difficulty.valueOf(difficultyRaw);
                binding.resultDifficultyChip.setText(diff.getDisplayName(this));
                binding.resultDifficultyChip.setVisibility(View.VISIBLE);
            } catch (IllegalArgumentException e) {
                binding.resultDifficultyChip.setVisibility(View.GONE);
            }
        } else {
            binding.resultDifficultyChip.setVisibility(View.GONE);
        }

        boolean passed = percentage >= 60;
        binding.resultBandText.setText(
                passed ? R.string.result_band_high : R.string.result_band_low);
        binding.resultBandIcon.setImageResource(passed ? R.drawable.ic_trophy : R.drawable.ic_flame);
        binding.resultBandIcon.setContentDescription(getString(
                passed ? R.string.cd_trophy_icon : R.string.cd_flame_icon));

        animateScoreRing(percentage, savedInstanceState == null);

        SessionManager sessionManager = new SessionManager(this);
        QuizResultViewModel viewModel = new ViewModelProvider(this).get(QuizResultViewModel.class);
        viewModel.saveResultIfNeeded(
                sessionManager.getUid(),
                subjectName != null && !subjectName.isEmpty() ? subjectName : subjectId,
                difficultyRaw,
                correct,
                total
        );

        viewModel.getNewlyAwardedBadges().observe(this, this::renderNewBadges);
        viewModel.getIssuedCertificate().observe(this, certificate -> {
            if (certificate != null && certificate.getId() != null
                    && !certificate.getId().isEmpty()) {
                binding.viewCertificateButton.setVisibility(View.VISIBLE);
                binding.viewCertificateButton.setOnClickListener(v -> {
                    Intent intent = new Intent(this, CertificateDetailActivity.class);
                    intent.putExtra(CertificateDetailActivity.EXTRA_CERTIFICATE_ID,
                            certificate.getId());
                    startActivity(intent);
                });
            } else {
                binding.viewCertificateButton.setVisibility(View.GONE);
            }
        });
        viewModel.getSaveError().observe(this, error -> {
            if (error != null && !error.isEmpty()) {
                binding.saveErrorText.setText(getString(R.string.result_save_error));
                binding.saveErrorText.setVisibility(View.VISIBLE);
            }
        });

        binding.tryAgainButton.setOnClickListener(v -> {
            Intent intent = new Intent(this, QuizActivity.class);
            intent.putExtra(QuizActivity.EXTRA_SUBJECT_ID, subjectId);
            intent.putExtra(QuizActivity.EXTRA_SUBJECT_NAME, subjectName);
            if (difficultyRaw != null) {
                intent.putExtra(QuizActivity.EXTRA_DIFFICULTY, difficultyRaw);
            }
            startActivity(intent);
            finish();
        });

        binding.backToSubjectsButton.setOnClickListener(v -> finish());
    }

    private void animateScoreRing(int targetPercentage, boolean animate) {
        if (!animate || !MotionHelper.areAnimationsEnabled(this)) {
            binding.resultScoreRing.setProgress(targetPercentage);
            binding.resultPercentageText.setText(getString(R.string.result_percentage, targetPercentage));
            return;
        }
        ValueAnimator animator = ValueAnimator.ofInt(0, targetPercentage);
        animator.setDuration(800);
        animator.addUpdateListener(anim -> {
            if (binding == null) {
                return;
            }
            int value = (int) anim.getAnimatedValue();
            binding.resultScoreRing.setProgress(value);
            binding.resultPercentageText.setText(getString(R.string.result_percentage, value));
        });
        animator.start();
    }

    private void renderNewBadges(List<String> badgeTypes) {
        binding.newBadgesChipGroup.removeAllViews();
        if (badgeTypes == null || badgeTypes.isEmpty()) {
            binding.newBadgesChipGroup.setVisibility(View.GONE);
            return;
        }
        int surfaceTint = ContextCompat.getColor(this, R.color.qb_surface_tint);
        int textPrimary = ContextCompat.getColor(this, R.color.qb_text_primary);

        for (String badgeType : badgeTypes) {
            Chip chip = new Chip(this);
            String badgeName = BadgeUiHelper.getDisplayName(this, badgeType);
            chip.setText(getString(R.string.result_new_badge, badgeName));
            chip.setClickable(false);
            chip.setCheckable(false);
            chip.setChipBackgroundColor(ColorStateList.valueOf(surfaceTint));
            chip.setTextColor(textPrimary);
            binding.newBadgesChipGroup.addView(chip);
        }
        binding.newBadgesChipGroup.setVisibility(View.VISIBLE);
    }
}
