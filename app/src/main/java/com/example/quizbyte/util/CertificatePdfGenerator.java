package com.example.quizbyte.util;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;

import androidx.core.content.ContextCompat;

import com.example.quizbyte.R;
import com.example.quizbyte.data.entity.Certificate;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class CertificatePdfGenerator {

    private static final int PAGE_WIDTH = 842;
    private static final int PAGE_HEIGHT = 595;
    private static final String CERTIFICATES_DIR = "certificates";

    private CertificatePdfGenerator() {
    }

    public static File generate(Context context, String userName, Certificate certificate)
            throws IOException {
        if (context == null || certificate == null) {
            throw new IllegalArgumentException("Context and certificate must not be null");
        }

        File dir = new File(context.getFilesDir(), CERTIFICATES_DIR);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Could not create certificates directory");
        }

        String certId = CertificateRules.formatCertificateId(certificate.getId());
        File outFile = new File(dir, certId + ".pdf");

        int champagne = ContextCompat.getColor(context, R.color.champagne);
        int emeraldInk = ContextCompat.getColor(context, R.color.emerald_ink);

        PdfDocument document = new PdfDocument();
        FileOutputStream fos = null;
        try {
            PdfDocument.PageInfo pageInfo =
                    new PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create();
            PdfDocument.Page page = document.startPage(pageInfo);
            Canvas canvas = page.getCanvas();

            // Background
            canvas.drawColor(champagne);

            // Double border
            Paint outerBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
            outerBorder.setColor(emeraldInk);
            outerBorder.setStyle(Paint.Style.STROKE);
            outerBorder.setStrokeWidth(6f);
            canvas.drawRect(28f, 28f, PAGE_WIDTH - 28f, PAGE_HEIGHT - 28f, outerBorder);

            Paint innerBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
            innerBorder.setColor(emeraldInk);
            innerBorder.setStyle(Paint.Style.STROKE);
            innerBorder.setStrokeWidth(2f);
            canvas.drawRect(40f, 40f, PAGE_WIDTH - 40f, PAGE_HEIGHT - 40f, innerBorder);

            float centerX = PAGE_WIDTH / 2f;
            float maxContentWidth = PAGE_WIDTH - 140f;

            // Title
            Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            titlePaint.setColor(emeraldInk);
            titlePaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            titlePaint.setTextSize(34f);
            titlePaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(context.getString(R.string.cert_pdf_title), centerX, 120f, titlePaint);

            // Subtitle
            Paint subtitlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            subtitlePaint.setColor(emeraldInk);
            subtitlePaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
            subtitlePaint.setTextSize(18f);
            subtitlePaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(context.getString(R.string.cert_pdf_certifies), centerX, 175f, subtitlePaint);

            // User name (scaled so long names never overflow)
            String displayName = (userName != null && !userName.trim().isEmpty())
                    ? userName.trim()
                    : context.getString(R.string.app_name);
            Paint namePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            namePaint.setColor(emeraldInk);
            namePaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            namePaint.setTextAlign(Paint.Align.CENTER);
            float nameSize = 40f;
            namePaint.setTextSize(nameSize);
            while (nameSize > 18f && namePaint.measureText(displayName) > maxContentWidth) {
                nameSize -= 2f;
                namePaint.setTextSize(nameSize);
            }
            canvas.drawText(displayName, centerX, 245f, namePaint);

            // Divider line under name
            Paint dividerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            dividerPaint.setColor(emeraldInk);
            dividerPaint.setStrokeWidth(1.5f);
            canvas.drawLine(180f, 265f, PAGE_WIDTH - 180f, 265f, dividerPaint);

            // Completion body (wrapped with StaticLayout so long subjects never overflow)
            int roundedPct = (int) Math.round(certificate.getPercentage());
            String subject = certificate.getSubject() != null ? certificate.getSubject() : "";
            String bodyText = context.getString(R.string.cert_pdf_body, subject, roundedPct);

            TextPaint bodyPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            bodyPaint.setColor(emeraldInk);
            bodyPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
            bodyPaint.setTextSize(18f);

            int layoutWidth = (int) maxContentWidth;
            StaticLayout bodyLayout = StaticLayout.Builder
                    .obtain(bodyText, 0, bodyText.length(), bodyPaint, layoutWidth)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(4f, 1.15f)
                    .build();

            canvas.save();
            canvas.translate((PAGE_WIDTH - layoutWidth) / 2f, 298f);
            bodyLayout.draw(canvas);
            canvas.restore();

            // Issue date & Certificate ID
            SimpleDateFormat dateFormat = new SimpleDateFormat("MMM d, yyyy", Locale.US);
            String formattedDate = dateFormat.format(new Date(certificate.getIssuedAt()));

            Paint metaPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            metaPaint.setColor(emeraldInk);
            metaPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
            metaPaint.setTextSize(14f);

            metaPaint.setTextAlign(Paint.Align.LEFT);
            canvas.drawText(
                    context.getString(R.string.cert_pdf_issued_on, formattedDate),
                    80f,
                    475f,
                    metaPaint
            );

            metaPaint.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText(
                    context.getString(R.string.cert_pdf_id, certId),
                    PAGE_WIDTH - 80f,
                    475f,
                    metaPaint
            );

            // Brand footer
            Paint footerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            footerPaint.setColor(emeraldInk);
            footerPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            footerPaint.setTextSize(22f);
            footerPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(context.getString(R.string.app_name), centerX, 530f, footerPaint);

            document.finishPage(page);

            fos = new FileOutputStream(outFile, false);
            document.writeTo(fos);
            fos.flush();
            return outFile;
        } finally {
            if (fos != null) {
                try {
                    fos.close();
                } catch (IOException ignored) {
                }
            }
            document.close();
        }
    }
}
