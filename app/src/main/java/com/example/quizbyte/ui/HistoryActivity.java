package com.example.quizbyte.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.quizbyte.data.repository.ScoreRepository;
import com.example.quizbyte.databinding.ActivityHistoryBinding;
import com.example.quizbyte.ui.history.HistoryAdapter;
import com.example.quizbyte.util.SessionManager;

public class HistoryActivity extends AppCompatActivity {

    private ActivityHistoryBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHistoryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootLayout, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        SessionManager sessionManager = new SessionManager(this);
        int userId = sessionManager.getUserId();
        if (userId == SessionManager.NO_USER_ID) {
            redirectToLogin(sessionManager);
            return;
        }

        HistoryAdapter adapter = new HistoryAdapter();
        binding.historyRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        binding.historyRecyclerView.setAdapter(adapter);

        ScoreRepository scoreRepository = new ScoreRepository(this);
        scoreRepository.getScoresForUser(userId).observe(this, scores -> {
            boolean empty = scores == null || scores.isEmpty();
            binding.emptyHistoryText.setVisibility(empty ? View.VISIBLE : View.GONE);
            binding.historyRecyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
            adapter.submitList(scores);
        });
    }

    private void redirectToLogin(SessionManager sessionManager) {
        sessionManager.clear();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
