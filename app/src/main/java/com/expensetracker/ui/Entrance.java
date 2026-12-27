package com.expensetracker.ui;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.ScrollView;

import androidx.core.widget.NestedScrollView;

import com.google.android.material.appbar.MaterialToolbar;

/** The welcome screens' rise-and-settle motion, applied to the other screens as they open. */
public final class Entrance implements Application.ActivityLifecycleCallbacks {

    public static void register(Application app) {
        app.registerActivityLifecycleCallbacks(new Entrance());
    }

    @Override
    public void onActivityCreated(Activity activity, Bundle state) {
        String name = activity.getClass().getSimpleName();
        // These already choreograph themselves.
        if (state != null || !Motion.enabled() || name.startsWith("Splash")
                || name.startsWith("Login") || name.startsWith("Onboarding")
                || name.startsWith("BuildingPlan") || name.startsWith("Dashboard")) {
            return;
        }
        View decor = activity.getWindow().getDecorView();
        decor.post(() -> {
            ViewGroup content = activity.findViewById(android.R.id.content);
            if (content != null && content.getChildCount() > 0) {
                rise(content.getChildAt(0), 0);
            }
        });
    }

    /** Walks down through wrappers until there are several pieces to stagger. */
    private static int rise(View view, int order) {
        if (view instanceof MaterialToolbar || view.getVisibility() != View.VISIBLE
                || view.getAlpha() != 1f) {
            return order;
        }
        boolean wrapper = view instanceof ScrollView || view instanceof NestedScrollView
                || view.getClass() == android.widget.LinearLayout.class && order == 0;
        if (wrapper) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                order = rise(group.getChildAt(i), order);
            }
            return order;
        }
        view.setAlpha(0f);
        view.setTranslationY(24 * view.getResources().getDisplayMetrics().density);
        view.animate().alpha(1f).translationY(0f).setStartDelay(Math.min(order, 7) * 55L)
                .setDuration(380).setInterpolator(new OvershootInterpolator(0.8f)).start();
        return order + 1;
    }

    @Override
    public void onActivityStarted(Activity a) {
    }

    @Override
    public void onActivityResumed(Activity a) {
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
