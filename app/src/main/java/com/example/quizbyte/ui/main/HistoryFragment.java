package com.example.quizbyte.ui.main;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.quizbyte.data.repository.ScoreRepository;
import com.example.quizbyte.databinding.FragmentHistoryBinding;
import com.example.quizbyte.ui.history.HistoryAdapter;
import com.example.quizbyte.util.SessionManager;

public class HistoryFragment extends Fragment {

    private FragmentHistoryBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHistoryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        HistoryAdapter adapter = new HistoryAdapter();
        binding.historyRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.historyRecyclerView.setAdapter(adapter);

        int userId = new SessionManager(requireContext()).getUserId();
        new ScoreRepository(requireContext()).getScoresForUser(userId)
                .observe(getViewLifecycleOwner(), scores -> {
                    if (binding == null) {
                        return;
                    }
                    binding.historyLoading.setVisibility(View.GONE);
                    boolean empty = scores == null || scores.isEmpty();
                    binding.historyEmptyContainer.setVisibility(empty ? View.VISIBLE : View.GONE);
                    binding.historyRecyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
                    adapter.submitList(scores);
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
