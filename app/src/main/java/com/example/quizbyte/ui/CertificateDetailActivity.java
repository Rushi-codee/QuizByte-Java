package com.example.quizbyte.ui;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.pdf.PdfRenderer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.quizbyte.R;
import com.example.quizbyte.data.entity.Certificate;
import com.example.quizbyte.data.entity.User;
import com.example.quizbyte.data.repository.AuthRepository;
import com.example.quizbyte.data.repository.CertificateRepository;
import com.example.quizbyte.databinding.ActivityCertificateDetailBinding;
import com.example.quizbyte.util.AppExecutors;
import com.example.quizbyte.util.CertificatePdfGenerator;
import com.example.quizbyte.util.CertificateShareHelper;
import com.example.quizbyte.util.SessionManager;

import java.io.File;
import java.io.IOException;

public class CertificateDetailActivity extends AppCompatActivity {

    public static final String EXTRA_CERTIFICATE_ID = "extra_certificate_id";

    private ActivityCertificateDetailBinding binding;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Certificate loadedCertificate;
    private User loadedUser;
    private File generatedPdfFile;
    private boolean generationStarted = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCertificateDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        final int baseLeft = binding.rootLayout.getPaddingLeft();
        final int baseTop = binding.rootLayout.getPaddingTop();
        final int baseRight = binding.rootLayout.getPaddingRight();
        final int baseBottom = binding.rootLayout.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootLayout, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(baseLeft + bars.left, baseTop + bars.top,
                    baseRight + bars.right, baseBottom + bars.bottom);
            return insets;
        });

        binding.topAppBar.setNavigationOnClickListener(v -> finish());

        SessionManager sessionManager = new SessionManager(this);
        String uid = sessionManager.getUid();
        if (uid == null || uid.isEmpty()) {
            redirectToLogin(sessionManager);
            return;
        }

        String certificateId = getIntent().getStringExtra(EXTRA_CERTIFICATE_ID);
        if (certificateId == null || certificateId.isEmpty()) {
            showError(R.string.certificate_not_found);
            return;
        }

        CertificateRepository certRepo = new CertificateRepository(this);
        AuthRepository authRepo = new AuthRepository(this);

        certRepo.getCertificateByIdForUser(certificateId, uid).observe(this, certificate -> {
            if (certificate == null) {
                showError(R.string.certificate_not_found);
                return;
            }
            loadedCertificate = certificate;
            maybeGeneratePdf();
        });

        authRepo.getUserByUid(uid).observe(this, user -> {
            if (user == null) {
                redirectToLogin(sessionManager);
                return;
            }
            loadedUser = user;
            maybeGeneratePdf();
        });

        binding.openButton.setOnClickListener(v -> {
            if (generatedPdfFile != null) {
                CertificateShareHelper.openPdf(this, generatedPdfFile);
            }
        });

        binding.shareButton.setOnClickListener(v -> {
            if (generatedPdfFile != null && loadedCertificate != null) {
                CertificateShareHelper.sharePdf(
                        this, generatedPdfFile, loadedCertificate.getSubject());
            }
        });
    }

    private void maybeGeneratePdf() {
        if (generationStarted || loadedCertificate == null || loadedUser == null) {
            return;
        }
        generationStarted = true;
        binding.loadingIndicator.setVisibility(View.VISIBLE);
        binding.errorText.setVisibility(View.GONE);
        binding.certificatePreviewImage.setVisibility(View.GONE);
        binding.actionsRow.setVisibility(View.GONE);

        final Certificate cert = loadedCertificate;
        final String userName = loadedUser.getName();

        AppExecutors.diskIO.execute(() -> {
            try {
                File pdfFile = CertificatePdfGenerator.generate(this, userName, cert);
                Bitmap preview = renderFirstPage(pdfFile);
                mainHandler.post(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    generatedPdfFile = pdfFile;
                    binding.loadingIndicator.setVisibility(View.GONE);
                    binding.certificatePreviewImage.setImageBitmap(preview);
                    binding.certificatePreviewImage.setVisibility(View.VISIBLE);
                    binding.actionsRow.setVisibility(View.VISIBLE);
                });
            } catch (Exception e) {
                mainHandler.post(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        showError(R.string.certificate_generate_error);
                    }
                });
            }
        });
    }

    private Bitmap renderFirstPage(File pdfFile) throws IOException {
        ParcelFileDescriptor pfd = null;
        PdfRenderer renderer = null;
        PdfRenderer.Page page = null;
        try {
            pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY);
            renderer = new PdfRenderer(pfd);
            page = renderer.openPage(0);
            Bitmap bitmap = Bitmap.createBitmap(
                    page.getWidth() * 2,
                    page.getHeight() * 2,
                    Bitmap.Config.ARGB_8888
            );
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
            return bitmap;
        } finally {
            if (page != null) {
                page.close();
            }
            if (renderer != null) {
                renderer.close();
            }
            if (pfd != null) {
                try {
                    pfd.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    private void showError(int messageResId) {
        binding.loadingIndicator.setVisibility(View.GONE);
        binding.certificatePreviewImage.setVisibility(View.GONE);
        binding.actionsRow.setVisibility(View.GONE);
        binding.errorText.setText(messageResId);
        binding.errorText.setVisibility(View.VISIBLE);
    }

    private void redirectToLogin(SessionManager sessionManager) {
        sessionManager.clear();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
