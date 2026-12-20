package com.example.quizbyte.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;

import com.example.quizbyte.R;
import com.example.quizbyte.data.question.Difficulty;
import com.example.quizbyte.data.question.Subject;
import com.example.quizbyte.data.question.SubjectCatalog;
import com.example.quizbyte.data.repository.AuthRepository;
import com.example.quizbyte.databinding.ActivityHomeBinding;
import com.example.quizbyte.ui.home.SubjectAdapter;
import com.example.quizbyte.util.SessionManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class HomeActivity extends AppCompatActivity {

    private ActivityHomeBinding binding;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootLayout, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        sessionManager = new SessionManager(this);
        int userId = sessionManager.getUserId();
        if (userId == SessionManager.NO_USER_ID) {
            logoutToLogin();
            return;
        }

        AuthRepository authRepository = new AuthRepository(this);
        authRepository.getUserById(userId).observe(this, user -> {
            if (user != null) {
                binding.welcomeText.setText(getString(R.string.home_welcome, user.getName()));
            } else {
                logoutToLogin();
            }
        });

        binding.logoutButton.setOnClickListener(v -> logoutToLogin());
        binding.historyButton.setOnClickListener(v ->
                startActivity(new Intent(this, HistoryActivity.class)));
        binding.statsButton.setOnClickListener(v ->
                startActivity(new Intent(this, StatsActivity.class)));
        binding.certificatesButton.setOnClickListener(v ->
                startActivity(new Intent(this, CertificatesActivity.class)));
        binding.profileButton.setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));

        binding.subjectsRecyclerView.setLayoutManager(new GridLayoutManager(this, 2));
        SubjectAdapter adapter = new SubjectAdapter(SubjectCatalog.getAll(), this::openQuiz);
        binding.subjectsRecyclerView.setAdapter(adapter);
    }

    private void openQuiz(Subject subject) {
        Difficulty[] difficulties = Difficulty.values();
        String[] labels = new String[difficulties.length];
        for (int i = 0; i < difficulties.length; i++) {
            Difficulty d = difficulties[i];
            labels[i] = getString(
                    R.string.difficulty_option_format,
                    d.getDisplayName(this),
                    d.getTimerSeconds()
            );
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.difficulty_dialog_title, subject.getDisplayName()))
                .setItems(labels, (dialog, which) -> {
                    Intent intent = new Intent(this, QuizActivity.class);
                    intent.putExtra(QuizActivity.EXTRA_SUBJECT_ID, subject.getId());
                    intent.putExtra(QuizActivity.EXTRA_SUBJECT_NAME, subject.getDisplayName());
                    intent.putExtra(QuizActivity.EXTRA_DIFFICULTY, difficulties[which].name());
                    startActivity(intent);
                })
                .show();
    }

    private void logoutToLogin() {
        sessionManager.clear();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
