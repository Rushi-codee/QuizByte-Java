package com.example.quizbyte.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.quizbyte.R;
import com.example.quizbyte.databinding.ActivityQuizResultBinding;

public class QuizResultActivity extends AppCompatActivity {

    public static final String EXTRA_SUBJECT_ID = "extra_subject_id";
    public static final String EXTRA_SUBJECT_NAME = "extra_subject_name";
    public static final String EXTRA_CORRECT_COUNT = "extra_correct_count";
    public static final String EXTRA_TOTAL_COUNT = "extra_total_count";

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

        String subjectId = getIntent().getStringExtra(EXTRA_SUBJECT_ID);
        String subjectName = getIntent().getStringExtra(EXTRA_SUBJECT_NAME);
        int correct = getIntent().getIntExtra(EXTRA_CORRECT_COUNT, 0);
        int total = getIntent().getIntExtra(EXTRA_TOTAL_COUNT, 0);

        int percentage = total > 0 ? Math.round((correct * 100f) / total) : 0;

        binding.resultSubjectText.setText(subjectName != null ? subjectName : "");
        binding.resultScoreText.setText(getString(R.string.result_score, correct, total));
        binding.resultPercentageText.setText(getString(R.string.result_percentage, percentage));
        binding.resultBandText.setText(
                percentage >= 60 ? R.string.result_band_high : R.string.result_band_low);

        binding.tryAgainButton.setOnClickListener(v -> {
            Intent intent = new Intent(this, QuizActivity.class);
            intent.putExtra(QuizActivity.EXTRA_SUBJECT_ID, subjectId);
            intent.putExtra(QuizActivity.EXTRA_SUBJECT_NAME, subjectName);
            startActivity(intent);
            finish();
        });

        binding.backToSubjectsButton.setOnClickListener(v -> finish());
    }
}
