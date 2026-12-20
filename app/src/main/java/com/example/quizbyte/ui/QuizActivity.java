package com.example.quizbyte.ui;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;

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
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

public class QuizActivity extends AppCompatActivity {

    public static final String EXTRA_SUBJECT_ID = "extra_subject_id";
    public static final String EXTRA_SUBJECT_NAME = "extra_subject_name";
    public static final String EXTRA_DIFFICULTY = "extra_difficulty";

    private static final int COLOR_CORRECT_BG = Color.parseColor("#D1FAE5");
    private static final int COLOR_CORRECT_STROKE = Color.parseColor("#1B5E20");
    private static final int COLOR_WRONG_BG = Color.parseColor("#FEE2E2");
    private static final int COLOR_WRONG_STROKE = Color.parseColor("#B71C1C");
    private static final int COLOR_TIMER_WARNING = Color.parseColor("#B71C1C");

    private ActivityQuizBinding binding;
    private QuizViewModel viewModel;
    private MaterialButton[] optionButtons;
    private String subjectId;
    private String subjectName;
    private Difficulty difficulty;
    private boolean leaveDialogVisible = false;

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

        binding.subjectTitleText.setText(
                getString(R.string.quiz_header_format, subjectName, difficulty.getDisplayName(this)));

        optionButtons = new MaterialButton[]{
                binding.optionButton0,
                binding.optionButton1,
                binding.optionButton2,
                binding.optionButton3
        };

        for (int i = 0; i < optionButtons.length; i++) {
            final int optionIndex = i;
            optionButtons[i].setOnClickListener(v -> viewModel.selectOption(optionIndex));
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
        binding.timerProgressBar.setMax(Math.max(1, total));
        binding.timerProgressBar.setProgress(Math.max(0, remaining));

        int emeraldInk = ContextCompat.getColor(this, R.color.emerald_ink);
        boolean isWarning = Boolean.TRUE.equals(viewModel.getTimerWarning().getValue());
        int timerColor = isWarning ? COLOR_TIMER_WARNING : emeraldInk;
        binding.timerText.setTextColor(timerColor);
        binding.timerProgressBar.setIndicatorColor(timerColor);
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

        binding.timesUpText.setVisibility(isTimedOut ? View.VISIBLE : View.GONE);

        int emeraldInk = ContextCompat.getColor(this, R.color.emerald_ink);
        int champagne = ContextCompat.getColor(this, R.color.champagne);

        List<String> options = question.getOptions();
        for (int i = 0; i < optionButtons.length; i++) {
            MaterialButton btn = optionButtons[i];
            btn.setText(options.get(i));
            btn.setEnabled(!answered);

            if (!answered) {
                btn.setBackgroundTintList(ColorStateList.valueOf(champagne));
                btn.setStrokeColor(ColorStateList.valueOf(emeraldInk));
                btn.setTextColor(emeraldInk);
            } else if (i == question.getCorrectIndex()) {
                btn.setBackgroundTintList(ColorStateList.valueOf(COLOR_CORRECT_BG));
                btn.setStrokeColor(ColorStateList.valueOf(COLOR_CORRECT_STROKE));
                btn.setTextColor(COLOR_CORRECT_STROKE);
            } else if (i == selected) {
                btn.setBackgroundTintList(ColorStateList.valueOf(COLOR_WRONG_BG));
                btn.setStrokeColor(ColorStateList.valueOf(COLOR_WRONG_STROKE));
                btn.setTextColor(COLOR_WRONG_STROKE);
            } else {
                btn.setBackgroundTintList(ColorStateList.valueOf(champagne));
                btn.setStrokeColor(ColorStateList.valueOf(emeraldInk));
                btn.setTextColor(emeraldInk);
            }
        }

        if (answered) {
            binding.explanationText.setText(question.getExplanation());
            binding.explanationText.setVisibility(View.VISIBLE);
            binding.nextButton.setText(
                    index + 1 >= total ? R.string.quiz_finish : R.string.quiz_next);
            binding.nextButton.setVisibility(View.VISIBLE);
        } else {
            binding.explanationText.setVisibility(View.GONE);
            binding.nextButton.setVisibility(View.GONE);
        }
    }

    private static Difficulty parseDifficulty(String raw) {
        if (raw == null || raw.isEmpty()) {
            return Difficulty.MEDIUM;
        }
        try {
            return Difficulty.valueOf(raw);
        } catch (IllegalArgumentException e) {
            return Difficulty.MEDIUM;
        }
    }
}
