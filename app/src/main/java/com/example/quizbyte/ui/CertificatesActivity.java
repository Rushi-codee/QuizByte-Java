package com.example.quizbyte.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.quizbyte.data.entity.Certificate;
import com.example.quizbyte.data.repository.CertificateRepository;
import com.example.quizbyte.databinding.ActivityCertificatesBinding;
import com.example.quizbyte.ui.certificates.CertificateAdapter;
import com.example.quizbyte.util.SessionManager;

public class CertificatesActivity extends AppCompatActivity {

    private ActivityCertificatesBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCertificatesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootLayout, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        SessionManager sessionManager = new SessionManager(this);
        int userId = sessionManager.getUserId();
        if (userId == SessionManager.NO_USER_ID) {
            redirectToLogin(sessionManager);
            return;
        }

        CertificateAdapter adapter = new CertificateAdapter(this::openDetail);
        binding.certificatesRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        binding.certificatesRecyclerView.setAdapter(adapter);

        CertificateRepository repository = new CertificateRepository(this);
        repository.getCertificatesForUser(userId).observe(this, certificates -> {
            boolean empty = certificates == null || certificates.isEmpty();
            binding.emptyCertificatesText.setVisibility(empty ? View.VISIBLE : View.GONE);
            binding.certificatesRecyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
            adapter.submitList(certificates);
        });
    }

    private void openDetail(Certificate certificate) {
        Intent intent = new Intent(this, CertificateDetailActivity.class);
        intent.putExtra(CertificateDetailActivity.EXTRA_CERTIFICATE_ID, certificate.getId());
        startActivity(intent);
    }

    private void redirectToLogin(SessionManager sessionManager) {
        sessionManager.clear();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
