package com.example.quizbyte.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.quizbyte.data.repository.AuthRepository;
import com.example.quizbyte.databinding.ActivityProfileBinding;
import com.example.quizbyte.util.SessionManager;

public class ProfileActivity extends AppCompatActivity {

    private ActivityProfileBinding binding;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileBinding.inflate(getLayoutInflater());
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
                binding.profileNameText.setText(user.getName());
                binding.profileEmailText.setText(user.getEmail());
            } else {
                logoutToLogin();
            }
        });

        binding.logoutButton.setOnClickListener(v -> logoutToLogin());
    }

    private void logoutToLogin() {
        sessionManager.clear();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
