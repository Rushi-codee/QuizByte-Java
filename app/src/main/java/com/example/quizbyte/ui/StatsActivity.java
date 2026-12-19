package com.example.quizbyte.ui;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.quizbyte.R;
import com.example.quizbyte.data.entity.Badge;
import com.example.quizbyte.data.repository.BadgeRepository;
import com.example.quizbyte.data.repository.ScoreRepository;
import com.example.quizbyte.databinding.ActivityStatsBinding;
import com.example.quizbyte.util.BadgeRules;
import com.example.quizbyte.util.BadgeUiHelper;
import com.example.quizbyte.util.SessionManager;
import com.google.android.material.chip.Chip;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class StatsActivity extends AppCompatActivity {

    private ActivityStatsBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStatsBinding.inflate(getLayoutInflater());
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

        ScoreRepository scoreRepository = new ScoreRepository(this);
        BadgeRepository badgeRepository = new BadgeRepository(this);

        scoreRepository.getTotalQuizzes(userId).observe(this, total ->
                binding.totalQuizzesText.setText(String.valueOf(total != null ? total : 0)));

        scoreRepository.getAveragePercentage(userId).observe(this, avg -> {
            int rounded = avg != null ? (int) Math.round(avg) : 0;
            binding.averageScoreText.setText(getString(R.string.stats_percentage_format, rounded));
        });

        scoreRepository.getBestScoreOverall(userId).observe(this, best -> {
            if (best == null) {
                binding.bestScoreText.setText(R.string.stats_no_best_score);
            } else {
                int pct = (int) Math.round(best.getPercentage());
                binding.bestScoreText.setText(
                        getString(R.string.stats_best_score_value, pct, best.getSubject()));
            }
        });

        badgeRepository.getBadgesForUser(userId).observe(this, this::renderBadges);
    }

    private void renderBadges(List<Badge> earnedBadges) {
        Set<String> earnedTypes = new HashSet<>();
        if (earnedBadges != null) {
            for (Badge b : earnedBadges) {
                earnedTypes.add(b.getBadgeType());
            }
        }

        int emeraldInk = ContextCompat.getColor(this, R.color.emerald_ink);
        int champagne = ContextCompat.getColor(this, R.color.champagne);

        binding.badgesChipGroup.removeAllViews();
        for (String badgeType : BadgeRules.ALL_BADGE_TYPES) {
            boolean earned = earnedTypes.contains(badgeType);
            Chip chip = new Chip(this);
            chip.setText(BadgeUiHelper.getDisplayName(this, badgeType));
            chip.setContentDescription(BadgeUiHelper.getDescription(this, badgeType));
            chip.setClickable(false);
            chip.setCheckable(false);

            if (earned) {
                chip.setChipBackgroundColor(ColorStateList.valueOf(emeraldInk));
                chip.setTextColor(champagne);
                chip.setAlpha(1.0f);
            } else {
                chip.setChipBackgroundColor(ColorStateList.valueOf(champagne));
                chip.setChipStrokeColor(ColorStateList.valueOf(emeraldInk));
                chip.setChipStrokeWidth(2f);
                chip.setTextColor(emeraldInk);
                chip.setAlpha(0.45f);
            }
            binding.badgesChipGroup.addView(chip);
        }
    }

    private void redirectToLogin(SessionManager sessionManager) {
        sessionManager.clear();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
