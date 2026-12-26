package com.expensetracker.ui;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.annotation.StringRes;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.snackbar.Snackbar;

import java.lang.ref.WeakReference;

/** Every in-app message slides down from the top, under the status bar. */
public final class Notice implements Application.ActivityLifecycleCallbacks {

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static WeakReference<Activity> current = new WeakReference<>(null);
    /** Said while a screen was closing; shown on the one that appears next. */
    private static CharSequence pending;

    public static void register(Application app) {
        app.registerActivityLifecycleCallbacks(new Notice());
    }

    public static void post(Context context, @StringRes int message) {
        post(context, context.getText(message));
    }

    public static void post(Context context, CharSequence message) {
        MAIN.post(() -> {
            Activity screen = current.get();
            if (screen == null || screen.isFinishing() || screen.isDestroyed()) {
                pending = message;
            } else {
                top(Snackbar.make(screen.findViewById(android.R.id.content), message,
                        Snackbar.LENGTH_LONG));
            }
        });
    }

    /** Shows a snackbar at the top instead of the bottom. */
    public static void top(Snackbar bar) {
        View view = bar.getView();
        bar.setAnimationMode(Snackbar.ANIMATION_MODE_FADE);
        view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
                v.post(() -> {
                    float density = v.getResources().getDisplayMetrics().density;
                    WindowInsetsCompat insets = ViewCompat.getRootWindowInsets(v);
                    int statusBar = insets == null ? 0
                            : insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
                    int[] at = new int[2];
                    ((View) v.getParent()).getLocationInWindow(at);
                    // Measured from wherever the bar was laid out up to just under the status bar.
                    float target = Math.max(statusBar - at[1], 0) + 8 * density - v.getTop();
                    v.setTranslationY(target - v.getHeight());
                    v.animate().translationY(target).setDuration(Motion.enabled() ? 250 : 0).start();
                });
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
            }
        });
        bar.show();
    }

    @Override
    public void onActivityResumed(Activity activity) {
        current = new WeakReference<>(activity);
        if (pending != null) {
            CharSequence message = pending;
            pending = null;
            post(activity, message);
        }
    }

    @Override
    public void onActivityCreated(Activity a, Bundle state) {
    }

    @Override
    public void onActivityStarted(Activity a) {
    }

    @Override
    public void onActivityPaused(Activity a) {
    }

    @Override
    public void onActivityStopped(Activity a) {
    }

    @Override
    public void onActivitySaveInstanceState(Activity a, Bundle state) {
    }

    @Override
    public void onActivityDestroyed(Activity a) {
    }
}
