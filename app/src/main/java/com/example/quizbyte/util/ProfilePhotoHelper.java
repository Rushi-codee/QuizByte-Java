package com.example.quizbyte.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

public final class ProfilePhotoHelper {

    public interface PhotoCallback {
        void onSuccess(String filePath);
        void onError(String message);
    }

    private static final int MAX_DIMENSION_PX = 512;
    private static final int JPEG_QUALITY = 85;
    private static final String PROFILE_DIR = "profile";
    private static final String PREF_NAME = "quizbyte_profile_photos";
    private static final String KEY_PREFIX = "photo_path_";

    private ProfilePhotoHelper() {
    }

    public static void savePhotoPath(Context context, String uid, String path) {
        if (context == null || uid == null || uid.trim().isEmpty()) {
            return;
        }
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        if (path == null || path.trim().isEmpty()) {
            prefs.edit().remove(KEY_PREFIX + uid.trim()).apply();
        } else {
            prefs.edit().putString(KEY_PREFIX + uid.trim(), path.trim()).apply();
        }
    }

    public static String getPhotoPath(Context context, String uid) {
        if (context == null || uid == null || uid.trim().isEmpty()) {
            return null;
        }
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_PREFIX + uid.trim(), null);
    }

    public static void clearPhotoPath(Context context, String uid) {
        savePhotoPath(context, uid, null);
    }

    public static File getPhotoFile(Context context, String uid) {
        File dir = new File(context.getFilesDir(), PROFILE_DIR);
        String safeUid = uid != null ? uid.trim() : "default";
        return new File(dir, safeUid + ".jpg");
    }

    public static void savePhotoFromUri(Context context, String uid, Uri sourceUri,
                                          PhotoCallback callback) {
        Context appContext = context.getApplicationContext();
        Handler mainHandler = new Handler(Looper.getMainLooper());

        AppExecutors.diskIO.execute(() -> {
            try {
                Bitmap bitmap = decodeSampledBitmap(appContext, sourceUri, MAX_DIMENSION_PX);
                if (bitmap == null) {
                    mainHandler.post(() -> callback.onError("Could not read selected image"));
                    return;
                }

                Bitmap scaled = scaleDownIfNeeded(bitmap, MAX_DIMENSION_PX);
                if (scaled != bitmap) {
                    bitmap.recycle();
                }

                File outFile = getPhotoFile(appContext, uid);
                File parent = outFile.getParentFile();
                if (parent != null && !parent.exists() && !parent.mkdirs()) {
                    scaled.recycle();
                    mainHandler.post(() -> callback.onError("Could not create profile directory"));
                    return;
                }

                FileOutputStream fos = null;
                try {
                    fos = new FileOutputStream(outFile);
                    scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos);
                    fos.flush();
                } finally {
                    scaled.recycle();
                    if (fos != null) {
                        try {
                            fos.close();
                        } catch (IOException ignored) {
                        }
                    }
                }

                String path = outFile.getAbsolutePath();
                mainHandler.post(() -> callback.onSuccess(path));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError("Failed to save profile photo"));
            }
        });
    }

    public static void deletePhoto(Context context, String uid, String photoPath) {
        if (photoPath != null && !photoPath.trim().isEmpty()) {
            File file = new File(photoPath);
            if (file.exists()) {
                //noinspection ResultOfMethodCallIgnored
                file.delete();
            }
        }
        if (context != null && uid != null && !uid.trim().isEmpty()) {
            File defaultFile = getPhotoFile(context.getApplicationContext(), uid);
            if (defaultFile.exists()) {
                //noinspection ResultOfMethodCallIgnored
                defaultFile.delete();
            }
            clearPhotoPath(context, uid);
        }
    }

    private static Bitmap decodeSampledBitmap(Context context, Uri uri, int maxDim)
            throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        InputStream boundStream = null;
        try {
            boundStream = context.getContentResolver().openInputStream(uri);
            if (boundStream == null) {
                return null;
            }
            BitmapFactory.decodeStream(boundStream, null, bounds);
        } finally {
            if (boundStream != null) {
                try {
                    boundStream.close();
                } catch (IOException ignored) {
                }
            }
        }

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return null;
        }

        BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
        decodeOpts.inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim);
        InputStream imageStream = null;
        try {
            imageStream = context.getContentResolver().openInputStream(uri);
            if (imageStream == null) {
                return null;
            }
            return BitmapFactory.decodeStream(imageStream, null, decodeOpts);
        } finally {
            if (imageStream != null) {
                try {
                    imageStream.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    private static int calculateInSampleSize(int width, int height, int maxDim) {
        int inSampleSize = 1;
        while ((width / inSampleSize) > maxDim * 2 || (height / inSampleSize) > maxDim * 2) {
            inSampleSize *= 2;
        }
        return inSampleSize;
    }

    private static Bitmap scaleDownIfNeeded(Bitmap bitmap, int maxDim) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        if (width <= maxDim && height <= maxDim) {
            return bitmap;
        }
        float ratio = Math.min((float) maxDim / width, (float) maxDim / height);
        int targetW = Math.max(1, Math.round(width * ratio));
        int targetH = Math.max(1, Math.round(height * ratio));
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true);
    }
}
