package com.example.quizbyte.ui.certificates;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quizbyte.R;
import com.example.quizbyte.data.entity.Certificate;
import com.example.quizbyte.databinding.ItemCertificateBinding;
import com.example.quizbyte.util.CertificateRules;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CertificateAdapter
        extends RecyclerView.Adapter<CertificateAdapter.CertificateViewHolder> {

    public interface OnCertificateClickListener {
        void onCertificateClick(Certificate certificate);
    }

    private final List<Certificate> certificates = new ArrayList<>();
    private final OnCertificateClickListener listener;
    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("MMM d, yyyy", Locale.getDefault());

    public CertificateAdapter(OnCertificateClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Certificate> newCertificates) {
        certificates.clear();
        if (newCertificates != null) {
            certificates.addAll(newCertificates);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CertificateViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCertificateBinding binding = ItemCertificateBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new CertificateViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull CertificateViewHolder holder, int position) {
        holder.bind(certificates.get(position), dateFormat, listener);
    }

    @Override
    public int getItemCount() {
        return certificates.size();
    }

    static class CertificateViewHolder extends RecyclerView.ViewHolder {

        private final ItemCertificateBinding binding;

        CertificateViewHolder(ItemCertificateBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Certificate cert,
                  SimpleDateFormat dateFormat,
                  OnCertificateClickListener listener) {
            binding.certificateSubjectText.setText(cert.getSubject());
            int pct = (int) Math.round(cert.getPercentage());
            binding.certificatePercentageText.setText(
                    binding.getRoot().getContext().getString(
                            R.string.certificate_percentage_format, pct));
            binding.certificateIdText.setText(
                    CertificateRules.formatCertificateId(cert.getId()));
            binding.certificateDateText.setText(dateFormat.format(new Date(cert.getIssuedAt())));
            binding.getRoot().setOnClickListener(v -> listener.onCertificateClick(cert));
        }
    }
}
