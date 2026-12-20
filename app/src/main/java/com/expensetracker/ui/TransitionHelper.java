package com.expensetracker.ui;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.view.Window;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.app.ActivityOptionsCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.OneShotPreDrawListener;
import androidx.core.view.ViewCompat;

import com.expensetracker.R;
import com.google.android.material.transition.platform.MaterialContainerTransform;
import com.google.android.material.transition.platform.MaterialContainerTransformSharedElementCallback;
import com.google.android.material.transition.platform.MaterialSharedAxis;

/**
 * Coordinates Material 3 container transforms and shared-axis transitions while respecting
 * {@link Motion#enabled()} and postponing enter transitions until the target root is laid out.
 */
public final class TransitionHelper {

    public static final String EXTRA_CONTAINER_TRANSITION = "extra_container_transition";
    public static final String TRANSITION_TRANSACTION_FORM = "transition_transaction_form";

    private TransitionHelper() {
    }

    /** Call before super.onCreate() on Activities that can be launched via container transform. */
    public static void prepareContainerSource(@NonNull Activity activity) {
        if (!Motion.enabled()) {
            return;
        }
        activity.getWindow().requestFeature(Window.FEATURE_ACTIVITY_TRANSITIONS);
        activity.setExitSharedElementCallback(new MaterialContainerTransformSharedElementCallback());
        activity.getWindow().setSharedElementsUseOverlay(false);
    }

    /** Call before super.onCreate() on target Activities accepting a shared container. */
    public static void prepareContainerTarget(@NonNull Activity activity) {
        if (!Motion.enabled()) {
            return;
        }
        activity.getWindow().requestFeature(Window.FEATURE_ACTIVITY_TRANSITIONS);
        ActivityCompat.postponeEnterTransition(activity);
    }

    /** Call right after setContentView() on the target Activity. */
    public static void attachContainerTarget(@NonNull Activity activity,
            @NonNull View rootView, @NonNull String transitionName) {
        if (!Motion.enabled()) {
            return;
        }
        if (activity.getIntent().getBooleanExtra(EXTRA_CONTAINER_TRANSITION, false)) {
            ViewCompat.setTransitionName(rootView, transitionName);
            activity.setEnterSharedElementCallback(
                    new MaterialContainerTransformSharedElementCallback());
            int canvas = ContextCompat.getColor(activity, R.color.bg_top);
            MaterialContainerTransform transform = new MaterialContainerTransform();
            transform.addTarget(rootView);
            transform.setDuration(300L);
            transform.setAllContainerColors(canvas);
            activity.getWindow().setSharedElementEnterTransition(transform);
            activity.getWindow().setSharedElementReturnTransition(transform);
        } else {
            MaterialSharedAxis enter = new MaterialSharedAxis(MaterialSharedAxis.Z, true);
            enter.setDuration(260L);
            MaterialSharedAxis exit = new MaterialSharedAxis(MaterialSharedAxis.Z, false);
            exit.setDuration(220L);
            activity.getWindow().setEnterTransition(enter);
            activity.getWindow().setReturnTransition(exit);
        }
        OneShotPreDrawListener.add(rootView,
                () -> ActivityCompat.startPostponedEnterTransition(activity));
    }

    public static void startWithContainer(@NonNull Activity from, @NonNull Intent intent,
            @NonNull View sharedView, @NonNull String transitionName) {
        if (!Motion.enabled()) {
            from.startActivity(intent);
            return;
        }
        intent.putExtra(EXTRA_CONTAINER_TRANSITION, true);
        ViewCompat.setTransitionName(sharedView, transitionName);
        ActivityOptionsCompat options = ActivityOptionsCompat.makeSceneTransitionAnimation(
                from, sharedView, transitionName);
        from.startActivity(intent, options.toBundle());
    }
}
