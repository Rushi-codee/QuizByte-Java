package com.example.quizbyte.ui.home;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quizbyte.R;
import com.example.quizbyte.data.question.Subject;
import com.example.quizbyte.data.question.SubjectCatalog;
import com.example.quizbyte.databinding.ItemSubjectBinding;
import com.example.quizbyte.util.MotionHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SubjectAdapter extends RecyclerView.Adapter<SubjectAdapter.SubjectViewHolder> {

    public interface OnSubjectClickListener {
        void onSubjectClick(Subject subject);
    }

    private final List<Subject> subjects = new ArrayList<>();
    private final Map<String, Double> bestScoresBySubject = new HashMap<>();
    private final OnSubjectClickListener listener;
    private boolean playEntranceAnimation = true;

    public SubjectAdapter(List<Subject> initialSubjects, OnSubjectClickListener listener) {
        if (initialSubjects != null) {
            this.subjects.addAll(initialSubjects);
        }
        this.listener = listener;
    }

    public void setSubjects(List<Subject> updated, boolean animateOnce) {
        this.subjects.clear();
        if (updated != null) {
            this.subjects.addAll(updated);
        }
        this.playEntranceAnimation = animateOnce;
        notifyDataSetChanged();
    }

    public void setBestScores(Map<String, Double> bestScores) {
        this.bestScoresBySubject.clear();
        if (bestScores != null) {
            this.bestScoresBySubject.putAll(bestScores);
        }
        this.playEntranceAnimation = false;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public SubjectViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemSubjectBinding binding = ItemSubjectBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new SubjectViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull SubjectViewHolder holder, int position) {
        Subject subject = subjects.get(position);
        holder.bind(subject, bestScoresBySubject.get(subject.getId()),
                bestScoresBySubject.get(subject.getDisplayName()), listener);
        if (playEntranceAnimation) {
            MotionHelper.animateStaggeredEntrance(holder.itemView, position);
        }
    }

    @Override
    public int getItemCount() {
        return subjects.size();
    }

    static class SubjectViewHolder extends RecyclerView.ViewHolder {

        private final ItemSubjectBinding binding;

        SubjectViewHolder(ItemSubjectBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            MotionHelper.applyPressScale(binding.subjectCard);
        }

        void bind(Subject subject,
                  Double bestById,
                  Double bestByName,
                  OnSubjectClickListener listener) {
            String displayName = subject.getDisplayName();
            String initial = displayName != null && !displayName.isEmpty()
                    ? displayName.substring(0, 1).toUpperCase()
                    : "?";
            binding.subjectInitialBadge.setText(initial);
            binding.subjectTitleText.setText(displayName);
            binding.subjectDescText.setText(subject.getDescription());

            Double best = bestByName != null ? bestByName : bestById;
            if (best != null) {
                binding.subjectBestScoreText.setText(
                        binding.getRoot().getContext().getString(
                                R.string.subject_best_score, Math.round(best)));
                binding.subjectBestScoreText.setTextColor(
                        ContextCompat.getColor(binding.getRoot().getContext(), R.color.qb_primary));
            } else {
                binding.subjectBestScoreText.setText(R.string.subject_not_attempted);
                binding.subjectBestScoreText.setTextColor(
                        ContextCompat.getColor(binding.getRoot().getContext(),
                                R.color.qb_text_secondary));
            }

            boolean available = SubjectCatalog.hasQuestions(
                    binding.getRoot().getContext(), subject.getId());
            binding.subjectCard.setEnabled(available);
            binding.subjectCard.setClickable(available);
            binding.subjectCard.setAlpha(available ? 1.0f : 0.6f);
            binding.comingSoonText.setVisibility(available ? View.GONE : View.VISIBLE);
            binding.subjectCard.setOnClickListener(
                    available ? v -> listener.onSubjectClick(subject) : null);
        }
    }
}
