package com.example.quizbyte.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.ImageView;

import androidx.core.content.ContextCompat;

import com.example.quizbyte.R;

import java.io.File;

public final class AvatarHelper {

    private AvatarHelper() {
    }

    public static void bindAvatar(ImageView imageView, String photoPath) {
        if (imageView == null) {
            return;
        }
        Context context = imageView.getContext();
        if (photoPath != null && !photoPath.trim().isEmpty()) {
            File file = new File(photoPath);
            if (file.exists() && file.length() > 0) {
                Bitmap bitmap = BitmapFactory.decodeFile(file.getAbsolutePath());
                if (bitmap != null) {
                    imageView.setImageTintList(null);
                    imageView.setPadding(0, 0, 0, 0);
                    imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    imageView.setImageBitmap(bitmap);
                    return;
                }
            }
        }
        int pad = Math.round(context.getResources().getDisplayMetrics().density * 8);
        imageView.setPadding(pad, pad, pad, pad);
        imageView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        imageView.setImageResource(R.drawable.ic_profile);
        imageView.setImageTintList(
                ContextCompat.getColorStateList(context, R.color.qb_primary));
    }
}
