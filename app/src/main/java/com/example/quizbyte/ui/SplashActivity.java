package com.example.quizbyte.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;

import com.example.quizbyte.data.entity.User;
import com.example.quizbyte.data.repository.AuthRepository;
import com.example.quizbyte.databinding.ActivitySplashBinding;
import com.example.quizbyte.util.MotionHelper;
import com.example.quizbyte.util.SessionManager;

public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_DELAY_MS = 1000L;

    private ActivitySplashBinding binding;
    private SessionManager sessionManager;
    private AuthRepository authRepository;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable routeRunnable = this::routeNext;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootLayout, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        if (savedInstanceState == null && MotionHelper.areAnimationsEnabled(this)) {
            binding.splashBrandContainer.setAlpha(0f);
            binding.splashBrandContainer.setScaleX(0.9f);
            binding.splashBrandContainer.setScaleY(0.9f);
            binding.splashBrandContainer.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(280)
                    .start();
        }

        sessionManager = new SessionManager(this);
        authRepository = new AuthRepository(this);

        handler.postDelayed(routeRunnable, SPLASH_DELAY_MS);
    }

    private void routeNext() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        int userId = sessionManager.getUserId();
        if (userId == SessionManager.NO_USER_ID) {
            navigateTo(LoginActivity.class);
            return;
        }

        LiveData<User> userLiveData = authRepository.getUserById(userId);
        userLiveData.observe(this, new Observer<User>() {
            @Override
            public void onChanged(User user) {
                userLiveData.removeObserver(this);
                if (user != null) {
                    navigateTo(MainActivity.class);
                } else {
                    sessionManager.clear();
                    navigateTo(LoginActivity.class);
                }
            }
        });
    }

    private void navigateTo(Class<?> target) {
        Intent intent = new Intent(this, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(routeRunnable);
    }
}
