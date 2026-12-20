package com.example.quizbyte.ui.main;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.quizbyte.R;
import com.example.quizbyte.data.entity.Badge;
import com.example.quizbyte.data.entity.Score;
import com.example.quizbyte.data.repository.BadgeRepository;
import com.example.quizbyte.data.repository.ScoreRepository;
import com.example.quizbyte.databinding.FragmentStatsBinding;
import com.example.quizbyte.util.BadgeRules;
import com.example.quizbyte.util.BadgeUiHelper;
import com.example.quizbyte.util.SessionManager;
import com.google.android.material.chip.Chip;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class StatsFragment extends Fragment {

    private FragmentStatsBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentStatsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        int userId = new SessionManager(requireContext()).getUserId();
        ScoreRepository scoreRepository = new ScoreRepository(requireContext());
        BadgeRepository badgeRepository = new BadgeRepository(requireContext());

        scoreRepository.getTotalQuizzes(userId).observe(getViewLifecycleOwner(), total -> {
            if (binding != null) {
                binding.totalQuizzesValue.setText(String.valueOf(total != null ? total : 0));
            }
        });

        scoreRepository.getAveragePercentage(userId).observe(getViewLifecycleOwner(), avg -> {
            if (binding != null) {
                int rounded = avg != null ? (int) Math.round(avg) : 0;
                binding.averageScoreValue.setText(
                        getString(R.string.stats_percentage_format, rounded));
            }
        });

        scoreRepository.getBestScoreOverall(userId).observe(getViewLifecycleOwner(), best -> {
            if (binding == null) {
                return;
            }
            if (best == null) {
                binding.bestScoreValue.setText(R.string.stats_no_best_score);
            } else {
                int pct = (int) Math.round(best.getPercentage());
                binding.bestScoreValue.setText(
                        getString(R.string.stats_best_score_value, pct, best.getSubject()));
            }
        });

        scoreRepository.getScoresForUser(userId).observe(getViewLifecycleOwner(), this::renderSubjectBars);

        badgeRepository.getBadgesForUser(userId).observe(getViewLifecycleOwner(), this::renderBadges);
    }

    private void renderSubjectBars(List<Score> scores) {
        if (binding == null) {
            return;
        }
        binding.subjectProgressContainer.removeAllViews();
        if (scores == null || scores.isEmpty()) {
            binding.noSubjectsProgressText.setVisibility(View.VISIBLE);
            return;
        }
        binding.noSubjectsProgressText.setVisibility(View.GONE);

        Map<String, List<Double>> grouped = new HashMap<>();
        for (Score s : scores) {
            if (s.getSubject() != null && !s.getSubject().isEmpty()) {
                grouped.computeIfAbsent(s.getSubject(), k -> new ArrayList<>())
                        .add(s.getPercentage());
            }
        }

        int primary = ContextCompat.getColor(requireContext(), R.color.qb_primary);
        int track = ContextCompat.getColor(requireContext(), R.color.qb_surface_subtle);
        int textColor = ContextCompat.getColor(requireContext(), R.color.qb_text_primary);
        int spaceSm = getResources().getDimensionPixelSize(R.dimen.space_sm);

        for (Map.Entry<String, List<Double>> entry : grouped.entrySet()) {
            double sum = 0.0;
            for (double v : entry.getValue()) {
                sum += v;
            }
            int avg = (int) Math.round(sum / entry.getValue().size());

            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(0, spaceSm / 2, 0, spaceSm);

            LinearLayout header = new LinearLayout(requireContext());
            header.setOrientation(LinearLayout.HORIZONTAL);

            TextView subjectLabel = new TextView(requireContext());
            subjectLabel.setText(entry.getKey());
            subjectLabel.setTextColor(textColor);
            subjectLabel.setLayoutParams(new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView pctLabel = new TextView(requireContext());
            pctLabel.setText(getString(R.string.stats_percentage_format, avg));
            pctLabel.setTextColor(primary);

            header.addView(subjectLabel);
            header.addView(pctLabel);

            LinearProgressIndicator bar = new LinearProgressIndicator(requireContext());
            bar.setMax(100);
            bar.setProgress(avg);
            bar.setIndicatorColor(primary);
            bar.setTrackColor(track);
            bar.setTrackThickness(Math.max(6, spaceSm / 2));
            LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            barLp.topMargin = spaceSm / 2;
            bar.setLayoutParams(barLp);

            row.addView(header);
            row.addView(bar);
            binding.subjectProgressContainer.addView(row);
        }
    }

    private void renderBadges(List<Badge> earnedBadges) {
        if (binding == null) {
            return;
        }
        Set<String> earnedTypes = new HashSet<>();
        if (earnedBadges != null) {
            for (Badge badge : earnedBadges) {
                if (badge.getBadgeType() != null) {
                    earnedTypes.add(badge.getBadgeType());
                }
            }
        }

        binding.badgesChipGroup.removeAllViews();
        int tintEarned = ContextCompat.getColor(requireContext(), R.color.qb_surface_tint);
        int tintLocked = ContextCompat.getColor(requireContext(), R.color.qb_surface_subtle);
        int textColor = ContextCompat.getColor(requireContext(), R.color.qb_text_primary);
        int primary = ContextCompat.getColor(requireContext(), R.color.qb_primary);

        for (String badgeType : BadgeRules.ALL_BADGE_TYPES) {
            boolean isEarned = earnedTypes.contains(badgeType);
            Chip chip = new Chip(requireContext());
            chip.setText(BadgeUiHelper.getDisplayName(requireContext(), badgeType));
            chip.setChipIconResource(R.drawable.ic_trophy);
            chip.setChipIconTint(ColorStateList.valueOf(primary));
            chip.setClickable(false);
            chip.setCheckable(false);
            chip.setChipBackgroundColor(ColorStateList.valueOf(isEarned ? tintEarned : tintLocked));
            chip.setTextColor(textColor);
            chip.setAlpha(isEarned ? 1.0f : 0.4f);
            chip.setContentDescription(BadgeUiHelper.getDescription(requireContext(), badgeType));
            binding.badgesChipGroup.addView(chip);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
