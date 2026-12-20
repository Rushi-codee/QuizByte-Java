package com.example.quizbyte.ui.main;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.quizbyte.R;
import com.example.quizbyte.data.entity.Badge;
import com.example.quizbyte.data.entity.Certificate;
import com.example.quizbyte.data.entity.Score;
import com.example.quizbyte.data.entity.User;
import com.example.quizbyte.data.question.Difficulty;
import com.example.quizbyte.data.repository.AuthRepository;
import com.example.quizbyte.data.repository.BadgeRepository;
import com.example.quizbyte.data.repository.CertificateRepository;
import com.example.quizbyte.data.repository.ScoreRepository;
import com.example.quizbyte.databinding.FragmentProfileBinding;
import com.example.quizbyte.ui.ChangePasswordActivity;
import com.example.quizbyte.ui.EditProfileActivity;
import com.example.quizbyte.ui.MainActivity;
import com.example.quizbyte.util.AvatarHelper;
import com.example.quizbyte.util.BadgeRules;
import com.example.quizbyte.util.BadgeUiHelper;
import com.example.quizbyte.util.ProfilePhotoHelper;
import com.example.quizbyte.util.ProfileStatsCalculator;
import com.example.quizbyte.util.SessionManager;
import com.example.quizbyte.util.Validator;
import com.google.android.material.chip.Chip;

import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private List<Score> latestScores = Collections.emptyList();
    private List<Badge> latestBadges = Collections.emptyList();
    private List<Certificate> latestCertificates = Collections.emptyList();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        String uid = new SessionManager(requireContext()).getUid();
        binding.profileLoadingBar.setVisibility(View.VISIBLE);

        AuthRepository authRepository = new AuthRepository(requireContext());
        authRepository.getUserByUid(uid).observe(getViewLifecycleOwner(), user -> {
            if (binding == null) {
                return;
            }
            binding.profileLoadingBar.setVisibility(View.GONE);
            if (user != null) {
                bindUser(uid, user);
            }
        });

        ScoreRepository scoreRepository = new ScoreRepository(requireContext());
        scoreRepository.getScoresForUser(uid).observe(getViewLifecycleOwner(), scores -> {
            latestScores = scores != null ? scores : Collections.emptyList();
            renderDerivedStats();
            renderRecentActivity();
        });

        BadgeRepository badgeRepository = new BadgeRepository(requireContext());
        badgeRepository.getBadgesForUser(uid).observe(getViewLifecycleOwner(), badges -> {
            latestBadges = badges != null ? badges : Collections.emptyList();
            renderDerivedStats();
            renderBadges();
        });

        CertificateRepository certificateRepository = new CertificateRepository(requireContext());
        certificateRepository.getCertificatesForUser(uid).observe(getViewLifecycleOwner(), certs -> {
            latestCertificates = certs != null ? certs : Collections.emptyList();
            renderDerivedStats();
        });

        View.OnClickListener openEdit = v ->
                startActivity(new Intent(requireContext(), EditProfileActivity.class));
        binding.editAvatarBadge.setOnClickListener(openEdit);
        binding.editProfileButton.setOnClickListener(openEdit);
        binding.changePasswordButton.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ChangePasswordActivity.class)));

        binding.logoutButton.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).performLogout();
            }
        });

        binding.viewStatsLink.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openStats();
            }
        });

        binding.viewAllHistoryLink.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openHistory();
            }
        });
    }

    private void bindUser(String uid, User user) {
        AvatarHelper.bindAvatar(binding.profileAvatar,
                ProfilePhotoHelper.getPhotoPath(requireContext(), uid));
        binding.profileNameText.setText(user.getName());
        binding.profileEmailText.setText(user.getEmail());

        String memberMonth = new SimpleDateFormat("MMMM yyyy", Locale.getDefault())
                .format(new Date(user.getCreatedAt()));
        binding.memberSinceText.setText(getString(R.string.profile_member_since, memberMonth));

        binding.collegeValueText.setText(valueOrNotAdded(user.getCollege()));
        binding.branchValueText.setText(valueOrNotAdded(user.getBranch()));
        binding.yearValueText.setText(valueOrNotAdded(user.getYearOfStudy()));
        binding.countryValueText.setText(valueOrNotAdded(user.getCountry()));

        if (isNonEmpty(user.getPhone())) {
            binding.phoneRow.setVisibility(View.VISIBLE);
            binding.phoneValueText.setText(user.getPhone());
        } else {
            binding.phoneRow.setVisibility(View.GONE);
        }

        if (isNonEmpty(user.getGithubUrl())) {
            binding.githubRow.setVisibility(View.VISIBLE);
            binding.githubValueText.setText(user.getGithubUrl());
            binding.githubRow.setOnClickListener(v -> openExternalUrl(user.getGithubUrl()));
        } else {
            binding.githubRow.setVisibility(View.GONE);
        }

        if (isNonEmpty(user.getLinkedinUrl())) {
            binding.linkedinRow.setVisibility(View.VISIBLE);
            binding.linkedinValueText.setText(user.getLinkedinUrl());
            binding.linkedinRow.setOnClickListener(v -> openExternalUrl(user.getLinkedinUrl()));
        } else {
            binding.linkedinRow.setVisibility(View.GONE);
        }

        binding.bioValueText.setText(valueOrNotAdded(user.getBio()));

        List<String> interests = Validator.parseInterests(user.getInterests());
        binding.interestsChipGroup.removeAllViews();
        if (interests.isEmpty()) {
            binding.interestsEmptyText.setVisibility(View.VISIBLE);
            binding.interestsChipGroup.setVisibility(View.GONE);
        } else {
            binding.interestsEmptyText.setVisibility(View.GONE);
            binding.interestsChipGroup.setVisibility(View.VISIBLE);
            int bg = ContextCompat.getColor(requireContext(), R.color.qb_surface_subtle);
            int textColor = ContextCompat.getColor(requireContext(), R.color.qb_text_primary);
            for (String item : interests) {
                Chip chip = new Chip(requireContext());
                chip.setText(item);
                chip.setClickable(false);
                chip.setCheckable(false);
                chip.setChipBackgroundColor(ColorStateList.valueOf(bg));
                chip.setTextColor(textColor);
                binding.interestsChipGroup.addView(chip);
            }
        }
    }

    private void renderDerivedStats() {
        if (binding == null) {
            return;
        }
        ProfileStatsCalculator.ProfileStats stats =
                ProfileStatsCalculator.calculate(latestScores, latestBadges);

        binding.levelChip.setText(getString(
                R.string.profile_level_format, stats.level, stats.levelTitle));
        binding.levelProgressBar.setProgress((int) Math.round(stats.levelProgressFraction * 100));
        binding.levelProgressText.setText(getString(
                R.string.profile_level_progress,
                stats.totalCorrectAnswers,
                stats.nextLevelThreshold,
                stats.level + 1));

        boolean hasQuizzes = stats.totalQuizzes > 0;
        binding.performanceEmptyBanner.setVisibility(hasQuizzes ? View.GONE : View.VISIBLE);

        String dash = getString(R.string.profile_dash);
        binding.statQuizzesValue.setText(hasQuizzes ? String.valueOf(stats.totalQuizzes) : dash);
        binding.statAvgValue.setText(hasQuizzes
                ? getString(R.string.stats_percentage_format, Math.round(stats.averagePercentage))
                : dash);
        binding.statBestValue.setText(hasQuizzes && stats.bestSubject != null
                ? getString(R.string.profile_best_with_subject,
                Math.round(stats.bestPercentage), stats.bestSubject)
                : dash);
        binding.statCorrectValue.setText(hasQuizzes
                ? String.valueOf(stats.totalCorrectAnswers)
                : dash);
        binding.statCurrentStreakValue.setText(hasQuizzes
                ? formatDays(stats.currentStreakDays)
                : dash);
        binding.statBestStreakValue.setText(hasQuizzes
                ? formatDays(stats.bestStreakDays)
                : dash);
        binding.statStrongestValue.setText(stats.strongestSubject != null
                ? stats.strongestSubject
                : dash);
        binding.statCertsValue.setText(!latestCertificates.isEmpty()
                ? String.valueOf(latestCertificates.size())
                : dash);
    }

    private void renderBadges() {
        if (binding == null) {
            return;
        }
        Set<String> earned = new HashSet<>();
        for (Badge b : latestBadges) {
            if (b.getBadgeType() != null) {
                earned.add(b.getBadgeType());
            }
        }
        binding.badgesCountText.setText(getString(
                R.string.profile_badges_count,
                earned.size(),
                BadgeRules.ALL_BADGE_TYPES.size()));

        binding.badgesRow.removeAllViews();
        int tintEarned = ContextCompat.getColor(requireContext(), R.color.qb_surface_tint);
        int tintLocked = ContextCompat.getColor(requireContext(), R.color.qb_surface_subtle);
        int textColor = ContextCompat.getColor(requireContext(), R.color.qb_text_primary);

        for (String type : BadgeRules.ALL_BADGE_TYPES) {
            boolean isEarned = earned.contains(type);
            Chip chip = new Chip(requireContext());
            chip.setText(BadgeUiHelper.getDisplayName(requireContext(), type));
            chip.setChipIconResource(R.drawable.ic_trophy);
            chip.setChipIconTint(ColorStateList.valueOf(
                    ContextCompat.getColor(requireContext(), R.color.qb_primary)));
            chip.setClickable(false);
            chip.setCheckable(false);
            chip.setChipBackgroundColor(ColorStateList.valueOf(isEarned ? tintEarned : tintLocked));
            chip.setTextColor(textColor);
            chip.setAlpha(isEarned ? 1.0f : 0.4f);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(getResources().getDimensionPixelSize(R.dimen.space_sm));
            chip.setLayoutParams(lp);
            binding.badgesRow.addView(chip);
        }
    }

    private void renderRecentActivity() {
        if (binding == null) {
            return;
        }
        binding.recentListContainer.removeAllViews();
        if (latestScores.isEmpty()) {
            binding.recentEmptyText.setVisibility(View.VISIBLE);
            return;
        }
        binding.recentEmptyText.setVisibility(View.GONE);
        int count = Math.min(3, latestScores.size());
        SimpleDateFormat fmt = new SimpleDateFormat("MMM d, yyyy", Locale.getDefault());
        LayoutInflater inflater = LayoutInflater.from(requireContext());

        for (int i = 0; i < count; i++) {
            Score s = latestScores.get(i);
            View row = inflater.inflate(R.layout.item_recent_quiz, binding.recentListContainer, false);
            TextView title = row.findViewById(R.id.recentSubjectText);
            TextView sub = row.findViewById(R.id.recentMetaText);
            TextView scoreView = row.findViewById(R.id.recentScoreText);

            String diffLabel = formatDifficulty(s.getDifficulty());
            title.setText(diffLabel != null
                    ? s.getSubject() + " (" + diffLabel + ")"
                    : s.getSubject());
            sub.setText(fmt.format(new Date(s.getTakenAt())));
            scoreView.setText(getString(R.string.history_score_format,
                    s.getCorrectAnswers(), s.getTotalQuestions(), Math.round(s.getPercentage())));
            binding.recentListContainer.addView(row);
        }
    }

    private String formatDifficulty(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            return Difficulty.valueOf(raw).getDisplayName(requireContext());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private String formatDays(int days) {
        if (days == 1) {
            return getString(R.string.profile_day_single);
        }
        return getString(R.string.profile_days_format, days);
    }

    private String valueOrNotAdded(String raw) {
        return isNonEmpty(raw) ? raw.trim() : getString(R.string.profile_not_added);
    }

    private static boolean isNonEmpty(String raw) {
        return raw != null && !raw.trim().isEmpty();
    }

    private void openExternalUrl(String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(requireContext(), R.string.profile_link_open_error, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
