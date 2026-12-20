package com.example.quizbyte.ui.main;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.quizbyte.data.repository.CertificateRepository;
import com.example.quizbyte.databinding.FragmentCertificatesBinding;
import com.example.quizbyte.ui.CertificateDetailActivity;
import com.example.quizbyte.ui.certificates.CertificateAdapter;
import com.example.quizbyte.util.SessionManager;

public class CertificatesFragment extends Fragment {

    private FragmentCertificatesBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentCertificatesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        CertificateAdapter adapter = new CertificateAdapter(certificate -> {
            Intent intent = new Intent(requireContext(), CertificateDetailActivity.class);
            intent.putExtra(CertificateDetailActivity.EXTRA_CERTIFICATE_ID, certificate.getId());
            startActivity(intent);
        });
        binding.certificatesRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.certificatesRecyclerView.setAdapter(adapter);

        int userId = new SessionManager(requireContext()).getUserId();
        new CertificateRepository(requireContext()).getCertificatesForUser(userId)
                .observe(getViewLifecycleOwner(), certificates -> {
                    if (binding == null) {
                        return;
                    }
                    binding.certificatesLoading.setVisibility(View.GONE);
                    boolean empty = certificates == null || certificates.isEmpty();
                    binding.certificatesEmptyContainer.setVisibility(
                            empty ? View.VISIBLE : View.GONE);
                    binding.certificatesRecyclerView.setVisibility(
                            empty ? View.GONE : View.VISIBLE);
                    adapter.submitList(certificates);
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
