package com.example.quizbyte.ui.history;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quizbyte.R;
import com.example.quizbyte.data.entity.Score;
import com.example.quizbyte.data.question.Difficulty;
import com.example.quizbyte.databinding.ItemHistoryBinding;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder> {

    private final List<Score> scores = new ArrayList<>();
    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault());

    public void submitList(List<Score> newScores) {
        scores.clear();
        if (newScores != null) {
            scores.addAll(newScores);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemHistoryBinding binding = ItemHistoryBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new HistoryViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        holder.bind(scores.get(position), dateFormat);
    }

    @Override
    public int getItemCount() {
        return scores.size();
    }

    static class HistoryViewHolder extends RecyclerView.ViewHolder {

        private final ItemHistoryBinding binding;

        HistoryViewHolder(ItemHistoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Score score, SimpleDateFormat dateFormat) {
            Context context = binding.getRoot().getContext();
            binding.historySubjectText.setText(score.getSubject());
            int pct = (int) Math.round(score.getPercentage());

            binding.historyScoreText.setText(context.getString(
                    R.string.history_fraction_format,
                    score.getCorrectAnswers(),
                    score.getTotalQuestions()));

            String diffLabel = resolveDifficulty(context, score.getDifficulty());
            if (diffLabel != null) {
                binding.historyDifficultyChip.setText(diffLabel);
                binding.historyDifficultyChip.setVisibility(View.VISIBLE);
            } else {
                binding.historyDifficultyChip.setVisibility(View.GONE);
            }

            binding.historyPercentChip.setText(
                    context.getString(R.string.history_percentage_format, pct));
            int bgRes;
            int fgRes;
            if (pct >= 80) {
                bgRes = R.color.qb_success_surface;
                fgRes = R.color.qb_success;
            } else if (pct >= 60) {
                bgRes = R.color.qb_warning_surface;
                fgRes = R.color.qb_warning;
            } else {
                bgRes = R.color.qb_error_surface;
                fgRes = R.color.qb_error;
            }
            binding.historyPercentChip.setChipBackgroundColor(
                    ColorStateList.valueOf(ContextCompat.getColor(context, bgRes)));
            binding.historyPercentChip.setTextColor(ContextCompat.getColor(context, fgRes));

            binding.historyDateText.setText(dateFormat.format(new Date(score.getTakenAt())));
        }

        private static String resolveDifficulty(Context context, String raw) {
            if (raw == null || raw.trim().isEmpty()) {
                return null;
            }
            try {
                return Difficulty.valueOf(raw).getDisplayName(context);
            } catch (IllegalArgumentException e) {
                return null;
            }
        }
    }
}
