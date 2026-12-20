package com.example.quizbyte.util;

import android.content.Context;
import android.provider.Settings;
import android.view.MotionEvent;
import android.view.View;

public final class MotionHelper {

    private MotionHelper() {
    }

    public static boolean areAnimationsEnabled(Context context) {
        if (context == null) {
            return false;
        }
        try {
            float scale = Settings.Global.getFloat(
                    context.getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1.0f
            );
            return scale > 0.0f;
        } catch (Exception e) {
            return true;
        }
    }

    public static void applyPressScale(View view) {
        if (view == null) {
            return;
        }
        view.setOnTouchListener((v, event) -> {
            if (!areAnimationsEnabled(v.getContext())) {
                return false;
            }
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                v.animate().scaleX(0.97f).scaleY(0.97f).setDuration(120).start();
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                v.animate().scaleX(1.0f).scaleY(1.0f).setDuration(150).start();
            }
            return false;
        });
    }

    public static void animateStaggeredEntrance(View view, int position) {
        if (view == null || !areAnimationsEnabled(view.getContext())) {
            return;
        }
        view.setAlpha(0f);
        view.setTranslationY(20f);
        long delay = Math.min(position, 10) * 28L;
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(delay)
                .setDuration(220)
                .start();
    }
}
