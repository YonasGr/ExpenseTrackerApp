package com.expensetracker.ui;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewConfiguration;

import androidx.annotation.StringRes;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.snackbar.Snackbar;

import java.lang.ref.WeakReference;

/**
 * Every in-app message slides down from the top under the status bar and can be swiped away
 * horizontally or upward.
 */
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

    /** Shows a snackbar at the top instead of the bottom, with swipe-to-dismiss support. */
    public static void top(Snackbar bar) {
        View view = bar.getView();
        bar.setAnimationMode(Snackbar.ANIMATION_MODE_FADE);
        attachSwipeToDismiss(bar, view);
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
                    v.setTag(target);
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

    @SuppressLint("ClickableViewAccessibility")
    private static void attachSwipeToDismiss(Snackbar bar, View view) {
        float density = view.getResources().getDisplayMetrics().density;
        float touchSlop = ViewConfiguration.get(view.getContext()).getScaledTouchSlop();
        float dismissDistance = 64 * density;
        attachSwipeTarget(bar, view, view, density, touchSlop, dismissDistance);
    }

    /** Attach to the message and action children too, since they often own the touch target. */
    private static void attachSwipeTarget(Snackbar bar, View target, View snackbarView,
            float density, float touchSlop, float dismissDistance) {
        target.setOnTouchListener(new View.OnTouchListener() {
            private float downX;
            private float downY;
            private float restY;
            private boolean dragging;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = event.getRawX();
                        downY = event.getRawY();
                        Object tag = snackbarView.getTag();
                        restY = tag instanceof Float
                                ? (Float) tag : snackbarView.getTranslationY();
                        dragging = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = event.getRawX() - downX;
                        float dy = event.getRawY() - downY;
                        if (!dragging && (Math.abs(dx) > touchSlop || dy < -touchSlop)) {
                            dragging = true;
                            if (v.getParent() != null) {
                                v.getParent().requestDisallowInterceptTouchEvent(true);
                            }
                        }
                        if (dragging) {
                            if (Math.abs(dx) >= Math.abs(dy)) {
                                snackbarView.setTranslationX(dx);
                                snackbarView.setAlpha(Math.max(0.15f, 1f - Math.abs(dx)
                                        / (snackbarView.getWidth() * 0.65f)));
                            } else if (dy < 0) {
                                snackbarView.setTranslationY(restY + dy);
                                snackbarView.setAlpha(Math.max(0.15f,
                                        1f - Math.abs(dy) / (120 * density)));
                            }
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!dragging) {
                            if (target.isClickable()) {
                                target.performClick();
                            }
                            return true;
                        }
                        float totalX = event.getRawX() - downX;
                        float totalY = event.getRawY() - downY;
                        if (Math.abs(totalX) > dismissDistance || totalY < -dismissDistance) {
                            float targetX = Math.abs(totalX) >= Math.abs(totalY)
                                    ? Math.signum(totalX) * snackbarView.getWidth()
                                    : snackbarView.getTranslationX();
                            float targetY = totalY < -dismissDistance
                                    ? restY - snackbarView.getHeight() - 32 * density : restY;
                            snackbarView.animate()
                                    .translationX(targetX)
                                    .translationY(targetY)
                                    .alpha(0f)
                                    .setDuration(180)
                                    .withEndAction(bar::dismiss)
                                    .start();
                        } else {
                            snackbarView.animate()
                                    .translationX(0f)
                                    .translationY(restY)
                                    .alpha(1f)
                                    .setDuration(180)
                                    .start();
                        }
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        if (dragging) {
                            snackbarView.animate().translationX(0f).translationY(restY)
                                    .alpha(1f).setDuration(180).start();
                        }
                        return true;
                    default:
                        return true;
                }
            }
        });
        if (target instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) target;
            for (int i = 0; i < group.getChildCount(); i++) {
                attachSwipeTarget(bar, group.getChildAt(i), snackbarView, density, touchSlop,
                        dismissDistance);
            }
        }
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
