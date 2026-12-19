package com.example.quizbyte.util;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.example.quizbyte.R;

import java.io.File;

public final class CertificateShareHelper {

    private CertificateShareHelper() {
    }

    public static Uri getCertificateUri(Context context, File pdfFile) {
        return FileProvider.getUriForFile(
                context,
                context.getPackageName() + ".fileprovider",
                pdfFile
        );
    }

    public static void openPdf(Context context, File pdfFile) {
        Uri uri = getCertificateUri(context, pdfFile);
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, "application/pdf");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            context.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, R.string.cert_no_pdf_app, Toast.LENGTH_SHORT).show();
        }
    }

    public static void sharePdf(Context context, File pdfFile, String subject) {
        Uri uri = getCertificateUri(context, pdfFile);
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("application/pdf");
        shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
        shareIntent.putExtra(Intent.EXTRA_SUBJECT,
                context.getString(R.string.cert_share_subject, subject));
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            context.startActivity(Intent.createChooser(
                    shareIntent, context.getString(R.string.cert_share_chooser)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, R.string.cert_no_share_app, Toast.LENGTH_SHORT).show();
        }
    }
}
