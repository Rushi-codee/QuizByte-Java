package com.example.quizbyte.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.quizbyte.R;
import com.example.quizbyte.data.question.Difficulty;
import com.example.quizbyte.data.question.Question;
import com.example.quizbyte.databinding.ActivityQuizBinding;
import com.example.quizbyte.ui.quiz.QuizViewModel;
import com.example.quizbyte.util.MotionHelper;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

public class QuizActivity extends AppCompatActivity {

    public static final String EXTRA_SUBJECT_ID = "extra_subject_id";
    public static final String EXTRA_SUBJECT_NAME = "extra_subject_name";
    public static final String EXTRA_DIFFICULTY = "extra_difficulty";

    private ActivityQuizBinding binding;
    private QuizViewModel viewModel;
    private MaterialCardView[] optionCards;
    private TextView[] optionTexts;
    private ImageView[] optionIcons;
    private String subjectId;
    private String subjectName;
    private Difficulty difficulty;
    private boolean leaveDialogVisible = false;
    private int lastExplanationIndex = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityQuizBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootLayout, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        subjectId = getIntent().getStringExtra(EXTRA_SUBJECT_ID);
        subjectName = getIntent().getStringExtra(EXTRA_SUBJECT_NAME);
        if (subjectId == null || subjectId.isEmpty()) {
            finish();
            return;
        }
        if (subjectName == null || subjectName.isEmpty()) {
            subjectName = subjectId;
        }
        difficulty = parseDifficulty(getIntent().getStringExtra(EXTRA_DIFFICULTY));

        binding.topAppBar.setTitle(subjectName);
        binding.topAppBar.setNavigationOnClickListener(v ->
                getOnBackPressedDispatcher().onBackPressed());
        binding.difficultyChip.setText(difficulty.getDisplayName(this));

        optionCards = new MaterialCardView[]{
                binding.optionCard0,
                binding.optionCard1,
                binding.optionCard2,
                binding.optionCard3
        };
        optionTexts = new TextView[]{
                binding.optionText0,
                binding.optionText1,
                binding.optionText2,
                binding.optionText3
        };
        optionIcons = new ImageView[]{
                binding.optionIcon0,
                binding.optionIcon1,
                binding.optionIcon2,
                binding.optionIcon3
        };

        for (int i = 0; i < optionCards.length; i++) {
            final int optionIndex = i;
            MotionHelper.applyPressScale(optionCards[i]);
            optionCards[i].setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                viewModel.selectOption(optionIndex);
            });
        }

        binding.nextButton.setOnClickListener(v -> viewModel.nextQuestion());
        binding.retryButton.setOnClickListener(v -> viewModel.loadQuestions(subjectId, difficulty));
        binding.errorBackButton.setOnClickListener(v -> finish());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                List<Question> loaded = viewModel.getQuestions().getValue();
                if (loaded == null || loaded.isEmpty()) {
                    finish();
                    return;
                }
                leaveDialogVisible = true;
                viewModel.pauseTimer();
                new MaterialAlertDialogBuilder(QuizActivity.this)
                        .setTitle(R.string.quiz_leave_title)
                        .setMessage(R.string.quiz_leave_message)
                        .setNegativeButton(R.string.quiz_leave_stay, (d, w) -> {
                            leaveDialogVisible = false;
                            viewModel.resumeTimer();
                        })
                        .setPositiveButton(R.string.quiz_leave_confirm, (d, w) -> finish())
                        .setOnCancelListener(d -> {
                            leaveDialogVisible = false;
                            viewModel.resumeTimer();
                        })
                        .show();
            }
        });

        viewModel = new ViewModelProvider(this).get(QuizViewModel.class);
        observeViewModel();
        viewModel.loadIfNeeded(subjectId, difficulty);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (viewModel != null && !leaveDialogVisible) {
            viewModel.resumeTimer();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (viewModel != null) {
            viewModel.pauseTimer();
        }
    }

    private void observeViewModel() {
        viewModel.getLoading().observe(this, isLoading -> renderUiState());
        viewModel.getError().observe(this, err -> renderUiState());
        viewModel.getQuestions().observe(this, list -> renderUiState());
        viewModel.getCurrentIndex().observe(this, idx -> renderUiState());
        viewModel.getSelectedOptionIndex().observe(this, sel -> renderUiState());
        viewModel.getTimedOut().observe(this, timedOut -> renderUiState());
        viewModel.getRemainingSeconds().observe(this, rem -> renderTimer());
        viewModel.getTotalTimerSeconds().observe(this, total -> renderTimer());
        viewModel.getTimerWarning().observe(this, warn -> renderTimer());

        viewModel.getQuizFinished().observe(this, finished -> {
            if (!Boolean.TRUE.equals(finished)) {
                return;
            }
            List<Question> list = viewModel.getQuestions().getValue();
            int total = list != null ? list.size() : 0;
            Integer correct = viewModel.getCorrectCount().getValue();
            Integer unanswered = viewModel.getUnansweredCount().getValue();

            Intent intent = new Intent(this, QuizResultActivity.class);
            intent.putExtra(QuizResultActivity.EXTRA_SUBJECT_ID, subjectId);
            intent.putExtra(QuizResultActivity.EXTRA_SUBJECT_NAME, subjectName);
            intent.putExtra(QuizResultActivity.EXTRA_DIFFICULTY, difficulty.name());
            intent.putExtra(QuizResultActivity.EXTRA_CORRECT_COUNT, correct != null ? correct : 0);
            intent.putExtra(QuizResultActivity.EXTRA_TOTAL_COUNT, total);
            intent.putExtra(QuizResultActivity.EXTRA_UNANSWERED_COUNT,
                    unanswered != null ? unanswered : 0);
            startActivity(intent);
            finish();
        });
    }

    private void renderTimer() {
        int remaining = viewModel.getRemainingSeconds().getValue() != null
                ? viewModel.getRemainingSeconds().getValue()
                : 0;
        int total = viewModel.getTotalTimerSeconds().getValue() != null
                ? viewModel.getTotalTimerSeconds().getValue()
                : difficulty.getTimerSeconds();

        binding.timerText.setText(getString(R.string.quiz_timer_seconds, remaining));
        binding.timerProgressRing.setMax(Math.max(1, total));
        binding.timerProgressRing.setProgress(Math.max(0, remaining));

        boolean isWarning = Boolean.TRUE.equals(viewModel.getTimerWarning().getValue());
        int timerColor = ContextCompat.getColor(
                this, isWarning ? R.color.qb_error : R.color.qb_primary);
        binding.timerText.setTextColor(timerColor);
        binding.timerProgressRing.setIndicatorColor(timerColor);
    }

    private void renderUiState() {
        boolean loading = Boolean.TRUE.equals(viewModel.getLoading().getValue());
        String error = viewModel.getError().getValue();
        List<Question> list = viewModel.getQuestions().getValue();

        if (loading) {
            binding.loadingMessageText.setText(R.string.quiz_loading);
            binding.loadingContainer.setVisibility(View.VISIBLE);
            binding.errorContainer.setVisibility(View.GONE);
            binding.quizScrollView.setVisibility(View.GONE);
            return;
        }

        if (error != null) {
            binding.loadingContainer.setVisibility(View.GONE);
            binding.errorContainer.setVisibility(View.VISIBLE);
            binding.quizScrollView.setVisibility(View.GONE);
            binding.errorMessageText.setText(error);
            return;
        }

        if (list == null || list.isEmpty()) {
            return;
        }

        binding.loadingContainer.setVisibility(View.GONE);
        binding.errorContainer.setVisibility(View.GONE);
        binding.quizScrollView.setVisibility(View.VISIBLE);

        int index = viewModel.getCurrentIndex().getValue() != null
                ? viewModel.getCurrentIndex().getValue()
                : 0;
        if (index < 0 || index >= list.size()) {
            return;
        }

        Question question = list.get(index);
        int total = list.size();
        binding.progressLabelText.setText(getString(R.string.quiz_progress_label, index + 1, total));
        binding.quizProgressBar.setMax(total);
        binding.quizProgressBar.setProgress(index + 1);
        binding.questionText.setText(question.getText());

        int selected = viewModel.getSelectedOptionIndex().getValue() != null
                ? viewModel.getSelectedOptionIndex().getValue()
                : QuizViewModel.NO_SELECTION;
        boolean answered = selected != QuizViewModel.NO_SELECTION;
        boolean isTimedOut = Boolean.TRUE.equals(viewModel.getTimedOut().getValue())
                || selected == QuizViewModel.TIMED_OUT;

        binding.timesUpBanner.setVisibility(isTimedOut ? View.VISIBLE : View.GONE);

        int surfaceColor = ContextCompat.getColor(this, R.color.qb_surface);
        int outlineColor = ContextCompat.getColor(this, R.color.qb_card_outline);
        int successBg = ContextCompat.getColor(this, R.color.qb_success_surface);
        int successStroke = ContextCompat.getColor(this, R.color.qb_success);
        int errorBg = ContextCompat.getColor(this, R.color.qb_error_surface);
        int errorStroke = ContextCompat.getColor(this, R.color.qb_error);
        int strokeDefaultPx = getResources().getDimensionPixelSize(R.dimen.card_stroke);
        int strokeHighlightPx = Math.max(strokeDefaultPx * 2, 4);

        List<String> options = question.getOptions();
        for (int i = 0; i < optionCards.length; i++) {
            MaterialCardView card = optionCards[i];
            TextView optionText = optionTexts[i];
            ImageView icon = optionIcons[i];

            optionText.setText(options.get(i));
            card.setEnabled(!answered);
            card.setClickable(!answered);

            if (!answered) {
                card.setCardBackgroundColor(surfaceColor);
                card.setStrokeColor(outlineColor);
                card.setStrokeWidth(strokeDefaultPx);
                icon.setVisibility(View.GONE);
            } else if (i == question.getCorrectIndex()) {
                card.setCardBackgroundColor(successBg);
                card.setStrokeColor(successStroke);
                card.setStrokeWidth(strokeHighlightPx);
                icon.setImageResource(R.drawable.ic_check);
                icon.setColorFilter(successStroke);
                icon.setContentDescription(getString(R.string.cd_correct_icon));
                icon.setVisibility(View.VISIBLE);
            } else if (i == selected) {
                card.setCardBackgroundColor(errorBg);
                card.setStrokeColor(errorStroke);
                card.setStrokeWidth(strokeHighlightPx);
                icon.setImageResource(R.drawable.ic_close);
                icon.setColorFilter(errorStroke);
                icon.setContentDescription(getString(R.string.cd_wrong_icon));
                icon.setVisibility(View.VISIBLE);
            } else {
                card.setCardBackgroundColor(surfaceColor);
                card.setStrokeColor(outlineColor);
                card.setStrokeWidth(strokeDefaultPx);
                icon.setVisibility(View.GONE);
            }
        }

        if (answered) {
            binding.explanationText.setText(question.getExplanation());
            binding.explanationCard.setVisibility(View.VISIBLE);
            binding.nextButton.setVisibility(View.VISIBLE);
            binding.nextButton.setText(index + 1 >= total ? R.string.quiz_finish : R.string.quiz_next);
            if (lastExplanationIndex != index && MotionHelper.areAnimationsEnabled(this)) {
                lastExplanationIndex = index;
                binding.explanationCard.setAlpha(0f);
                binding.explanationCard.setTranslationY(16f);
                binding.explanationCard.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setDuration(220)
                        .start();
            }
        } else {
            lastExplanationIndex = -1;
            binding.explanationCard.setVisibility(View.GONE);
            binding.nextButton.setVisibility(View.GONE);
        }
    }

    private Difficulty parseDifficulty(String raw) {
        if (raw != null) {
            try {
                return Difficulty.valueOf(raw);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return Difficulty.MEDIUM;
    }
}
