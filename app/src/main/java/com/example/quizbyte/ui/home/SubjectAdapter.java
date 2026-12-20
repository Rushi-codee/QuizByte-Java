package com.example.quizbyte.ui.home;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quizbyte.data.question.Subject;
import com.example.quizbyte.data.question.SubjectCatalog;
import com.example.quizbyte.databinding.ItemSubjectBinding;

import java.util.List;

public class SubjectAdapter extends RecyclerView.Adapter<SubjectAdapter.SubjectViewHolder> {

    public interface OnSubjectClickListener {
        void onSubjectClick(Subject subject);
    }

    private final List<Subject> subjects;
    private final OnSubjectClickListener listener;

    public SubjectAdapter(List<Subject> subjects, OnSubjectClickListener listener) {
        this.subjects = subjects;
        this.listener = listener;
    }

    @NonNull
    @Override
    public SubjectViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemSubjectBinding binding = ItemSubjectBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new SubjectViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull SubjectViewHolder holder, int position) {
        holder.bind(subjects.get(position), listener);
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
        }

        void bind(Subject subject, OnSubjectClickListener listener) {
            binding.subjectIcon.setImageResource(subject.getIconResId());
            binding.subjectNameText.setText(subject.getDisplayName());
            binding.subjectDescriptionText.setText(subject.getDescription());

            boolean available = SubjectCatalog.hasQuestions(
                    binding.getRoot().getContext(), subject.getId());
            if (available) {
                binding.comingSoonText.setVisibility(View.GONE);
                binding.getRoot().setAlpha(1.0f);
                binding.getRoot().setClickable(true);
                binding.getRoot().setFocusable(true);
                binding.getRoot().setOnClickListener(v -> listener.onSubjectClick(subject));
            } else {
                binding.comingSoonText.setVisibility(View.VISIBLE);
                binding.getRoot().setAlpha(0.55f);
                binding.getRoot().setOnClickListener(null);
                binding.getRoot().setClickable(false);
                binding.getRoot().setFocusable(false);
            }
        }
    }
}
