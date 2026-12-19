package com.example.quizbyte.ui.history;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quizbyte.R;
import com.example.quizbyte.data.entity.Score;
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
            binding.historySubjectText.setText(score.getSubject());
            int pct = (int) Math.round(score.getPercentage());
            binding.historyScoreText.setText(
                    binding.getRoot().getContext().getString(
                            R.string.history_score_format,
                            score.getCorrectAnswers(),
                            score.getTotalQuestions(),
                            pct
                    )
            );
            binding.historyDateText.setText(dateFormat.format(new Date(score.getTakenAt())));
        }
    }
}
