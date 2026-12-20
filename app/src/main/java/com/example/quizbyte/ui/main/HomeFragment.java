package com.example.quizbyte.ui.main;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;

import com.example.quizbyte.R;
import com.example.quizbyte.data.entity.Score;
import com.example.quizbyte.data.question.Subject;
import com.example.quizbyte.data.question.SubjectCatalog;
import com.example.quizbyte.data.repository.AuthRepository;
import com.example.quizbyte.data.repository.ScoreRepository;
import com.example.quizbyte.databinding.FragmentHomeBinding;
import com.example.quizbyte.ui.SelectTrackActivity;
import com.example.quizbyte.ui.home.SubjectAdapter;
import com.example.quizbyte.util.AvatarHelper;
import com.example.quizbyte.util.ProfilePhotoHelper;
import com.example.quizbyte.util.SessionManager;
import com.example.quizbyte.util.SubjectSearchHelper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HomeFragment extends Fragment {

    private static final String STATE_SEARCH_QUERY = "state_search_query";

    private FragmentHomeBinding binding;
    private SubjectAdapter adapter;
    private List<Subject> allSubjects;
    private boolean hasAnimatedOnce = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (savedInstanceState != null) {
            hasAnimatedOnce = true;
        }

        allSubjects = SubjectCatalog.getAll();
        int columns = getResources().getInteger(R.integer.home_grid_columns);
        binding.subjectsRecyclerView.setLayoutManager(new GridLayoutManager(requireContext(), columns));
        adapter = new SubjectAdapter(allSubjects, this::openTrackSelection);
        binding.subjectsRecyclerView.setAdapter(adapter);

        SessionManager sessionManager = new SessionManager(requireContext());
        String uid = sessionManager.getUid();

        AuthRepository authRepository = new AuthRepository(requireContext());
        authRepository.getUserByUid(uid).observe(getViewLifecycleOwner(), user -> {
            if (binding == null) {
                return;
            }
            if (user != null) {
                String firstName = extractFirstName(user.getName());
                binding.welcomeText.setText(getString(R.string.home_welcome_name, firstName));
                AvatarHelper.bindAvatar(binding.welcomeAvatar,
                        ProfilePhotoHelper.getPhotoPath(requireContext(), uid));
            }
        });

        ScoreRepository scoreRepository = new ScoreRepository(requireContext());
        scoreRepository.getScoresForUser(uid).observe(getViewLifecycleOwner(), scores -> {
            if (binding == null) {
                return;
            }
            Map<String, Double> bestMap = new HashMap<>();
            if (scores != null) {
                for (Score s : scores) {
                    if (s.getSubject() == null) {
                        continue;
                    }
                    Double prev = bestMap.get(s.getSubject());
                    if (prev == null || s.getPercentage() > prev) {
                        bestMap.put(s.getSubject(), s.getPercentage());
                    }
                }
            }
            adapter.setBestScores(bestMap);
        });

        String initialQuery = savedInstanceState != null
                ? savedInstanceState.getString(STATE_SEARCH_QUERY, "")
                : "";
        if (!initialQuery.isEmpty()) {
            binding.searchEditText.setText(initialQuery);
        }
        applyFilter(initialQuery, !hasAnimatedOnce);
        hasAnimatedOnce = true;

        binding.searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilter(s != null ? s.toString() : "", false);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void applyFilter(String query, boolean animateOnce) {
        List<Subject> filtered = SubjectSearchHelper.filterSubjects(allSubjects, query);
        adapter.setSubjects(filtered, animateOnce);
        binding.foundCountText.setText(getString(R.string.home_found_count, filtered.size()));
        boolean isEmpty = filtered.isEmpty();
        binding.emptySearchText.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        binding.subjectsRecyclerView.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }

    private void openTrackSelection(Subject subject) {
        Intent intent = new Intent(requireContext(), SelectTrackActivity.class);
        intent.putExtra(SelectTrackActivity.EXTRA_SUBJECT_ID, subject.getId());
        intent.putExtra(SelectTrackActivity.EXTRA_SUBJECT_NAME, subject.getDisplayName());
        startActivity(intent);
    }

    private static String extractFirstName(String fullName) {
        if (fullName == null) {
            return "";
        }
        String trimmed = fullName.trim();
        int spaceIdx = trimmed.indexOf(' ');
        return spaceIdx > 0 ? trimmed.substring(0, spaceIdx) : trimmed;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (binding != null && binding.searchEditText.getText() != null) {
            outState.putString(STATE_SEARCH_QUERY, binding.searchEditText.getText().toString());
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
